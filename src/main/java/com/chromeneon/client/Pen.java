package com.chromeneon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Small helper for drawing glowing shapes. */
public record Pen(PoseStack.Pose pose, VertexConsumer buffer) {
    public static int mix(int from, int to, float t) {
        int r = (int) Mth.lerp(t, from >> 16 & 255, to >> 16 & 255), g = (int) Mth.lerp(t, from >> 8 & 255, to >> 8 & 255);
        return r << 16 | g << 8 | (int) Mth.lerp(t, from & 255, to & 255);
    }

    public void point(float x, float y, float z, int colour, float alpha) {
        buffer.addVertex(pose, x, y, z).setColor(colour >> 16 & 255, colour >> 8 & 255, colour & 255, (int) (Math.clamp(alpha, 0, 1) * 255));
    }

    public void quad(float ax, float ay, float az, int ac, float aa, float bx, float by, float bz, int bc, float ba,
              float cx, float cy, float cz, int cc, float ca, float dx, float dy, float dz, int dc, float da) {
        // The game skips shapes seen from behind, so each one is drawn facing both ways
        point(ax, ay, az, ac, aa); point(bx, by, bz, bc, ba); point(cx, cy, cz, cc, ca); point(dx, dy, dz, dc, da);
        point(dx, dy, dz, dc, da); point(cx, cy, cz, cc, ca); point(bx, by, bz, bc, ba); point(ax, ay, az, ac, aa);
    }

    public void flat(float x0, float z0, float x1, float z1, float y, int c, float a) {
        // Ground light is only ever seen from above, so one side is enough
        point(x0, y, z0, c, a); point(x0, y, z1, c, a); point(x1, y, z1, c, a); point(x1, y, z0, c, a);
    }

    /** Two crossed strips standing upright, fading from one end to the other. */
    public void upright(float x, float z, float y0, float y1, float w, int c, float a0, float a1) {
        quad(x - w, y0, z, c, a0, x + w, y0, z, c, a0, x + w, y1, z, c, a1, x - w, y1, z, c, a1);
        quad(x, y0, z - w, c, a0, x, y0, z + w, c, a0, x, y1, z + w, c, a1, x, y1, z - w, c, a1);
    }

    /** A straight or slanted line on a flat board that faces the camera. */
    public void board(Vector3f mid, Vector3f right, Vector3f up, float ax, float ay, float bx, float by, float t, int c, float a) {
        float dx = bx - ax, dy = by - ay, len = Mth.sqrt(dx * dx + dy * dy);
        if (len == 0) return;
        dx *= t / len; dy *= t / len;
        spot(mid, right, up, ax - dx + dy, ay - dy - dx, c, a); spot(mid, right, up, bx + dx + dy, by + dy - dx, c, a);
        spot(mid, right, up, bx + dx - dy, by + dy + dx, c, a); spot(mid, right, up, ax - dx - dy, ay - dy + dx, c, a);
    }

    public void spot(Vector3f mid, Vector3f right, Vector3f up, float x, float y, int c, float a) {
        point(mid.x + right.x * x + up.x * y, mid.y + right.y * x + up.y * y, mid.z + right.z * x + up.z * y, c, a);
    }

    public void box(float x0, float y0, float z0, float x1, float y1, float z1, int c, float a) {
        flat(x0, z0, x1, z1, y0, c, a);
        flat(x0, z0, x1, z1, y1, c, a);
        quad(x0, y0, z0, c, a, x1, y0, z0, c, a, x1, y1, z0, c, a, x0, y1, z0, c, a);
        quad(x0, y0, z1, c, a, x1, y0, z1, c, a, x1, y1, z1, c, a, x0, y1, z1, c, a);
        quad(x0, y0, z0, c, a, x0, y0, z1, c, a, x0, y1, z1, c, a, x0, y1, z0, c, a);
        quad(x1, y0, z0, c, a, x1, y0, z1, c, a, x1, y1, z1, c, a, x1, y1, z0, c, a);
    }
}
