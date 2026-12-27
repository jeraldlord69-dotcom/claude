package com.chromeneon.client.weapon;

import com.chromeneon.client.screen.Neon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.TimeSlow;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Build;
import com.chromeneon.weapon.Gun;
import com.chromeneon.weapon.GunItem;
import com.chromeneon.weapon.Gunner;
import com.chromeneon.weapon.SmartAim;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ViewportEvent;

/** Your finger on the trigger: turns the mouse and the reload key into shots, and kicks your view back. */
public final class Trigger {
    private static final int EARLY = 4; // a click this many ticks too early still counts

    private static float wait, eager, heat, expected = -1, settle;
    private static float kick, kickBefore, roll, rollBefore, climb; // degrees
    private static boolean aiming, using, held, downBefore; // held: the button was already down before the gun came out
    private static Gun last;
    private static int lastSlot, raising;
    static LivingEntity target;

    private Trigger() {}

    public static void listen(KeyMapping reload) {
        InputEvent.InteractionKeyMappingTriggered.Attack.BUS.addListener((InputEvent.InteractionKeyMappingTriggered.Attack event) -> {
            if (!armed()) return false;
            event.setSwingHand(false);
            return true;
        });
        InputEvent.InteractionKeyMappingTriggered.UseItem.BUS.addListener((InputEvent.InteractionKeyMappingTriggered.UseItem event) -> {
            if (!armed() || using) return false; // doors, chests and villagers still work
            event.setSwingHand(false);
            return true;
        });
        ViewportEvent.ComputeCameraAngles.BUS.addListener((ViewportEvent.ComputeCameraAngles event) -> {
            if (kick == 0 && kickBefore == 0) return;
            event.setPitch(event.getPitch() - Mth.lerp(event.getPartialTick(), kickBefore, kick));
            event.setRoll(event.getRoll() + Mth.lerp(event.getPartialTick(), rollBefore, roll));
        });
        ViewportEvent.ComputeFov.BUS.addListener((ViewportEvent.ComputeFov event) -> {
            Holding own = mine();
            if (own != null && own.gun != null) event.setFOV(event.getFOV() * (1 - (own.build == null ? 0 : Moves.zoom(own.build)) * own.aim()));
        });
        Trigger.reload = reload;
    }

    private static KeyMapping reload;

    static Holding mine() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? null : Holding.get(player.getId());
    }

    private static boolean armed() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && Gun.of(player.getMainHandItem()) != null;
    }

    /** Before the game looks at the mouse itself. */
    public static void before() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        Gun gun = Gun.of(player.getMainHandItem());
        boolean free = mc.gui.screen() == null && !player.isSpectator() && player.isAlive();
        if (gun == null || !free) {
            held = mc.options.keyAttack.isDown(); // so a click that picked the gun doesn't also shoot it
            last = null;
            aim(false);
            while (reload.consumeClick()) {}
            return;
        }
        int slot = player.getInventory().getSelectedSlot();
        if (gun != last || slot != lastSlot) { // just taken out
            last = gun;
            lastSlot = slot;
            wait = Math.max(wait, Gunner.draws(player));
            expected = -1;
            eager = heat = 0;
            raising = 4;
            aiming = false;
        }
        if (raising > 0) raising--;
        // A click counts when it comes, also if the button is up again before the game looks. Held keyboard keys keep clicking, so those only count once
        boolean pressed = false, down = mc.options.keyAttack.isDown(), mouse = mc.options.keyAttack.getKey().getType() == InputConstants.Type.MOUSE;
        while (mc.options.keyAttack.consumeClick()) pressed = true;
        if (pressed && (mouse || !downBefore)) {
            eager = EARLY + 1;
            held = false;
        }
        if (!down) held = false;
        downBefore = down;
        if (!mc.options.keyUse.isDown()) using = false;
        else if (!aiming && !using) using = usable(mc);
        aim(mc.options.keyUse.isDown() && !using && raising == 0);
        boolean wants = eager > 0 || gun.automatic && down && !held;
        if (wants && wait <= 0) shoot(mc, player, gun);
        boolean load = false;
        while (reload.consumeClick()) load = true;
        if (load) load(player, gun);
    }

    /** Whether the use key should do its normal job here instead of aiming. */
    private static boolean usable(Minecraft mc) {
        if (mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS || mc.player.isShiftKeyDown()) return false;
        if (mc.hitResult instanceof EntityHitResult hit) return hit.getEntity() instanceof AbstractVillager;
        if (!(mc.hitResult instanceof BlockHitResult hit)) return false;
        var block = mc.level.getBlockState(hit.getBlockPos()).getBlock();
        return block instanceof EntityBlock || block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock || block instanceof ButtonBlock || block instanceof LeverBlock;
    }

    private static void aim(boolean on) {
        if (on == aiming) return;
        aiming = on;
        Holding own = mine();
        if (own != null) own.aiming = on;
        Network.hands(on ? Network.AIM : Network.LOWER);
    }

    /** Rounds in the gun. For a moment after a shot this is ahead of what the server has told us. */
    static int loaded(ItemStack stack) {
        int told = GunItem.loaded(stack);
        return expected >= 0 ? Math.min(told, (int) expected) : told;
    }

    private static void load(LocalPlayer player, Gun gun) {
        if (loaded(player.getMainHandItem()) >= Build.of(player.getMainHandItem()).magazine() || mine() == null || mine().reloading()) return;
        if (Gunner.carried(player, gun) == 0) {
            player.sendOverlayMessage(Neon.styled(Neon.Type.TITLE, Component.translatable("hud.chromeneon.no_ammo", gun.ammo().getName(new ItemStack(gun.ammo())))));
            return;
        }
        expected = -1;
        Network.hands(Network.RELOAD);
    }

    private static void shoot(Minecraft mc, LocalPlayer player, Gun gun) {
        Holding own = Holding.of(player);
        if (own.gun != gun) return;
        int loaded = loaded(player.getMainHandItem());
        if (own.reloading()) {
            if (gun != Gun.SHOTGUN || loaded == 0) {
                eager = 0;
                return;
            }
            own.stopReload();
        }
        eager = 0;
        if (loaded <= 0) {
            Holding.sound(player, ModSounds.DRY_FIRE.get(), 0.6F, 1);
            wait = 8;
            load(player, gun);
            return;
        }
        Network.fire(player.getYRot(), player.getXRot());
        if (!player.hasInfiniteMaterials()) {
            expected = loaded - 1;
            settle = 12;
        }
        wait += gun.wait / Cyberware.shown.skills.perk.hands.rate();
        Build build = Build.of(player.getMainHandItem());
        own.fire(player);
        heat = Math.min(1.4F, heat + build.heat());
        Moves.Grip grip = Moves.of(gun);
        boolean calm = ClientConfig.calm();
        float side = player.getRandom().nextFloat() * 2 - 1, steady = aiming ? 0.75F : 1;
        steady *= com.chromeneon.cyberware.Cyberware.shown.recoil() * build.recoil();
        kick += grip.view() * steady * (calm ? 0.25F : 1);
        roll += calm ? 0 : side * grip.view() * 0.45F * steady;
        climb += grip.climb() * steady;
        player.setYRot(player.getYRot() + side * grip.climb() * 0.35F * steady);
        if (gun != Gun.SHOTGUN && gun != Gun.SNIPER) Casings.eject(own); // these do it when you work the pump or the bolt
        GunHud.fired();
    }

    /** After everything has moved. */
    public static void after() {
        LocalPlayer player = Minecraft.getInstance().player;
        kickBefore = kick;
        rollBefore = roll;
        if (player == null) {
            kick = roll = climb = 0;
            target = null;
            return;
        }
        float time = TimeSlow.speed(player);
        wait = Math.max(0, wait - time);
        eager = Math.max(0, eager - 1);
        heat = Math.max(0, heat - 0.09F * time);
        if (settle > 0 && --settle <= 0) expected = -1;
        kick *= 1 - 0.38F * time;
        roll *= 1 - 0.42F * time;
        if (Math.abs(kick) < 0.02F) kick = 0;
        if (Math.abs(roll) < 0.02F) roll = 0;
        float up = climb * 0.6F;
        climb -= up;
        if (climb < 0.01F) climb = 0;
        if (up > 0.001F) player.setXRot(Math.clamp(player.getXRot() - up, -90, 90));
        LivingEntity before = target;
        Build now = Build.of(player.getMainHandItem());
        target = now != null && now.steers() ? SmartAim.find(player, player.getYRot(), player.getXRot(), aiming, now.gun() == Gun.SMART_RIFLE ? Cyberware.shown.tier(ImplantType.SMART_LINK) : null) : null;
        if (target != null && target != before) GunHud.locked();
    }

    /** How much slower the mouse turns you while you look through a scope. */
    public static double turning() {
        Holding own = mine();
        return own == null || own.build == null || own.gun == null || !own.build.scoped() ? 1 : 1 - Moves.zoom(own.build) * own.aim() * 0.92;
    }

    /** How far shots may stray right now, in degrees. The server works it out the same way. */
    static float spread(LocalPlayer player, Gun gun) {
        return Build.of(player.getMainHandItem()).spread(aiming) * (1 + heat) * Cyberware.shown.recoil() * Cyberware.shown.skills.perk.spread() * (player.isSprinting() && !com.chromeneon.cyberware.Skills.has(player, com.chromeneon.cyberware.Perk.MULTITASKER) ? 1.6F : player.isCrouching() ? 0.75F : 1);
    }
}
