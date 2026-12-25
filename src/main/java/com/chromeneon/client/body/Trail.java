package com.chromeneon.client.body;

import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A thin sheet of light that a blade leaves behind while it cuts. */
final class Trail {
    /** Puts the drawing position at the shoulder of an arm, as it was at this moment of the cut. */
    interface Then { void place(PoseStack pose, float age); }

    /** Almost white, with a breath of the tier's colour. */
    private static final int[] LIGHTS = {0xFFEBDD, 0xE8F4FF, 0xFFF9DC, 0xDFFFFB, 0xF7E3FF};
    /** Three places along the blade, from the middle of the tip to its point, on the model of the right arm. */
    private static final Vector3f[] ALONG = {spot(-1, 7.3F), spot(-5.6F, 6.3F), spot(-9.6F, 5.3F)};
    private static final float[] SHINE = {0, 0.45F, 1};
    private static final float LENGTH = 2.1F; // in ticks

    private Trail() {}

    private static Vector3f spot(float y, float z) { return new Vector3f(-(11.93F - 8) / 16, -(y - 20) / 16, (z - 8) / 16); }

    /** The two joints a blade bends at. */
    private static final Vector3f HINGE = spot(12.9F, 8), FOLD = spot(5.6F, 8);

    private static void bend(PoseStack pose, Vector3f joint, float degrees) {
        pose.translate(joint.x, joint.y, joint.z);
        pose.rotateDegrees(Axis.XP, degrees);
        pose.translate(-joint.x, -joint.y, -joint.z);
    }

    static void draw(PoseStack pose, SubmitNodeCollector out, Looks.Shown shown, boolean right, Then then) {
        Effects detail = ClientConfig.EFFECTS.get();
        float age = shown.cut(right), force = BladeMoves.force(age);
        if (force <= 0.02F || detail == Effects.MINIMAL) return;
        int steps = detail == Effects.FULL ? 14 : 8, colour = LIGHTS[shown.look.mantis() - 1];
        float strength = force * (ClientConfig.calm() ? 0.16F : 0.34F);
        Vector3f[][] lines = new Vector3f[steps + 1][];
        for (int i = 0; i <= steps; i++) {
            pose.pushPose();
            then.place(pose, Math.max(0, age - LENGTH * i / steps));
            if (!right) pose.scale(-1, 1, 1);
            float flex = BladeMoves.flex(shown.kind, Math.max(0, age - LENGTH * i / steps));
            bend(pose, HINGE, flex * 0.35F);
            bend(pose, FOLD, flex);
            Matrix4f at = pose.last().pose();
            lines[i] = new Vector3f[ALONG.length];
            for (int n = 0; n < ALONG.length; n++) lines[i][n] = at.transformPosition(ALONG[n], new Vector3f());
            pose.popPose();
        }
        out.submitCustomGeometry(new PoseStack(), RenderTypes.lightning(), (p, buffer) -> {
            for (int i = 0; i < steps; i++) {
                float a = 1 - i / (float) steps, b = 1 - (i + 1) / (float) steps;
                for (int n = 0; n + 1 < ALONG.length; n++) {
                    // Drawn from both sides, because the game skips shapes seen from behind
                    for (int turn = 0; turn < 2; turn++) for (int c = 0; c < 4; c++) {
                        int corner = turn == 0 ? c : 3 - c, line = corner == 1 || corner == 2 ? 1 : 0, far = corner >= 2 ? 1 : 0;
                        float fade = line == 0 ? a : b;
                        point(buffer, p, lines[i + line][n + far], colour, strength * fade * fade * SHINE[n + far]);
                    }
                }
            }
        });
    }

    private static void point(VertexConsumer buffer, PoseStack.Pose pose, Vector3f at, int colour, float alpha) {
        buffer.addVertex(pose, at.x, at.y, at.z).setColor(colour >> 16 & 255, colour >> 8 & 255, colour & 255, (int) (Math.clamp(alpha, 0, 1) * 255));
    }
}
