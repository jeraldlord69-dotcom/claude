package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.ChairSeat;
import com.chromeneon.entity.ScanPulse;
import com.chromeneon.entity.TimeField;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.registries.Registries;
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
            return false;
        }
        // The short protection after being hit runs at normal speed, otherwise your attacks would do nothing
        if (side == SERVER && entity instanceof LivingEntity && entity.getInvulnerableTime() > 0) entity.setInvulnerableTime(entity.getInvulnerableTime() - 1);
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
        if (entity instanceof Player || entity instanceof TimeField || entity instanceof ScanPulse || entity instanceof ChairSeat) return 1;
        if (entity.isVehicle() && entity.hasPassenger(e -> e instanceof Player)) return 1;
        float speed = 1;
        for (TimeField field : side.fields) {
            if (field.level() != entity.level() || isOwn(entity, field)) continue;
            speed = Math.min(speed, field.speedAt(entity));
        }
        return speed < Stats.BOSS_SPEED && entity.typeHolder().is(BOSSES) ? Stats.BOSS_SPEED : speed;
    }

    /** Your own arrows keep their speed. */
    private static boolean isOwn(Entity entity, TimeField field) {
        return entity instanceof Projectile shot && shot.getOwner() != null && shot.getOwner().getId() == field.ownerId();
    }

    private TimeSlow() {}
}
