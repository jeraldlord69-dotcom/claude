package com.chromeneon.weapon;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.cyberware.TimeSlow;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * What the server knows about a player with a gun: when they may shoot again, and how far a reload is.
 * A player's own game shows a shot at once and then asks here. Only this side decides whether it counts.
 */
public final class Gunner {
    /** What everyone nearby gets to see and hear. */
    public enum Act { FIRE, DRY, RELOAD, STOP, AIM, LOWER, DEFLECT }

    private static final Map<UUID, Gunner> ALL = new HashMap<>();
    private static final int DRAW = 6; // ticks before a gun you just took out can shoot

    private Gun gun;
    private int slot = -1, missing;
    private float wait, reload, heat; // heat: shooting fast makes you less accurate
    private int shellsIn;
    private boolean aiming, charged; // charged: a Microgenerator filled the first round after a reload

    public static Gunner of(ServerPlayer player) { return ALL.computeIfAbsent(player.getUUID(), id -> new Gunner()); }

    public static void listen() {
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> { ALL.remove(event.getEntity().getUUID()); });
    }

    public boolean reloading() { return reload > 0; }
    public boolean aiming() { return aiming; }

    public void tick(ServerPlayer player) {
        float time = TimeSlow.speed(player);
        Gun held = Gun.of(player.getMainHandItem());
        int now = player.getInventory().getSelectedSlot();
        if (held != gun || now != slot) {
            stop(player);
            if (aiming) aim(player, false);
            gun = held;
            slot = now;
            wait = Math.max(wait, DRAW);
        }
        wait = Math.max(0, wait - time);
        heat = Math.max(0, heat - 0.09F * time);
        if (reload <= 0) return;
        if (!player.isAlive()) {
            stop(player);
            return;
        }
        reload = Math.max(0, reload - time);
        load(player);
        if (reload > 0) return;
        wait = Math.max(wait, 1);
        charged = Cyberware.of(player).tier(ImplantType.MICROGENERATOR) != null;
    }

    /** Puts rounds in when their moment in the reload comes. */
    private void load(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        float done = gun.reloadTime(missing) - reload;
        if (gun == Gun.SHOTGUN) {
            int in = Math.clamp((int) ((done - Gun.SHELL_START) / Gun.SHELL_EACH + 0.35F), 0, missing);
            while (shellsIn < in) {
                shellsIn++;
                if (take(player, 1) == 1) GunItem.load(stack, Math.min(gun.magazine, GunItem.loaded(stack) + 1));
            }
        } else if (shellsIn == 0 && done >= gun.reload * Gun.LOADED_AT) {
            shellsIn = 1;
            GunItem.load(stack, GunItem.loaded(stack) + take(player, gun.magazine - GunItem.loaded(stack)));
        }
    }

    /** Takes ammunition out of the inventory. Creative players have plenty. */
    private int take(ServerPlayer player, int wanted) {
        if (player.hasInfiniteMaterials()) return wanted;
        int got = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && got < wanted; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.is(gun.ammo())) continue;
            int part = Math.min(stack.getCount(), wanted - got);
            stack.shrink(part);
            got += part;
        }
        if (got > 0) inventory.setChanged();
        return got;
    }

    public static int carried(net.minecraft.world.entity.player.Player player, Gun gun) {
        if (player.hasInfiniteMaterials()) return 999;
        int count = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).is(gun.ammo())) count += inventory.getItem(i).getCount();
        return count;
    }

    public void aim(ServerPlayer player, boolean on) {
        on &= gun != null;
        if (on == aiming) return;
        aiming = on;
        Network.act(player, on ? Act.AIM : Act.LOWER, 0, false);
    }

    public void reload(ServerPlayer player) {
        if (gun == null || reload > 0 || !player.isAlive() || player.isSpectator()) return;
        int loaded = GunItem.loaded(player.getMainHandItem());
        missing = Math.min(gun.magazine - loaded, carried(player, gun));
        if (missing <= 0) return;
        reload = gun.reloadTime(missing);
        shellsIn = 0;
        Network.act(player, Act.RELOAD, missing, true);
    }

    private void stop(ServerPlayer player) {
        if (reload <= 0) return;
        reload = 0;
        Network.act(player, Act.STOP, 0, true);
    }

    /** The player pulled the trigger while looking this way. */
    public void fire(ServerPlayer player, float yaw, float pitch) {
        ItemStack stack = player.getMainHandItem();
        // A little room, because messages don't always arrive exactly a tick apart. What is left over still counts, so nobody shoots faster on average
        if (gun == null || gun != Gun.of(stack) || wait > 1.6F || !player.isAlive() || player.isSpectator() || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return;
        int loaded = GunItem.loaded(stack);
        if (reload > 0) {
            if (gun != Gun.SHOTGUN || loaded == 0) return;
            stop(player);
        }
        if (loaded <= 0) {
            Network.act(player, Act.DRY, 0, false);
            reload(player);
            return;
        }
        if (!player.hasInfiniteMaterials()) GunItem.load(stack, loaded - 1);
        wait += gun.wait;
        pitch = Math.clamp(pitch, -90, 90);
        float spread = (aiming ? gun.aimedSpread : gun.spread) * (1 + heat) * Cyberware.of(player).recoil() * (player.isSprinting() ? 1.6F : player.isCrouching() ? 0.75F : 1);
        heat = Math.min(1.4F, heat + (gun == Gun.PISTOL ? 0.35F : gun.automatic ? 0.13F : 0.2F));
        Cyberware body = Cyberware.of(player);
        body.quiet.reveal(player);
        LivingEntity target = gun == Gun.SMART_RIFLE ? SmartAim.find(player, yaw, pitch, aiming, body.tier(ImplantType.SMART_LINK)) : null;
        Tier chip = body.tier(gun == Gun.SMART_RIFLE ? ImplantType.SMART_LINK : ImplantType.BALLISTIC_COPROCESSOR);
        var random = player.getRandom();
        Tier shock = charged ? body.tier(ImplantType.MICROGENERATOR) : null;
        boolean[] used = {false}; // one shock for all pellets of a shell together
        charged = false;
        for (int i = 0; i < gun.pellets; i++) {
            // Evenly over a round patch, so a shotgun's pellets don't all end up in the middle
            double turn = random.nextFloat() * Mth.TWO_PI, away = spread * Math.sqrt(random.nextFloat());
            Vec3 way = Vec3.directionFromRotation(pitch + (float) (Math.sin(turn) * away), yaw + (float) (Math.cos(turn) * away));
            player.level().addFreshEntity(new Bullet(player, gun, way, target, chip).charge(shock, used));
        }
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        player.resetLastActionTime();
        Network.act(player, Act.FIRE, 0, false);
    }

    public static void play(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
