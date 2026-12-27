package com.chromeneon.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Vector3f;

/** Your own arms with implants in them. The game only shows one empty hand; implanted arms work as a pair. */
public final class FirstPersonArms {
    private static final float SHOULDER_X = 0.62F, SHOULDER_Y = -0.75F, SHOULDER_Z = -0.25F;

    private FirstPersonArms() {}

    public static void listen() {
        RenderArmEvent.BUS.addListener(FirstPersonArms::arm);
        RenderHandEvent.BUS.addListener(FirstPersonArms::hand);
    }

    /** Whether these arms can fight right now: an empty hand, and blades must be out. */
    public static boolean ready(LocalPlayer player) {
        Looks.Shown shown = player == null ? null : Looks.get(player.getId());
        return shown != null && player.getMainHandItem().isEmpty() && (shown.look.heavy() + shown.look.wire() > 0 || shown.look.mantis() > 0 && shown.look.bladesOut());
    }

    /** Adds the implant to an arm. Gorilla Arms replace it. True means the game should not draw its own. */
    private static boolean arm(RenderArmEvent event) {
        var player = Minecraft.getInstance().player;
        Looks.Shown shown = player == null ? null : Looks.get(player.getId());
        if (shown == null || shown.look.heavy() + shown.look.mantis() + shown.look.wire() + shown.look.launcher() == 0) return false;
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        PoseStack pose = event.getPoseStack();
        var swinging = player.getCurrentSwing();
        boolean mine = swinging != null && (swinging.hand() == InteractionHand.MAIN_HAND) == (event.getArm() == player.getMainArm());
        float swing = mine ? player.getSwingAnimation(Minecraft.getInstance().gameRenderer.mainCamera().getCameraEntityPartialTicks(Minecraft.getInstance().getDeltaTracker())) : 0;
        pose.pushPose();
        implant(pose, right);
        if (shown.look.shell() > 0) pose.scale(0.8F, 0.86F, 0.8F); // or you would see nothing else
        BodyLayer.arm(shown, pose, event.getNodeCollector(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, right, swing);
        pose.popPose();
        return shown.look.gorilla() + shown.look.shell() > 0;
    }

    /** Draws both arms while blades are out, and the second arm for a pair of fists. */
    private static boolean hand(RenderHandEvent event) {
        var mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isInvisible() || !event.getItemStack().isEmpty() || !player.getMainHandItem().isEmpty()) return false;
        Looks.Shown shown = Looks.get(player.getId());
        if (shown == null) return false;
        boolean main = event.getHand() == InteractionHand.MAIN_HAND, blades = shown.look.mantis() > 0 && !shown.folded() && shown.look.shell() == 0;
        boolean wire = !blades && shown.look.wire() > 0 && shown.look.shell() == 0;
        if (!blades && !wire && (main || shown.look.heavy() == 0)) return false;
        if (wire && !main && !BladeMoves.cutting(shown.cut())) return false; // the second hand only comes up to throw
        boolean right = main == (player.getMainArm() == HumanoidArm.RIGHT);
        int side = right ? 1 : -1;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        if (wire) {
            float time = player.tickCount + event.getPartialTick(), away = event.getEquipProgress() + (main ? 0 : 1 - BladeMoves.smooth(Math.min(shown.cut(), BladeMoves.CUT - shown.cut()) / 1.5F));
            PoseStack own = new PoseStack();
            bladeArm(own, shown, right, main, shown.cut(right), time, away, 1);
            implant(own, right);
            Wire.draw(pose, event.getNodeCollector(), shown, right, own.last().pose().transformPosition(new Vector3f(right ? -1 / 16F : 1 / 16F, 10 / 16F, 0)), true);
            bladeArm(pose, shown, right, main, shown.cut(right), time, away, 1);
        } else if (blades) {
            float held = BladeMoves.smooth(shown.out() * 1.3F);
            float lower = event.getEquipProgress() + (main ? 0 : 1 - BladeMoves.smooth(shown.out() * 2.2F)), time = player.tickCount + event.getPartialTick();
            Trail.draw(pose, event.getNodeCollector(), shown, right, (p, then) -> {
                bladeArm(p, shown, right, main, then, time, lower, held);
                implant(p, right);
            });
            bladeArm(pose, shown, right, main, shown.cut(right), time, lower, held);
        } else {
            fist(pose, side, event.getSwingProgress(), event.getEquipProgress());
        }
        var renderer = mc.getEntityRenderDispatcher().getPlayerRenderers().get(player.getSkin().model());
        var skin = player.getSkin().body().texturePath();
        if (right) renderer.submitRightHand(pose, event.getNodeCollector(), event.getPackedLight(), skin, player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
        else renderer.submitLeftHand(pose, event.getNodeCollector(), event.getPackedLight(), skin, player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
        pose.popPose();
        return true;
    }

    /** Where the implant sits on an arm. */
    private static void implant(PoseStack pose, boolean right) {
        pose.translate((right ? -5 : 5) / 16F, 2 / 16F, 0);
        pose.rotate(Axis.ZP, right ? 0.1F : -0.1F);
    }

    /** The same steps the game takes for the hand it draws itself. */
    private static void fist(PoseStack pose, int side, float swing, float away) {
        float root = Mth.sqrt(swing);
        pose.translate(side * (-0.3F * Mth.sin(root * Mth.PI) + 0.64F), 0.4F * Mth.sin(root * Mth.TWO_PI) - 0.6F - 0.6F * away, -0.4F * Mth.sin(swing * Mth.PI) - 0.72F);
        pose.rotateDegrees(Axis.YP, side * 45);
        pose.rotateDegrees(Axis.YP, side * Mth.sin(root * Mth.PI) * 70);
        pose.rotateDegrees(Axis.ZP, side * Mth.sin(swing * swing * Mth.PI) * -20);
        pose.translate(side * -1F, 3.6F, 3.5F);
        pose.rotateDegrees(Axis.ZP, side * 120);
        pose.rotateDegrees(Axis.XP, 200);
        pose.rotateDegrees(Axis.YP, side * -135);
        pose.translate(side * 5.6F, 0, 0);
    }

    /** Holds a blade: starts from the game's own pose, then turns the whole arm around the shoulder. */
    private static void bladeArm(PoseStack pose, Looks.Shown shown, boolean right, boolean main, float cut, float time, float lower, float held) {
        int side = right ? 1 : -1;
        float out = shown.out();
        float[] at = BladeMoves.rest(BladeMoves.OWN_READY, BladeMoves.OWN_RUN, BladeMoves.OWN_LEAP, shown.running(), shown.leaping(), time, shown.stride() + (right ? 0 : Mth.PI), main);
        at = BladeMoves.cut(at, BladeMoves.OWN[shown.kind], cut);
        float flick = Mth.sin(Mth.PI * Math.clamp(out, 0, 1)); // the arm throws the blade open
        pose.translate(side * (SHOULDER_X + held * at[3]), SHOULDER_Y + held * at[4], SHOULDER_Z - held * at[5]);
        pose.rotateDegrees(Axis.YP, side * (held * at[1] + 10 * flick));
        pose.rotateDegrees(Axis.XP, held * at[0] + 14 * flick);
        pose.rotateDegrees(Axis.ZP, side * (held * at[2] - 16 * flick));
        pose.translate(-side * SHOULDER_X, -SHOULDER_Y, -SHOULDER_Z);
        fist(pose, side, 0, lower);
    }
}
