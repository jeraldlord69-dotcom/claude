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

/** Your own arms with implants in them. The game only shows one empty hand; implanted arms work as a pair. */
public final class FirstPersonArms {
    private FirstPersonArms() {}

    public static void listen() {
        RenderArmEvent.BUS.addListener(FirstPersonArms::arm);
        RenderHandEvent.BUS.addListener(FirstPersonArms::hand);
    }

    /** Whether these arms can fight right now: an empty hand, and blades must be out. */
    public static boolean ready(LocalPlayer player) {
        Looks.Shown shown = player == null ? null : Looks.get(player.getId());
        return shown != null && player.getMainHandItem().isEmpty() && (shown.look.gorilla() > 0 || shown.look.mantis() > 0 && shown.look.bladesOut());
    }

    /** Adds the implant to an arm. Gorilla Arms replace it. True means the game should not draw its own. */
    private static boolean arm(RenderArmEvent event) {
        var player = Minecraft.getInstance().player;
        Looks.Shown shown = player == null ? null : Looks.get(player.getId());
        if (shown == null || shown.look.gorilla() + shown.look.mantis() == 0) return false;
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        PoseStack pose = event.getPoseStack();
        var swinging = player.getCurrentSwing();
        boolean mine = swinging != null && (swinging.hand() == InteractionHand.MAIN_HAND) == (event.getArm() == player.getMainArm());
        float swing = mine ? player.getSwingAnimation(Minecraft.getInstance().gameRenderer.mainCamera().getCameraEntityPartialTicks(Minecraft.getInstance().getDeltaTracker())) : 0;
        pose.pushPose();
        pose.translate((right ? -5 : 5) / 16F, 2 / 16F, 0);
        pose.rotate(Axis.ZP, right ? 0.1F : -0.1F);
        BodyLayer.arm(shown, pose, event.getNodeCollector(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, right, swing);
        pose.popPose();
        return shown.look.gorilla() > 0;
    }

    /** Draws the second arm when that hand is empty too. */
    private static boolean hand(RenderHandEvent event) {
        var mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (event.getHand() != InteractionHand.OFF_HAND || !event.getItemStack().isEmpty() || player == null || player.isInvisible()) return false;
        Looks.Shown shown = Looks.get(player.getId());
        if (shown == null || !player.getMainHandItem().isEmpty() || shown.look.gorilla() == 0 && shown.out() <= 0) return false;
        boolean right = player.getMainArm() == HumanoidArm.LEFT;
        int side = right ? 1 : -1;
        float swing = event.getSwingProgress(), root = Mth.sqrt(swing), away = Math.max(event.getEquipProgress(), shown.look.gorilla() > 0 ? 0 : 1 - shown.out());
        PoseStack pose = event.getPoseStack();
        // The same steps the game takes for the main hand
        pose.pushPose();
        pose.translate(side * (-0.3F * Mth.sin(root * Mth.PI) + 0.64F), 0.4F * Mth.sin(root * Mth.TWO_PI) - 0.6F - 0.6F * away, -0.4F * Mth.sin(swing * Mth.PI) - 0.72F);
        pose.rotateDegrees(Axis.YP, side * 45);
        pose.rotateDegrees(Axis.YP, side * Mth.sin(root * Mth.PI) * 70);
        pose.rotateDegrees(Axis.ZP, side * Mth.sin(swing * swing * Mth.PI) * -20);
        pose.translate(side * -1F, 3.6F, 3.5F);
        pose.rotateDegrees(Axis.ZP, side * 120);
        pose.rotateDegrees(Axis.XP, 200);
        pose.rotateDegrees(Axis.YP, side * -135);
        pose.translate(side * 5.6F, 0, 0);
        var renderer = mc.getEntityRenderDispatcher().getPlayerRenderers().get(player.getSkin().model());
        var skin = player.getSkin().body().texturePath();
        if (right) renderer.submitRightHand(pose, event.getNodeCollector(), event.getPackedLight(), skin, player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
        else renderer.submitLeftHand(pose, event.getNodeCollector(), event.getPackedLight(), skin, player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
        pose.popPose();
        return true;
    }
}
