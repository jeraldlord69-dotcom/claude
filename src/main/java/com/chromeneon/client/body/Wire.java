package com.chromeneon.client.body;

import com.chromeneon.client.Pen;
import com.chromeneon.client.weapon.Flash;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.cyberware.Tier;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The Monowire: a thread of light that shoots out of the wrist, cracks around in front of its owner and slides back in. */
final class Wire {
    private static final int[] LIGHTS = {0xFFB27A, 0xA8DCFF, 0xFFEC8A, 0x7CFFEE, 0xE08CFF};
    private static final int POINTS = 41;

    private Wire() {}

    /** Draws it at this moment of a throw. In both views x is to the owner's right, y is up and forwards is negative z; hand is where it leaves the wrist. */
    static void draw(PoseStack pose, SubmitNodeCollector out, Looks.Shown shown, boolean right, Vector3f hand, boolean own) {
        float age = shown.cut(right);
        if (!shown.whip || !BladeMoves.cutting(age)) return;
        Tier tier = Tier.values()[shown.look.wire() - 1];
        Matrix4f frame = new Matrix4f(pose.last().pose());
        if (!own) frame.scale(-1, -1, 1); // bodies are drawn upside down, your own arms are not
        int way = (shown.kind == BladeMoves.DOWN ? 1 : -1) * (right ? 1 : -1), colour = LIGHTS[tier.ordinal()];
        float reach = 2.6F + Stats.wireReach(tier);
        Effects detail = ClientConfig.EFFECTS.get();
        Vector3f[] line = line(frame, hand, age, way, reach);
        float shine = Math.min(1, (BladeMoves.CUT - age) / 2) * (ClientConfig.calm() ? 0.6F : 1);
        out.submitCustomGeometry(new PoseStack(), RenderTypes.lightning(), (p, buffer) -> {
            Pen pen = new Pen(p, buffer);
            int core = Pen.mix(colour, 0xFFFFFF, 0.8F);
            Vector3f[] side = new Vector3f[line.length];
            for (int i = 0; i < line.length; i++) { // across the wire, as seen from the camera
                side[i] = new Vector3f(line[Math.min(i + 1, line.length - 1)]).sub(line[Math.max(i - 1, 0)]).cross(line[i]);
                if (side[i].lengthSquared() < 1.0E-9F) return;
                side[i].normalize(Math.min(0.022F, line[i].length() * 0.012F));
            }
            for (int i = 0; i + 1 < line.length; i++) {
                Vector3f a = line[i], b = line[i + 1], p1 = side[i], p2 = side[i + 1];
                float s = i / (float) line.length, strong = shine * (0.6F + 0.4F * s);
                strip(pen, a, p1, b, p2, -4.5F, -0.6F, colour, 0, colour, strong * 0.6F);
                strip(pen, a, p1, b, p2, -0.6F, 0.6F, core, strong, core, strong);
                strip(pen, a, p1, b, p2, 0.6F, 4.5F, colour, strong * 0.6F, colour, 0);
            }
        });
        float force = BladeMoves.force(age);
        if (force < 0.03F || detail == Effects.MINIMAL) return;
        int steps = detail == Effects.FULL ? 10 : 5, coarse = POINTS;
        Vector3f[][] sheet = new Vector3f[steps + 1][coarse];
        float[] light = new float[coarse];
        for (int n = 0; n < coarse; n++) light[n] = (float) Math.pow(n / (coarse - 1F), 2.2);
        for (int i = 0; i <= steps; i++) {
            Vector3f[] then = line(frame, hand, Math.max(0, age - 1.5F * i / steps), way, reach);
            for (int n = 0; n < coarse; n++) sheet[i][n] = new Vector3f(then[n * (POINTS - 1) / (coarse - 1)]).mul(1.03F); // a little behind the wire, so it never cuts into it
        }
        Flash.ribbon(out, sheet, colour, force * (ClientConfig.calm() ? 0.10F : 0.24F), light);
    }

    /** One long piece of the wire between two distances from its middle. The pieces share their edges, so it looks like one smooth thread. */
    private static void strip(Pen pen, Vector3f a, Vector3f sideA, Vector3f b, Vector3f sideB, float from, float to, int c1, float a1, int c2, float a2) {
        pen.quad(a.x + sideA.x * from, a.y + sideA.y * from, a.z + sideA.z * from, c1, a1, a.x + sideA.x * to, a.y + sideA.y * to, a.z + sideA.z * to, c2, a2,
                b.x + sideB.x * to, b.y + sideB.y * to, b.z + sideB.z * to, c2, a2, b.x + sideB.x * from, b.y + sideB.y * from, b.z + sideB.z * from, c1, a1);
    }

    /** Where the wire hangs in the air. Its end is always a little later than its start, which makes it crack like a whip. */
    private static Vector3f[] line(Matrix4f frame, Vector3f hand, float age, int way, float reach) {
        Vector3f[] line = new Vector3f[POINTS];
        float length = reach * BladeMoves.smooth(age / 1.8F) * (1 - BladeMoves.smooth((age - 4.6F) / 3.8F));
        for (int i = 0; i < POINTS; i++) {
            float s = i / (POINTS - 1F), t = Math.clamp((age - 0.5F - s * 1.5F) / 3.4F, 0, 1);
            t = 1 - (1 - t) * (1 - t);
            float angle = way * Mth.lerp(t, 112, -104) * Mth.DEG_TO_RAD, r = s * length, wave = Mth.sin(s * 9 - age * 2.1F) * 0.16F * s * (1 - 0.7F * t);
            float x = Mth.sin(angle) * r, z = -Mth.cos(angle) * r;
            line[i] = frame.transformPosition(new Vector3f(hand.x * (1 - s) + x - Mth.cos(angle) * wave, hand.y * (1 - s) - 0.12F * s + 0.20F * x * way * s + wave * 0.8F, hand.z * (1 - s) - 0.25F * s + z - Mth.sin(angle) * wave));
        }
        return line;
    }
}
