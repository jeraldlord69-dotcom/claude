package com.chromeneon.client.body;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.mesh.Boxes;
import com.chromeneon.client.weapon.Carried;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Look;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws fitted implants on a player: arms, legs and the Sandevistan along the spine. */
public class BodyLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public BodyLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        Carried.lights(getParentModel(), state, pose, out);
        Looks.Shown shown = Looks.get(state.id);
        PlayerModel model = getParentModel();
        if (shown != null && (shown.look.hidden() || shown.look.raging() && !state.isInvisible)) aura(shown.look.hidden(), model, state, pose, out);
        if (shown == null || state.isInvisible) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        var look = shown.look;
        pose.pushPose();
        model.root().translateAndRotate(pose);
        if (look.shell() > 0) { // everything you wear is somewhere inside
            lampguard(model, look.shell(), pose, out, light, overlay);
            pose.popPose();
            return;
        }
        for (HumanoidArm side : HumanoidArm.values()) {
            boolean right = side == HumanoidArm.RIGHT;
            if (look.gorilla() + look.mantis() + look.wire() + look.launcher() > 0 || (look.kiln() & Look.FISTS) != 0) {
                boolean main = side == state.mainArm;
                float swing = state.currentSwing != null && (state.currentSwing.hand() == InteractionHand.MAIN_HAND) == main ? state.swingAnimation : 0;
                pose.pushPose();
                (right ? model.rightArm : model.leftArm).translateAndRotate(pose);
                arm(shown, pose, out, light, overlay, right, swing);
                pose.popPose();
                if (look.wire() > 0 && shown.whip) Wire.draw(pose, out, shown, right, hand(pose, right ? model.rightArm : model.leftArm, right), false);
                if (look.mantis() > 0) trail(shown, state, right ? model.rightArm : model.leftArm, right, pose, out);
            }
            if ((look.kiln() & Look.STRIDERS) != 0) {
                pose.pushPose();
                (right ? model.rightLeg : model.leftLeg).translateAndRotate(pose);
                String end = right ? "_r" : "_l";
                Boxes.get("kiln").draw(pose, out, "thigh" + end, "kiln", right ? -1.9F : 1.9F, 12, 0, light, overlay);
                Boxes.get("kiln").draw(pose, out, "boot" + end, "kiln", right ? -1.9F : 1.9F, 12, 0, light, overlay);
                pose.popPose();
            }
            if (look.legs() + look.ankles() > 0) {
                pose.pushPose();
                (right ? model.rightLeg : model.leftLeg).translateAndRotate(pose);
                mirror(pose, right);
                String brace = look.legs() > 0 ? "body/tendon_leg" : "body/ankle_leg";
                BodyMesh.get(brace).draw(pose, out, light, overlay, brace + "_" + (look.legs() + look.ankles()), (part, p) -> {});
                pose.popPose();
            }
        }
        if ((look.kiln() & Look.HEART) != 0) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            Boxes.get("kiln").draw(pose, out, "furnace", "kiln", 0, 0, 0, light, overlay);
            pose.popPose();
        }
        if ((look.kiln() & Look.ROOK) != 0) {
            pose.pushPose();
            model.body.translateAndRotate(pose);
            Boxes.get("rook").draw(pose, out, "back", "rook", 0, 0, 0, light, overlay);
            for (int side = 0; side < 2; side++) cranes(shown, state, pose, out, light, overlay, side == 0);
            pose.popPose();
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

    /** The metal Ashwing pulls together. When there isn't much of it, it only covers your chest and arms. */
    private static void lampguard(PlayerModel model, int shell, PoseStack pose, SubmitNodeCollector out, int light, int overlay) {
        for (ModelPart part : new ModelPart[] {model.body, model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg}) {
            if (shell < 2 && (part == model.head || part == model.rightLeg || part == model.leftLeg)) continue;
            String name = part == model.body ? "body/lamp_chest" : part == model.head ? "body/lamp_head" : part == model.rightArm || part == model.leftArm ? "body/lamp_arm" : "body/lamp_leg";
            pose.pushPose();
            part.translateAndRotate(pose);
            mirror(pose, part != model.leftArm && part != model.leftLeg);
            BodyMesh.get(name).draw(pose, out, light, overlay, name, (piece, p) -> {});
            pose.popPose();
        }
    }

    /** The second pair of arms: folded over the shoulders, and over your head in a cut. The joints are the same as on Sable Rook. */
    private static void cranes(Looks.Shown shown, AvatarRenderState state, PoseStack pose, SubmitNodeCollector out, int light, int overlay, boolean right) {
        float way = right ? 1 : -1, sway = Mth.sin(state.ageInTicks * 0.05F + (right ? 0 : 2.1F)) * 4, t = Math.clamp((net.minecraft.util.Util.getMillis() - shown.struck) / 520F, 0, 1), cut = Mth.sin(t * Mth.PI);
        String end = right ? "_r" : "_l";
        pose.pushPose();
        pose.scale(0.86F, 0.86F, 0.86F);
        float[][] joints = {{-3 * way, 3, 3}, {-3 * way, 12, 3}, {-3 * way, 20, 3}};
        float[] turns = {Mth.lerp(cut, 148 + sway, 288), Mth.lerp(cut, 64 - sway, 12), Mth.lerp(cut, 86 + sway, 4)};
        String[] names = {"arm2", "fore2", "edge"};
        for (int i = 0; i < 3; i++) {
            float[] at = joints[i], before = i == 0 ? new float[3] : joints[i - 1];
            pose.translate((at[0] - before[0]) / 16, (at[1] - before[1]) / 16, (at[2] - before[2]) / 16);
            if (i == 0) pose.rotateDegrees(Axis.ZP, way * Mth.lerp(cut, 20, -8));
            pose.rotateDegrees(Axis.XP, turns[i]);
            Boxes.get("rook").draw(pose, out, names[i] + end, "rook", at[0], at[1], at[2], light, overlay);
        }
        pose.popPose();
    }

    private static final Identifier SHIMMER = ChromeNeon.id("textures/entity/shimmer.png"), FURY = ChromeNeon.id("textures/entity/fury.png");

    /** A thin film of moving light over the whole body: bent air for Optical Camo, a red glow for Berserk. */
    private static void aura(boolean hidden, PlayerModel model, AvatarRenderState state, PoseStack pose, SubmitNodeCollector out) {
        float move = ClientConfig.calm() ? 0 : state.ageInTicks * (hidden ? 0.006F : 0.012F);
        boolean mine = Minecraft.getInstance().player != null && state.id == Minecraft.getInstance().player.getId();
        out.submitModel(model, state, pose, RenderTypes.energySwirl(hidden ? SHIMMER : FURY, move % 1, move * 0.6F % 1), 0xF000F0, OverlayTexture.NO_OVERLAY, hidden ? mine ? 0xFF505050 : 0xFF1E1E1E : 0xFFC0C0C0, null, 0);
    }

    /** Where a hand is, seen from in front of the chest: x to their right, y up, and forwards is negative z. */
    private static Vector3f hand(PoseStack pose, ModelPart arm, boolean right) {
        PoseStack own = new PoseStack();
        arm.translateAndRotate(own);
        Vector3f at = own.last().pose().transformPosition(new Vector3f(right ? -1 / 16F : 1 / 16F, 10 / 16F, 0));
        return new Vector3f(-at.x, -at.y, at.z);
    }

    /** The models are made for the right side. */
    private static void mirror(PoseStack pose, boolean right) { if (!right) pose.scale(-1, 1, 1); }

    /** One arm, at the shoulder and pointing down. Also used for the arms you see yourself. */
    static void arm(Looks.Shown shown, PoseStack pose, SubmitNodeCollector out, int light, int overlay, boolean right, float swing) {
        if (shown.look.shell() > 0) {
            mirror(pose, right);
            BodyMesh.get("body/lamp_arm").draw(pose, out, light, overlay, "body/lamp_arm", (part, p) -> {});
            return;
        }
        if ((shown.look.kiln() & Look.FISTS) != 0) {
            String end = right ? "_r" : "_l";
            for (String part : new String[] {"pad", "fist"}) Boxes.get("kiln").draw(pose, out, part + end, "kiln", right ? -5 : 5, 2, 0, light, overlay);
            return;
        }
        if (shown.look.launcher() > 0) {
            launcher(pose, out, light, overlay, right);
            return;
        }
        mirror(pose, right);
        if (shown.look.gorilla() > 0) {
            float hit = swing <= 0 ? 0 : Mth.sin(Mth.sqrt(swing) * Mth.PI); // the ram shoots forward and slides back
            BodyMesh.get("body/gorilla_arm").draw(pose, out, light, overlay, "body/gorilla_arm_" + shown.look.gorilla(), (part, p) -> {
                if (part.equals("ram")) p.translate(0, (hit * 3.4F - 1.2F) / 16, 0);
                else if (part.equals("fist")) p.translate(0, hit * 0.7F / 16, 0);
            });
        } else if (shown.look.wire() > 0) {
            float spin = shown.cut(right);
            BodyMesh.get("body/wire_arm").draw(pose, out, light, overlay, "body/wire_arm_" + shown.look.wire(), (part, p) -> { if (part.equals("reel")) p.rotateDegrees(Axis.XP, BladeMoves.cutting(spin) ? spin * 80 : 0); });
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

    /** On the right forearm, pointing along it. The left arm only has a clip with spare rockets. */
    private static void launcher(PoseStack pose, SubmitNodeCollector out, int light, int overlay, boolean right) {
        if (!right) {
            Boxes.get("cyberpsycho").draw(pose, out, "reel_l", "cyberpsycho_0", 5, 2, 0, light, overlay);
            return;
        }
        pose.pushPose();
        pose.translate(-1 / 16F, 6 / 16F, -2.6F / 16);
        pose.rotateDegrees(Axis.XP, 90);
        Boxes.get("cyberpsycho").draw(pose, out, "cannon", "cyberpsycho_0", 5.5F, 9.5F, 0, light, overlay);
        pose.popPose();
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
