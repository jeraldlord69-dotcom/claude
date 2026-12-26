package com.chromeneon.client.weapon;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.Pen;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.weapon.Gun;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Short lights on weapons: the flash at a muzzle, the glint and sparks on a blade, and the ribbon of light behind a cut. */
public final class Flash {
    static final float LIFE = 1.7F; // of a muzzle flash, in ticks

    private Flash() {}

    static boolean lit(float age) { return age < 1.2F && !ClientConfig.calm() && ClientConfig.EFFECTS.get() != Effects.MINIMAL; }

    private static float random(int seed, int i) { return Mth.frac(Mth.sin(seed * 12.9898F + i * 78.233F) * 43758.547F); }

    /** The drawing position is at the muzzle, and the barrel points along negative z. */
    public static void muzzle(PoseStack pose, SubmitNodeCollector out, Gun gun, float size, float age, int seed) {
        if (age >= LIFE) return;
        boolean calm = ClientConfig.calm();
        float t = age / LIFE, fade = (1 - t * t) * (calm ? 0.45F : 1), grow = size * (0.8F + 0.45F * t) * (0.88F + 0.24F * random(seed, 3)) * (calm ? 0.6F : 1);
        int colour = Moves.of(gun).light(), alpha = (int) (fade * 255) << 24 | 0xFFFFFF;
        var picture = RenderTypes.entityTranslucentEmissive(ChromeNeon.id("textures/entity/flash_" + gun.id() + "_" + seed % 2 + ".png"));
        out.submitCustomGeometry(pose, picture, (p, buffer) -> { // a ragged burst across the muzzle, and two sheets of fire along the barrel
            float turn = random(seed, 9) * Mth.TWO_PI, c = Mth.cos(turn) * grow, s = Mth.sin(turn) * grow, far = -grow * 1.5F;
            sheet(p, buffer, alpha, new Vector3f(-c + s, -s - c, -0.03F), new Vector3f(c + s, s - c, -0.03F), new Vector3f(c - s, s + c, -0.03F), new Vector3f(-c - s, -s + c, -0.03F));
            for (int i = 0; i < 2; i++) {
                float a = turn + Mth.HALF_PI * i, x = Mth.cos(a) * grow * 0.42F, y = Mth.sin(a) * grow * 0.42F;
                sheet(p, buffer, alpha, new Vector3f(-x, -y, grow * 0.55F), new Vector3f(x, y, grow * 0.55F), new Vector3f(x, y, far), new Vector3f(-x, -y, far));
            }
        });
        if (ClientConfig.EFFECTS.get() == Effects.MINIMAL) return;
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> { // a wide soft glow, and a few sparks
            Pen pen = new Pen(p, buffer);
            for (int i = 0; i < 12; i++) {
                float a = Mth.TWO_PI * i / 12, b = Mth.TWO_PI * (i + 1) / 12, r = grow * 1.7F;
                pen.quad(0, 0, -0.02F, colour, fade * 0.42F, 0, 0, -0.02F, colour, fade * 0.42F, Mth.cos(b) * r, Mth.sin(b) * r, -0.02F, colour, 0, Mth.cos(a) * r, Mth.sin(a) * r, -0.02F, colour, 0);
            }
            for (int i = 0; i < (calm ? 0 : 6); i++) {
                float a = Mth.TWO_PI * random(seed, i + 60), near = grow * (0.3F + 0.9F * t), long_ = grow * (0.25F + 0.3F * random(seed, i + 70)), x = Mth.cos(a), y = Mth.sin(a), w = grow * 0.018F, z = -grow * (0.4F + t) * random(seed, i + 80);
                pen.quad(x * near - y * w, y * near + x * w, z, 0xFFFFFF, fade, x * near + y * w, y * near - x * w, z, 0xFFFFFF, fade, x * (near + long_), y * (near + long_), z * 1.4F, colour, 0, x * (near + long_), y * (near + long_), z * 1.4F, colour, 0);
            }
        });
    }

    private static void sheet(PoseStack.Pose p, VertexConsumer buffer, int colour, Vector3f... corners) {
        for (int turn = 0; turn < 2; turn++) for (int i = 0; i < 4; i++) { // drawn from both sides
            int n = turn == 0 ? i : 3 - i;
            Vector3f at = corners[n];
            buffer.addVertex(p, at.x, at.y, at.z).setColor(colour).setUv(n == 0 || n == 3 ? 0 : 1, n < 2 ? 1 : 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
        }
    }

    /** A four-pointed star of light, always facing you. */
    static void glint(PoseStack pose, SubmitNodeCollector out, Vector3f at, float size, float alpha, float turn) {
        if (alpha <= 0.02F || size <= 0) return;
        float shine = ClientConfig.calm() ? alpha * 0.4F : alpha;
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buffer) -> {
            Pen pen = new Pen(p, buffer);
            for (int i = 0; i < 4; i++) {
                float a = turn + Mth.HALF_PI * i, c = Mth.cos(a), s = Mth.sin(a), r = size * (i % 2 == 0 ? 1 : 0.55F), w = size * 0.07F;
                pen.quad(at.x - s * w, at.y + c * w, at.z, 0xFFFFFF, shine, at.x + s * w, at.y - c * w, at.z, 0xFFFFFF, shine, at.x + c * r, at.y + s * r, at.z, 0xD6ECFF, 0, at.x + c * r, at.y + s * r, at.z, 0xD6ECFF, 0);
            }
        });
    }

    /** Joins lines of points into a sheet of light: line 0 is where the blade is now, the last one where it was a moment ago. */
    public static void ribbon(SubmitNodeCollector out, Vector3f[][] lines, int colour, float strength, float[] shine) {
        out.submitCustomGeometry(new PoseStack(), RenderTypes.lightning(), (p, buffer) -> {
            Pen pen = new Pen(p, buffer);
            int steps = lines.length - 1;
            for (int i = 0; i < steps; i++) {
                float a = 1 - i / (float) steps, b = 1 - (i + 1) / (float) steps, fa = strength * a * a, fb = strength * b * b;
                for (int n = 0; n + 1 < shine.length; n++) {
                    Vector3f q = lines[i][n], r = lines[i + 1][n], s = lines[i + 1][n + 1], t = lines[i][n + 1];
                    pen.quad(q.x, q.y, q.z, colour, fa * shine[n], r.x, r.y, r.z, colour, fb * shine[n], s.x, s.y, s.z, colour, fb * shine[n + 1], t.x, t.y, t.z, colour, fa * shine[n + 1]);
                }
            }
        });
    }
}
