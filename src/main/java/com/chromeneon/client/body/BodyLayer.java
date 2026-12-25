package com.chromeneon.client.body;

import com.chromeneon.client.weapon.Carried;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;

/** Draws fitted implants on a player: arms, legs and the Sandevistan along the spine. */
public class BodyLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public BodyLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        Carried.lights(getParentModel(), state, pose, out);
        Looks.Shown shown = Looks.get(state.id);
        if (shown == null || state.isInvisible) return;
        PlayerModel model = getParentModel();
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        var look = shown.look;
        pose.pushPose();
        model.root().translateAndRotate(pose);
        for (HumanoidArm side : HumanoidArm.values()) {
            boolean right = side == HumanoidArm.RIGHT;
            if (look.gorilla() + look.mantis() > 0) {
                boolean main = side == state.mainArm;
                float swing = state.currentSwing != null && (state.currentSwing.hand() == InteractionHand.MAIN_HAND) == main ? state.swingAnimation : 0;
                pose.pushPose();
                (right ? model.rightArm : model.leftArm).translateAndRotate(pose);
                arm(shown, pose, out, light, overlay, right, swing);
                pose.popPose();
                if (look.mantis() > 0) trail(shown, state, right ? model.rightArm : model.leftArm, right, pose, out);
            }
            if (look.legs() > 0) {
                pose.pushPose();
                (right ? model.rightLeg : model.leftLeg).translateAndRotate(pose);
                mirror(pose, right);
                BodyMesh.get("body/tendon_leg").draw(pose, out, light, overlay, "body/tendon_leg_" + look.legs(), (part, p) -> {});
                pose.popPose();
            }
        }
        if (look.spine() > 0) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            pose.translate(0, 6.4F / 16, 2.7F / 16);
            pose.rotateDegrees(Axis.YP, 180);
            pose.scale(0.4F, 0.4F, 0.4F);
            BodyMesh.get("item/sandevistan").draw(pose, out, light, overlay, "item/sandevistan_" + look.spine(), (part, p) -> {});
            pose.popPose();
        }
        pose.popPose();
    }

    /** The models are made for the right side. */
    private static void mirror(PoseStack pose, boolean right) { if (!right) pose.scale(-1, 1, 1); }

    /** One arm, at the shoulder and pointing down. Also used for the arms you see yourself. */
    static void arm(Looks.Shown shown, PoseStack pose, SubmitNodeCollector out, int light, int overlay, boolean right, float swing) {
        mirror(pose, right);
        if (shown.look.gorilla() > 0) {
            float hit = swing <= 0 ? 0 : Mth.sin(Mth.sqrt(swing) * Mth.PI); // the ram shoots forward and slides back
            BodyMesh.get("body/gorilla_arm").draw(pose, out, light, overlay, "body/gorilla_arm_" + shown.look.gorilla(), (part, p) -> {
                if (part.equals("ram")) p.translate(0, (hit * 3.4F - 1.2F) / 16, 0);
                else if (part.equals("fist")) p.translate(0, hit * 0.7F / 16, 0);
            });
        } else {
            float open = shown.out(), age = shown.cut(right), force = BladeMoves.force(age), flex = BladeMoves.flex(shown.kind, age);
            BodyMesh.get("body/mantis_arm").draw(pose, out, light, overlay, "body/mantis_arm_" + shown.look.mantis(), (part, p) -> {
                switch (part) {
                    case "flap" -> p.rotateDegrees(Axis.ZP, BladeMoves.cover(open));
                    case "blade" -> p.rotateDegrees(Axis.XP, -BladeMoves.spar(open) + flex * 0.35F);
                    case "tip" -> p.rotateDegrees(Axis.XP, BladeMoves.tip(open) + flex);
                    case "point" -> p.translate(0, (-4.9F * BladeMoves.hidden(open) + 0.9F * force) / 16, 0); // reaches a little further in a cut
                    default -> {}
                }
            });
        }
    }

    /** The light behind a cutting blade: the arm is put back where it was a moment ago, again and again. */
    private static void trail(Looks.Shown shown, AvatarRenderState state, ModelPart arm, boolean right, PoseStack pose, SubmitNodeCollector out) {
        int side = right ? 1 : -1;
        Trail.draw(pose, out, shown, right, (p, then) -> {
            float[] angles = Looks.angles(shown, state, right, then);
            float chest = BladeMoves.chest(shown.kind, then) * (shown.rightCuts ? 1 : -1) * Mth.DEG_TO_RAD;
            p.translate(-side * Mth.cos(chest) * 5 / 16, arm.y / 16, side * Mth.sin(chest) * 5 / 16);
            p.rotate(new Quaternionf().rotationZYX(angles[2] * side * Mth.DEG_TO_RAD, angles[1] * side * Mth.DEG_TO_RAD + chest, angles[0] * Mth.DEG_TO_RAD));
        });
    }
}
