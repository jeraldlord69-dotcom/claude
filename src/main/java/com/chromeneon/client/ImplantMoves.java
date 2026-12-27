package com.chromeneon.client;

import com.chromeneon.client.body.FirstPersonArms;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Perk;
import com.chromeneon.cyberware.Perks;
import com.chromeneon.cyberware.Skills;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.network.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.InputEvent;

/** What the normal keys do with implants: jumping again in mid-air, punching with both arms, and leaping with blades. */
final class ImplantMoves {
    private static boolean jumpWasDown, left, sendLeft;
    private static int jumps;
    private static boolean springing; // sneak and jump were pressed together with Fortified Ankles

    private ImplantMoves() {}

    static void listen() {
        InputEvent.InteractionKeyMappingTriggered.Attack.BUS.addListener((InputEvent.InteractionKeyMappingTriggered.Attack event) -> alternate(event));
        InputEvent.InteractionKeyMappingTriggered.Attack.BUS.addListener((InputEvent.InteractionKeyMappingTriggered.Attack event) -> lunge());
        InputEvent.InteractionKeyMappingTriggered.UseItem.BUS.addListener(ImplantMoves::leap);
        InputEvent.InteractionKeyMappingTriggered.UseItem.BUS.addListener(ImplantMoves::rocket);
    }

    /** Runs just before the player moves, so the jump off the ground is never mistaken for one in mid-air. */
    static void before() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        boolean down = mc.options.keyJump.isDown() && mc.gui.screen() == null, pressed = down && !jumpWasDown;
        jumpWasDown = down;
        if (!down) Cyberware.jumpedInAir = false;
        if (player == null) return;
        slide(player);
        boolean grounded = player.onGround() || player.isInWater() || player.isInLava() || player.onClimbable() || player.isPassenger();
        if (grounded) jumps = 0;
        Tier ankles = Cyberware.shown.tier(ImplantType.FORTIFIED_ANKLES);
        springing = pressed && ankles != null && player.onGround() && mc.options.keyShift.isDown() && !player.isPassenger() && !player.getAbilities().flying;
        Tier legs = Cyberware.shown.tier(ImplantType.REINFORCED_TENDONS);
        if (!pressed || grounded || legs == null || jumps >= Stats.airJumps(legs) || player.fallDistance > Stats.fallLimit(legs)) return;
        if (player.getAbilities().mayfly || player.isFallFlying() || player.isSpectator()) return;
        jumps++;
        Cyberware.jumpedInAir = true;
        Vec3 way = player.getDeltaMovement(), ahead = Vec3.directionFromRotation(0, player.getYRot()).scale(player.isSprinting() ? 0.1 : 0);
        player.setDeltaMovement(way.x + ahead.x, Stats.jumpPower(legs), way.z + ahead.z);
        player.resetFallDistance();
        Network.use(Cyberware.Action.AIR_JUMP);
    }

    /** A quick step to where you are walking, or backwards when you stand still. */
    static void dodge(LocalPlayer player, boolean dash) {
        var keys = Minecraft.getInstance().options;
        int ahead = (keys.keyUp.isDown() ? 1 : 0) - (keys.keyDown.isDown() ? 1 : 0), side = (keys.keyRight.isDown() ? 1 : 0) - (keys.keyLeft.isDown() ? 1 : 0);
        if (ahead == 0 && side == 0) ahead = -1;
        if (player.isPassenger() || player.isFallFlying()) return;
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot()).scale(ahead).add(Vec3.directionFromRotation(0, player.getYRot() + 90).scale(side)).normalize().scale((dash ? reach(player, ahead, side) : 1) * (player.onGround() || dash && Skills.has(player, Perk.AIR_DASH, 3) ? Stats.DODGE_PUSH : Stats.DODGE_PUSH * 0.6));
        player.setDeltaMovement(way.x, player.onGround() ? 0.14 : Math.max(0.05, player.getDeltaMovement().y), way.z);
    }

    /** How far a dash with the perks goes: a little further in the air, and twice as far towards an enemy, but never past them. */
    private static double reach(LocalPlayer player, int ahead, int side) {
        double far = Skills.has(player, Perk.AIR_DASH, 2) ? 1.2 : 1;
        if (!Skills.has(player, Perk.MAD_DASH)) return far;
        Vec3 way = Vec3.directionFromRotation(0, player.getYRot()).scale(ahead).add(Vec3.directionFromRotation(0, player.getYRot() + 90).scale(side)).normalize();
        double least = 99;
        for (LivingEntity mob : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(12, 3, 12))) {
            Vec3 to = mob.position().subtract(player.position()).multiply(1, 0, 1);
            if (mob != player && com.chromeneon.weapon.SmartAim.isEnemy(mob) && to.length() > 2 && to.normalize().dot(way) > 0.85) least = Math.min(least, to.length());
        }
        return least > 90 ? far : far * Math.clamp((least - 1.5) / 4, 1, 2);
    }

    private static int slid;
    private static boolean crouchWasDown;
    /** Sneaking while you run lets you slide. */
    private static void slide(LocalPlayer player) {
        boolean down = Minecraft.getInstance().options.keyShift.isDown() && Minecraft.getInstance().gui.screen() == null, pressed = down && !crouchWasDown;
        crouchWasDown = down;
        if (slid > 0) slid--;
        double fast = player.getDeltaMovement().horizontalDistance();
        if (!pressed || slid > 0 || !player.onGround() || !wasSprinting || fast < 0.1 || player.isPassenger() || !Skills.has(player, Perk.POWER_SLIDE)) return;
        slid = Perks.SLIDE_REST;
        Vec3 way = player.getDeltaMovement().multiply(1, 0, 1).normalize().scale(1.05);
        player.setDeltaMovement(way.x, -0.05, way.z);
        Network.use(Cyberware.Action.SLIDE);
    }
    private static boolean wasSprinting;

    static void after() {
        LocalPlayer glider = Minecraft.getInstance().player;
        if (glider != null) {
            wasSprinting = glider.isSprinting();
            if (!glider.onGround() && !glider.isPassenger() && !glider.isFallFlying() && !glider.getAbilities().flying && Skills.has(glider, Perk.AERIAL_ACROBAT)) { // more say over where you go in the air
                var keys = Minecraft.getInstance().options;
                int ahead = (keys.keyUp.isDown() ? 1 : 0) - (keys.keyDown.isDown() ? 1 : 0), side = (keys.keyRight.isDown() ? 1 : 0) - (keys.keyLeft.isDown() ? 1 : 0);
                Vec3 now = glider.getDeltaMovement(), way = Vec3.directionFromRotation(0, glider.getYRot()).scale(ahead).add(Vec3.directionFromRotation(0, glider.getYRot() + 90).scale(side));
                if (way.lengthSqr() > 0 && now.horizontalDistance() < 0.55) glider.setDeltaMovement(now.add(way.normalize().scale(0.022)));
            }
        }
        LocalPlayer jumper = Minecraft.getInstance().player;
        Tier ankles = Cyberware.shown.tier(ImplantType.FORTIFIED_ANKLES);
        if (springing && jumper != null && ankles != null && !jumper.onGround() && jumper.getDeltaMovement().y > 0.2) { // the normal jump just happened, make it a high one
            Vec3 way = jumper.getDeltaMovement(), look = Vec3.directionFromRotation(0, jumper.getYRot()).scale(Minecraft.getInstance().options.keyUp.isDown() ? 0.35 : 0);
            jumper.setDeltaMovement(way.x + look.x, Stats.leapPower(ankles), way.z + look.z);
            Network.use(Cyberware.Action.HIGH_JUMP);
        }
        springing = false;
        if (sendLeft && Minecraft.getInstance().player != null) Network.use(Cyberware.Action.LEFT_PUNCH);
        sendLeft = false;
    }

    /** Every other attack comes from the left arm. */
    private static void alternate(InputEvent.InteractionKeyMappingTriggered.Attack event) {
        Minecraft mc = Minecraft.getInstance();
        if (!FirstPersonArms.ready(mc.player) || !mc.player.getOffhandItem().isEmpty() || mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.BLOCK) return;
        left = !left;
        if (!left) return;
        event.setSwingHand(false);
        mc.player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, false);
        sendLeft = true; // after the attack itself, because a swing starts the recharge
    }

    /** The use key with a Projectile Launcher and an empty hand, as long as you aren't clicking on something. */
    private static boolean rocket(InputEvent.InteractionKeyMappingTriggered.UseItem event) {
        Minecraft mc = Minecraft.getInstance();
        if (Cyberware.shown.tier(ImplantType.PROJECTILE_LAUNCHER) == null || event.getHand() != InteractionHand.MAIN_HAND || !mc.player.getMainHandItem().isEmpty()) return false;
        if (mc.hitResult != null && (mc.hitResult.getType() == HitResult.Type.ENTITY && !(((net.minecraft.world.phys.EntityHitResult) mc.hitResult).getEntity() instanceof net.minecraft.world.entity.monster.Enemy)
                || mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult block && mc.hitResult.getType() == HitResult.Type.BLOCK && mc.level.getBlockState(block.getBlockPos()).getMenuProvider(mc.level, block.getBlockPos()) != null)) return false;
        event.setSwingHand(false);
        if (Cyberware.shown.waiting(ImplantType.PROJECTILE_LAUNCHER) > 0) CyberHud.deny(ImplantType.PROJECTILE_LAUNCHER);
        else Network.use(Cyberware.Action.ROCKET);
        return true;
    }

    /** The use key with blades out: leap at whoever you look at, as long as nothing closer wants that click. */
    private static boolean leap(InputEvent.InteractionKeyMappingTriggered.UseItem event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Tier blades = Cyberware.shown.tier(ImplantType.MANTIS_BLADES);
        if (blades == null || !Cyberware.shown.bladesOut || event.getHand() != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty()) return false;
        if (mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS) return false;
        LivingEntity target = aim(player, Stats.leapRange(blades));
        if (target == null) return false;
        event.setSwingHand(false);
        if (Cyberware.shown.leapWait > 0) CyberHud.deny(ImplantType.MANTIS_BLADES);
        else Network.leap(target.getId());
        return true;
    }

    /** Flash and Thunderclap: striking at someone just out of reach takes you there. */
    private static void lunge() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.hitResult != null && mc.hitResult.getType() != HitResult.Type.MISS || !Skills.has(player, Perk.FLASH_AND_THUNDERCLAP) || player.getAttackStrengthScale(0.5F) < 0.9F) return;
        LivingEntity target = aim(player, com.chromeneon.cyberware.Combat.LUNGE);
        if (target != null && com.chromeneon.weapon.SmartAim.isEnemy(target)) Network.leap(target.getId());
    }

    private static LivingEntity aim(LocalPlayer player, float range) {
        Vec3 from = player.getEyePosition(), to = from.add(player.getLookAngle().scale(range));
        to = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity mob : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range))) {
            if (mob == player || !mob.isAlive() || mob.isSpectator() || !mob.isPickable() || mob instanceof OwnableEntity pet && pet.getOwner() == player) continue;
            var spot = mob.getBoundingBox().inflate(0.45).clip(from, to); // a little forgiving
            double away = spot.map(from::distanceToSqr).orElse(Double.MAX_VALUE);
            if (away < nearest) {
                nearest = away;
                best = mob;
            }
        }
        return best;
    }
}
