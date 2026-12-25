package com.chromeneon.client.screen;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.BodySystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Matrix3x2f;
import org.joml.Vector3f;

/**
 * Draws the player as a turning x-ray: their own skin, with bones and wires glowing through it.
 * Seen from far away, every side of a box is a slanted rectangle, so each one is drawn as a slanted piece of the skin.
 * Sizes are in skin pixels: a player is 32 tall. X goes right, Y goes down, Z comes towards you.
 */
final class BodyView {
    private static final Identifier XRAY = ChromeNeon.id("textures/gui/xray.png"), XRAY_SLIM = ChromeNeon.id("textures/gui/xray_slim.png"),
            RING = ChromeNeon.id("textures/gui/cyberware_ring.png");
    /** Light on each side of a box: warm from the front, cold violet from the sides. */
    private static final int FRONT = 0xFFE2D8, SIDE = 0x7C68D8, TOP = 0xFFFFFF;
    private static final float LOOK_DOWN = 0.16F;

    /** One box of the player: where it is, the joint it swings from, and where it sits on the skin. */
    private record Part(PlayerModelPart outer, float x, float y, float z, int w, int h, int d, float jointX, float jointY, float swing, int u, int v, int outerU, int outerV) {}

    /** Middle of the screen area, size, and how far the body is turned, in radians. */
    float centreX, centreY, scale, turn;
    private float breath;
    private boolean slim;

    void breathe(float seconds) {
        breath = (float) Math.sin(seconds * 1.7F) * 0.03F;
    }

    private List<Part> parts() {
        int arm = slim ? 3 : 4;
        float out = 0.72F + breath;
        return List.of(
                new Part(PlayerModelPart.HAT, -4, 0, -4, 8, 8, 8, 0, 8, 0, 0, 0, 32, 0),
                new Part(PlayerModelPart.JACKET, -4, 8, -2, 8, 12, 4, 0, 8, 0, 16, 16, 16, 32),
                new Part(PlayerModelPart.RIGHT_SLEEVE, -4 - arm, 8, -2, arm, 12, 4, -5, 10, out, 40, 16, 40, 32),
                new Part(PlayerModelPart.LEFT_SLEEVE, 4, 8, -2, arm, 12, 4, 5, 10, -out, 32, 48, 48, 48),
                new Part(PlayerModelPart.RIGHT_PANTS_LEG, -4, 20, -2, 4, 12, 4, -2, 20, 0.09F, 0, 16, 0, 32),
                new Part(PlayerModelPart.LEFT_PANTS_LEG, 0, 20, -2, 4, 12, 4, 2, 20, -0.09F, 16, 48, 0, 48));
    }

    /** Turns a direction the way the whole body is turned. */
    private Vector3f turned(float x, float y, float z) {
        float sin = (float) Math.sin(turn), cos = (float) Math.cos(turn), tiltSin = (float) Math.sin(LOOK_DOWN), tiltCos = (float) Math.cos(LOOK_DOWN);
        float sideways = x * cos + z * sin, depth = z * cos - x * sin;
        return new Vector3f(sideways, y * tiltCos + depth * tiltSin, depth * tiltCos - y * tiltSin);
    }

    private Vector3f onScreen(float x, float y, float z) {
        Vector3f p = turned(x, y - 16, z).mul(scale);
        return p.add(centreX, centreY, 0);
    }

    private static Vector3f swung(Part part, float x, float y, float z) {
        float sin = (float) Math.sin(part.swing), cos = (float) Math.cos(part.swing), dx = x - part.jointX, dy = y - part.jointY;
        return new Vector3f(part.jointX + dx * cos - dy * sin, part.jointY + dx * sin + dy * cos, z);
    }

    /** Where on the screen this system's cable plugs in. Z tells whether that is on the near or the far side. */
    Vector3f socket(BodySystem system) {
        List<Part> parts = parts();
        Part right = parts.get(2), left = parts.get(3), rightLeg = parts.get(4), leftLeg = parts.get(5);
        Vector3f p = switch (system) {
            case CORTEX -> new Vector3f(-3, 1, 1);
            case EYES -> new Vector3f(-2, 4.5F, 4);
            case HEART -> new Vector3f(1.5F, 12, 2);
            case IMMUNE -> new Vector3f(-2.5F, 15, 2);
            case NERVES -> new Vector3f(-1, 17.5F, -2);
            case SKIN -> swung(rightLeg, -4, 25, 1);
            case OPERATING_SYSTEM -> new Vector3f(1, 7, -4);
            case SKELETON -> new Vector3f(3.4F, 14, 2);
            case HANDS -> swung(left, 6, 19, 2);
            case ARMS -> swung(left, 6, 13, 2);
            case LEGS -> swung(leftLeg, 3, 26, 2);
        };
        return onScreen(p.x, p.y, p.z);
    }

    /** Whether this part of the body belongs to the system the player is pointing at. */
    private static boolean lit(BodySystem system, PlayerModelPart part) {
        if (system == null) return true;
        return switch (system) {
            case CORTEX, EYES -> part == PlayerModelPart.HAT;
            case HEART, IMMUNE -> part == PlayerModelPart.JACKET;
            case NERVES, OPERATING_SYSTEM -> part == PlayerModelPart.JACKET || part == PlayerModelPart.HAT;
            case SKIN, SKELETON -> true;
            case HANDS, ARMS -> part == PlayerModelPart.LEFT_SLEEVE || part == PlayerModelPart.RIGHT_SLEEVE;
            case LEGS -> part == PlayerModelPart.LEFT_PANTS_LEG || part == PlayerModelPart.RIGHT_PANTS_LEG;
        };
    }

    void draw(GuiGraphicsExtractor g, AbstractClientPlayer player, BodySystem focus, float glow) {
        slim = player.getSkin().model() == PlayerModelType.SLIM;
        Identifier skin = player.getSkin().body().texturePath();
        var order = new ArrayList<>(parts());
        order.sort(Comparator.comparingDouble(p -> {
            Vector3f middle = swung(p, p.x + p.w / 2F, p.y + p.h / 2F, p.z + p.d / 2F);
            return turned(middle.x, middle.y - 16, middle.z).z;
        }));
        for (Part part : order) {
            boolean lit = lit(focus, part.outer);
            box(g, skin, part, part.u, part.v, 0, lit ? 0xB4707E : 0x4C2C3C, 0.96F);
            box(g, slim ? XRAY_SLIM : XRAY, part, part.u, part.v, 0.02F, 0xFFFFFF, lit ? glow : glow * 0.28F);
            if (player.isModelPartShown(part.outer)) box(g, skin, part, part.outerU, part.outerV, part.outer == PlayerModelPart.HAT ? 0.5F : 0.25F, lit ? 0xBC7886 : 0x54304A, 0.6F);
        }
    }

    private void box(GuiGraphicsExtractor g, Identifier texture, Part p, int u, int v, float grow, int colour, float alpha) {
        float x0 = p.x - grow, y0 = p.y - grow, z0 = p.z - grow, x1 = p.x + p.w + grow, y1 = p.y + p.h + grow, z1 = p.z + p.d + grow;
        int w = p.w, h = p.h, d = p.d;
        side(g, texture, p, x0, y0, z1, x1, y0, z1, x0, y1, z1, u + d, v + d, w, h, colour, alpha, FRONT);          // front
        side(g, texture, p, x1, y0, z0, x0, y0, z0, x1, y1, z0, u + 2 * d + w, v + d, w, h, colour, alpha, FRONT); // back
        side(g, texture, p, x0, y0, z0, x0, y0, z1, x0, y1, z0, u, v + d, d, h, colour, alpha, SIDE);              // their right
        side(g, texture, p, x1, y0, z1, x1, y0, z0, x1, y1, z1, u + d + w, v + d, d, h, colour, alpha, SIDE);      // their left
        side(g, texture, p, x0, y0, z0, x1, y0, z0, x0, y0, z1, u + d, v, w, d, colour, alpha, TOP);               // top
        side(g, texture, p, x0, y1, z1, x1, y1, z1, x0, y1, z0, u + d + w, v, w, d, colour, alpha, SIDE);          // underneath
    }

    /** One side of a box, given its top left, top right and bottom left corners. Skipped when it faces away. */
    private void side(GuiGraphicsExtractor g, Identifier texture, Part part, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                      int u, int v, int w, int h, int colour, float alpha, int light) {
        Vector3f a = swung(part, ax, ay, az), b = swung(part, bx, by, bz), c = swung(part, cx, cy, cz);
        a = onScreen(a.x, a.y, a.z);
        b = onScreen(b.x, b.y, b.z).sub(a);
        c = onScreen(c.x, c.y, c.z).sub(a);
        if (b.x * c.y - b.y * c.x <= 0.01F) return;
        slanted(g, texture, a, b.div(w), c.div(h), u, v, w, h, 64, shade(colour, light, alpha));
    }

    private static void slanted(GuiGraphicsExtractor g, Identifier texture, Vector3f corner, Vector3f right, Vector3f down, int u, int v, int w, int h, int sheet, int colour) {
        g.pose().pushMatrix();
        g.pose().mul(new Matrix3x2f(right.x, right.y, down.x, down.y, corner.x, corner.y));
        g.blit(GuiPipeline.TEXTURED, texture, 0, 0, u, v, w, h, sheet, sheet, colour);
        g.pose().popMatrix();
    }

    private static int shade(int colour, int light, float alpha) {
        int r = (colour >> 16 & 255) * (light >> 16 & 255) / 255, gr = (colour >> 8 & 255) * (light >> 8 & 255) / 255, b = (colour & 255) * (light & 255) / 255;
        return (int) (255 * Math.clamp(alpha, 0, 1)) << 24 | r << 16 | gr << 8 | b;
    }

    /** The dial lying on the floor under the player's feet. */
    void floorRing(GuiGraphicsExtractor g, float size, float spin, int colour) {
        float cos = (float) Math.cos(spin) * size / 96, sin = (float) Math.sin(spin) * size / 96, y = 33 - 16;
        Vector3f right = turned(cos, 0, sin).mul(scale), down = turned(-sin, 0, cos).mul(scale), middle = turned(0, y, 0).mul(scale).add(centreX, centreY, 0);
        slanted(g, RING, new Vector3f(middle).sub(new Vector3f(right).add(down).mul(48)), right, down, 0, 0, 96, 96, 96, colour);
    }

    /** The big dial on the wall behind the player. */
    void wallRing(GuiGraphicsExtractor g, float size, float spin, int colour) {
        float cos = (float) Math.cos(spin) * size / 96, sin = (float) Math.sin(spin) * size / 96;
        Vector3f right = new Vector3f(cos, sin, 0), down = new Vector3f(-sin, cos, 0);
        slanted(g, RING, new Vector3f(centreX, centreY - scale * 3, 0).sub(new Vector3f(right).add(down).mul(48)), right, down, 0, 0, 96, 96, 96, colour);
    }
}
