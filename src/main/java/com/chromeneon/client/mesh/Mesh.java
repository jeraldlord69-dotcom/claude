package com.chromeneon.client.mesh;

import com.chromeneon.ChromeNeon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** A shape made in Blender: smooth surfaces instead of boxes, split into the parts that can move. Written by tools/blender/paint.py. */
public final class Mesh {
    /** One moving part. Faces that glow come first, so the glow can be drawn without going through the rest. */
    public static final class Part {
        static final int SIZE = 8; // numbers for each corner: place, direction, and spot on the texture
        final float[] corners;
        final int all, glowing;
        private Part light; // the same part with far fewer faces, for when it is small on the screen

        Part(float[] corners, int all, int glowing) {
            this.corners = corners;
            this.all = all;
            this.glowing = glowing;
        }

        /**
         * sideX and sideY are 1 or -1: bodies in the game are drawn upside down and mirrored. mirrored makes the corners go round the other way,
         * because the game lights the front and the back of a face differently. */
        public void draw(PoseStack.Pose pose, VertexConsumer out, boolean onlyGlow, int sideX, int sideY, boolean mirrored, int brightness, int overlay, int colour) {
            Matrix4f m = pose.pose();
            if (light != null && small(m)) { light.draw(pose, out, onlyGlow, sideX, sideY, mirrored, brightness, overlay, colour); return; }
            Matrix3f d = pose.normal();
            float a = m.m00() * sideX, b = m.m01() * sideX, c = m.m02() * sideX, e = m.m10() * sideY, f = m.m11() * sideY, g = m.m12() * sideY, h = m.m20(), i = m.m21(), j = m.m22(), x0 = m.m30(), y0 = m.m31(), z0 = m.m32();
            float na = d.m00() * sideX, nb = d.m01() * sideX, nc = d.m02() * sideX, ne = d.m10() * sideY, nf = d.m11() * sideY, ng = d.m12() * sideY, nh = d.m20(), ni = d.m21(), nj = d.m22();
            int count = onlyGlow ? glowing : all;
            for (int q = 0; q < count; q++) for (int k = 0; k < 4; k++) {
                int at = (q * 4 + (mirrored ? 3 - k : k)) * SIZE;
                float x = corners[at], y = corners[at + 1], z = corners[at + 2], nx = corners[at + 3], ny = corners[at + 4], nz = corners[at + 5];
                out.addVertex(x * a + y * e + z * h + x0, x * b + y * f + z * i + y0, x * c + y * g + z * j + z0, colour, corners[at + 6], corners[at + 7], overlay, brightness,
                        nx * na + ny * ne + nz * nh, nx * nb + ny * nf + nz * ni, nx * nc + ny * ng + nz * nj);
            }
        }

        /** Icons are drawn at their size in pixels. In the world one block is about one, and the camera is at zero. */
        private static boolean small(Matrix4f m) {
            float size = m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02();
            if (size > 64) return size < 90 * 90;
            return m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32() > 13 * 13 * size;
        }
    }

    private static final Map<String, Mesh> LOADED = new HashMap<>();
    private final Map<String, Part> parts = new HashMap<>();

    /** file is like "item/pistol". */
    public static synchronized Mesh get(String file) {
        return LOADED.computeIfAbsent(file, f -> {
            Mesh mesh = new Mesh(f), far = new Mesh(f + "_far");
            mesh.parts.forEach((bone, part) -> part.light = far.parts.get(bone));
            return mesh;
        });
    }
    public static synchronized void forget() { LOADED.clear(); }

    public Part part(String bone) { return parts.get(bone); }

    private Mesh(String file) {
        try (var in = new DataInputStream(new BufferedInputStream(Minecraft.getInstance().getResourceManager().getResourceOrThrow(ChromeNeon.id("mesh/" + file + ".mesh")).open(), 1 << 16))) {
            int bones = in.readInt();
            for (int b = 0; b < bones; b++) {
                byte[] name = new byte[in.readUnsignedShort()];
                in.readFully(name);
                int all = in.readInt(), glowing = in.readInt(), corners = all * 4;
                float[] data = new float[corners * Part.SIZE];
                for (int n = 0; n < corners; n++) for (int k = 0; k < 3; k++) data[n * Part.SIZE + k] = in.readFloat() / 16;
                for (int n = 0; n < corners; n++) for (int k = 0; k < 3; k++) data[n * Part.SIZE + 3 + k] = in.readByte() / 127F;
                for (int n = 0; n < corners; n++) for (int k = 0; k < 2; k++) data[n * Part.SIZE + 6 + k] = in.readUnsignedShort() / 65535F;
                if (all > 0) parts.put(new String(name, java.nio.charset.StandardCharsets.UTF_8), new Part(data, all, glowing));
            }
        } catch (Exception e) {
            ChromeNeon.LOGGER.error("Could not read the model {}", file, e);
        }
    }
}
