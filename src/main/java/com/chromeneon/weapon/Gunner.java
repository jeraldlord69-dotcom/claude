package com.chromeneon.weapon;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Perk;
import com.chromeneon.cyberware.Perks;
import com.chromeneon.cyberware.Skills;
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
    public enum Act { FIRE, DRY, RELOAD, STOP, AIM, LOWER, DEFLECT, BASH }

    private static final Map<UUID, Gunner> ALL = new HashMap<>();
    private static final int DRAW = 6; // ticks before a gun you just took out can shoot

    private Gun gun;
    private Build build; // the gun with what is fitted to it, as it is right now
    private int slot = -1, missing;
    private float wait, reload, heat; // heat: shooting fast makes you less accurate
    private int shellsIn;
    private float quick = 1; // how much faster a perk makes this reload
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
            wait = Math.max(wait, draws(player));
        }
        build = Build.of(player.getMainHandItem());
        wait = Math.max(0, wait - time);
        heat = Math.max(0, heat - 0.09F * time);
        if (reload <= 0) return;
        if (!player.isAlive()) {
            stop(player);
            return;
        }
        reload = Math.max(0, reload - time * quick);
        load(player);
        if (reload > 0) return;
        wait = Math.max(wait, 1);
        charged = Cyberware.of(player).tier(ImplantType.MICROGENERATOR) != null;
    }

    /** Puts rounds in when their moment in the reload comes. */
    private void load(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        float done = build.reloadTime(missing) - reload;
        if (gun == Gun.SHOTGUN) {
            int in = Math.clamp((int) ((done - Gun.SHELL_START) / Gun.SHELL_EACH + 0.35F), 0, missing);
            while (shellsIn < in) {
                shellsIn++;
                if (take(player, 1) == 1) GunItem.load(stack, Math.min(build.magazine(), GunItem.loaded(stack) + 1));
            }
        } else if (shellsIn == 0 && done >= build.reload() * Gun.LOADED_AT) {
            shellsIn = 1;
            GunItem.load(stack, GunItem.loaded(stack) + take(player, build.magazine() - GunItem.loaded(stack)));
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
        if (on) Cyberware.of(player).skills.perk.aims(player);
        Network.act(player, on ? Act.AIM : Act.LOWER, 0, false);
    }

    public void reload(ServerPlayer player) {
        if (gun == null || reload > 0 || !player.isAlive() || player.isSpectator()) return;
        build = Build.of(player.getMainHandItem());
        if (build == null || build.gun() != gun) return;
        int loaded = GunItem.loaded(player.getMainHandItem());
        missing = Math.min(build.magazine() - loaded, carried(player, gun));
        if (missing <= 0) return;
        reload = build.reloadTime(missing);
        shellsIn = 0;
        quick = Cyberware.of(player).skills.perk.reloading(player);
        Network.act(player, Act.RELOAD, missing | Math.round(quick * 100) << 8, true);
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
        Perks perk = Cyberware.of(player).skills.perk;
        float rate = perk.hands.rate();
        wait += gun.wait / (rate > 1.01F ? rate * 1.06F : rate); // your own game may be a moment ahead, so there is a little room
        perk.shoots(player, gun, aiming);
        build = Build.of(stack);
        pitch = Math.clamp(pitch, -90, 90);
        float spread = build.spread(aiming) * (1 + heat) * Cyberware.of(player).recoil() * perk.spread() * (player.isSprinting() && !Skills.has(player, Perk.MULTITASKER) ? 1.6F : player.isCrouching() ? 0.75F : 1);
        heat = Math.min(1.4F, heat + build.heat());
        Cyberware body = Cyberware.of(player);
        if (!build.silent()) body.quiet.reveal(player);
        LivingEntity target = build.steers() ? SmartAim.find(player, yaw, pitch, aiming, gun == Gun.SMART_RIFLE ? body.tier(ImplantType.SMART_LINK) : null) : null;
        if (target != null && perk.secondTarget() && (shots++ & 1) == 1) {
            LivingEntity other = SmartAim.other(player, yaw, pitch, aiming, gun == Gun.SMART_RIFLE ? body.tier(ImplantType.SMART_LINK) : null, target);
            if (other != null) target = other;
        }
        Tier chip = body.tier(gun == Gun.SMART_RIFLE ? ImplantType.SMART_LINK : ImplantType.BALLISTIC_COPROCESSOR);
        var random = player.getRandom();
        Tier shock = charged ? body.tier(ImplantType.MICROGENERATOR) : null;
        boolean[] used = {false, false}; // one shock, and one spark of a Live Wire, for all pellets of a shell together
        charged = false;
        for (int i = 0; i < gun.pellets; i++) {
            // Evenly over a round patch, so a shotgun's pellets don't all end up in the middle
            double turn = random.nextFloat() * Mth.TWO_PI, away = spread * Math.sqrt(random.nextFloat());
            Vec3 way = Vec3.directionFromRotation(pitch + (float) (Math.sin(turn) * away), yaw + (float) (Math.cos(turn) * away));
            player.level().addFreshEntity(new Bullet(player, gun, way, target, chip).from(build).charge(shock, used));
        }
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        player.resetLastActionTime();
        Network.act(player, Act.FIRE, 0, false);
    }

    // ---- With perks ----

    private int shots;

    /** Ticks before a gun you just took out can shoot. */
    public static int draws(net.minecraft.world.entity.player.Player player) { return Skills.has(player, Perk.QUICK_DRAW) ? DRAW - 3 : Skills.has(player, Perk.SPICE_OF_LIFE) || Skills.has(player, Perk.SUBMACHINE_FUN) ? DRAW - 2 : DRAW; }

    /** Fills the gun you just took out. */
    public void refill(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        Build now = Build.of(stack);
        if (now == null) return;
        gun = now.gun();
        int missing = now.magazine() - GunItem.loaded(stack);
        if (missing > 0) GunItem.load(stack, GunItem.loaded(stack) + take(player, missing));
    }

    /** Puts part of a magazine back, for nothing. */
    public void topUp(ServerPlayer player, float part) {
        ItemStack stack = player.getMainHandItem();
        Build now = Build.of(stack);
        if (now != null) GunItem.load(stack, Math.min(now.magazine(), GunItem.loaded(stack) + Math.max(1, Math.round(now.magazine() * part))));
    }

    /** Striking with the gun gets in the way of shooting and loading. */
    public void bash(ServerPlayer player) {
        stop(player);
        wait = Math.max(wait, 10);
        Network.act(player, Act.BASH, 0, true);
    }

    // ---- Fitting parts ----

    /** Fits an attachment from your bag to the gun in your hand. What was in its place comes back. */
    public void fit(ServerPlayer player, int bag) {
        ItemStack held = player.getMainHandItem();
        var inventory = player.getInventory();
        if (Gun.of(held) == null || bag < 0 || bag >= inventory.getContainerSize() || !(inventory.getItem(bag).getItem() instanceof com.chromeneon.item.AttachmentItem item) || !item.part.fits(Gun.of(held)) || Attachment.in(held).contains(item.part)) return;
        stop(player);
        inventory.getItem(bag).shrink(1);
        Attachment before = item.part.fit(held);
        if (before != null) inventory.placeItemBackInInventory(new ItemStack(com.chromeneon.registry.ModItems.ATTACHMENTS.get(before).get()), net.minecraft.util.Prediction.SERVER_ONLY);
        spare(player, held);
        play(player, com.chromeneon.registry.ModSounds.FIT_PART.get(), 0.8F, 1);
    }

    /** Takes one off again. */
    public void takeOff(ServerPlayer player, int part) {
        ItemStack held = player.getMainHandItem();
        if (Gun.of(held) == null || part < 0 || part >= Attachment.values().length || !Attachment.in(held).contains(Attachment.values()[part])) return;
        stop(player);
        var parts = new java.util.ArrayList<>(Attachment.in(held));
        parts.remove(Attachment.values()[part]);
        Attachment.put(held, parts);
        player.getInventory().placeItemBackInInventory(new ItemStack(com.chromeneon.registry.ModItems.ATTACHMENTS.get(Attachment.values()[part]).get()), net.minecraft.util.Prediction.SERVER_ONLY);
        spare(player, held);
        play(player, com.chromeneon.registry.ModSounds.FIT_PART.get(), 0.8F, 0.8F);
    }

    /** Rounds that no longer fit in the magazine go back into the bag. */
    private static void spare(ServerPlayer player, ItemStack held) {
        int over = GunItem.loaded(held) - Build.of(held).magazine();
        if (over <= 0) return;
        GunItem.load(held, GunItem.loaded(held) - over);
        if (!player.hasInfiniteMaterials()) player.getInventory().placeItemBackInInventory(new ItemStack(Gun.of(held).ammo(), over), net.minecraft.util.Prediction.SERVER_ONLY);
    }

    public static void play(ServerPlayer player, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
