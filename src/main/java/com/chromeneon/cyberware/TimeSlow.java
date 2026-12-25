package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.ChairSeat;
import com.chromeneon.entity.ScanPulse;
import com.chromeneon.entity.TimeField;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

/**
 * Slows everything near a running Sandevistan. The game moves each thing 20 times a second; something at 40% speed
 * only gets its turn on 8 of those. While drawing, the time in between is stretched to match, so the motion stays smooth.
 * The mixins in com.chromeneon.mixin call this for every mob, arrow and falling block.
 *
 * Other players are slowed too, unless their own Sandevistan is running. A player moves on their own computer, so it is
 * their own game that slows them there; the server slows the rest: hunger, healing, eating, drawing a bow and attacking.
 */
public final class TimeSlow {
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, ChromeNeon.id("resists_slowed_time"));

    /** The server and the player's own game each keep their own lists, because they run side by side in single player. */
    private static final class Side {
        final List<TimeField> fields = new CopyOnWriteArrayList<>();
        final Map<Entity, Pace> slowed = new IdentityHashMap<>();
    }

    private static final class Pace {
        float progress; // how far through its current turn this thing is, from 0 to 1
        float speed;
        boolean waiting;
    }

    private static final Side SERVER = new Side(), CLIENT = new Side();

    private static Side side(Entity entity) { return entity.level().isClientSide() ? CLIENT : SERVER; }

    public static void add(TimeField field) {
        Side side = side(field);
        side.fields.removeIf(Entity::isRemoved);
        if (!side.fields.contains(field)) side.fields.add(field);
    }

    /** The field around this player that is still running. */
    public static TimeField find(Entity owner) {
        for (TimeField field : side(owner).fields) {
            if (field.isRunning() && field.level() == owner.level() && field.ownerId() == owner.getId()) return field;
        }
        return null;
    }

    /** Called when it is something's turn to move. True means it has to wait. */
    public static boolean mustWait(Entity entity) {
        // On the server a player's turn is split in two, and only the other half is slowed (see PlayerMixin)
        return !(entity instanceof ServerPlayer) && waits(entity);
    }

    /** The same for the half of a player's turn that belongs to their body. */
    public static boolean bodyMustWait(ServerPlayer player) { return waits(player); }

    /** Whether this thing was held back on its last turn. */
    public static boolean isWaiting(Entity entity) {
        Pace pace = side(entity).slowed.get(entity.getRootVehicle());
        return pace != null && pace.waiting;
    }

    /** How fast time runs for this thing right now: 1 is normal. */
    public static float speed(Entity entity) {
        Side side = side(entity);
        return side.fields.isEmpty() || !anyRunning(side) ? 1 : speedOf(entity, side);
    }

    /** Someone else's running field that is holding this player back, or null. */
    public static TimeField heldBy(Player player) {
        TimeField strongest = null;
        float least = 0.95F;
        for (TimeField field : side(player).fields) {
            if (!field.isRunning() || field.level() != player.level() || field.ownerId() == player.getId()) continue;
            float speed = field.speedAt(player);
            if (speed < least) {
                least = speed;
                strongest = field;
            }
        }
        return strongest == null || speed(player) > 0.95F ? null : strongest;
    }

    private static boolean waits(Entity entity) {
        Side side = side(entity);
        if (side.fields.isEmpty()) return false;
        if (!anyRunning(side)) return false;
        float speed = speedOf(entity, side);
        if (speed >= 0.999F) {
            side.slowed.remove(entity);
            return false;
        }
        Pace pace = side.slowed.computeIfAbsent(entity, e -> new Pace());
        pace.speed = speed;
        pace.progress += speed;
        if (pace.progress >= 1) {
            pace.progress -= 1;
            pace.waiting = false;
            return false;
        }
        pace.waiting = true;
        // The short protection after being hit runs at normal speed, otherwise your attacks would do nothing
        if (side == SERVER && entity instanceof LivingEntity && !(entity instanceof Player) && entity.getInvulnerableTime() > 0) entity.setInvulnerableTime(entity.getInvulnerableTime() - 1);
        return true;
    }

    /** Clears the lists once the last field is gone. */
    private static boolean anyRunning(Side side) {
        for (TimeField field : side.fields) if (field.isRunning()) return true;
        side.slowed.clear();
        side.fields.removeIf(Entity::isRemoved);
        return false;
    }

    /** How far between two moves to draw something. */
    public static float stretch(Entity entity, float partial) {
        if (CLIENT.slowed.isEmpty()) return partial;
        Pace pace = CLIENT.slowed.get(entity.getRootVehicle());
        return pace == null ? partial : pace.progress + pace.speed * partial;
    }

    private static float speedOf(Entity entity, Side side) {
        if (entity instanceof TimeField || entity instanceof ScanPulse || entity instanceof Burst) return 1;
        entity = entity.getRootVehicle(); // riders and what they ride always move at the same speed
        if (entity instanceof ChairSeat || isImmune(entity)) return 1;
        if (entity.isVehicle()) for (Entity rider : entity.getIndirectPassengers()) if (isImmune(rider)) return 1;
        float speed = 1;
        for (TimeField field : side.fields) {
            if (field.level() != entity.level() || isOwn(entity, field)) continue;
            speed = Math.min(speed, field.speedAt(entity));
        }
        return speed < Stats.BOSS_SPEED && entity.typeHolder().is(BOSSES) ? Stats.BOSS_SPEED : speed;
    }

    /** Only your own Sandevistan keeps you out of someone else's slowed time. */
    private static boolean isImmune(Entity entity) {
        return entity instanceof Player && (entity.isSpectator() || find(entity) != null);
    }

    /** Your own arrows keep their speed. */
    private static boolean isOwn(Entity entity, TimeField field) {
        return entity instanceof Projectile shot && shot.getOwner() != null && shot.getOwner().getId() == field.ownerId();
    }

    private TimeSlow() {}
}
