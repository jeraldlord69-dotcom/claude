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
        /** Which way each face looks (three numbers), and how far its surface is from the middle. */
        final float[] faces;
        final int all, glowing;
        private Part middle, light; // the same part with fewer faces, for when it is smaller on the screen

        Part(float[] corners, int all, int glowing) {
            this.corners = corners;
            this.all = all;
            this.glowing = glowing;
            faces = new float[all * 4];
            for (int q = 0; q < all; q++) {
                int a = q * 4 * SIZE, b = a + SIZE, c = b + SIZE, d = c + SIZE;
                // Across the two diagonals, so it works for faces with only three corners too
                float x1 = corners[c] - corners[a], y1 = corners[c + 1] - corners[a + 1], z1 = corners[c + 2] - corners[a + 2], x2 = corners[d] - corners[b], y2 = corners[d + 1] - corners[b + 1], z2 = corners[d + 2] - corners[b + 2];
                float x = y1 * z2 - z1 * y2, y = z1 * x2 - x1 * z2, z = x1 * y2 - y1 * x2, long_ = (float) Math.sqrt(x * x + y * y + z * z);
                float same = x * (corners[a + 3] + corners[c + 3]) + y * (corners[a + 4] + corners[c + 4]) + z * (corners[a + 5] + corners[c + 5]);
                if (long_ < 1e-9F) continue; // stays zero, which counts as visible
                if (same < 0) long_ = -long_;
                faces[q * 4] = x / long_;
                faces[q * 4 + 1] = y / long_;
                faces[q * 4 + 2] = z / long_;
                faces[q * 4 + 3] = (x * corners[a] + y * corners[a + 1] + z * corners[a + 2]) / long_;
            }
        }

        /**
         * sideX and sideY are 1 or -1: bodies in the game are drawn upside down and mirrored. mirrored makes the corners go round the other way,
         * because the game lights the front and the back of a face differently.
         * Faces that look away from you are left out, which is about half of them.
         */
        public void draw(PoseStack.Pose pose, VertexConsumer out, boolean onlyGlow, int sideX, int sideY, boolean mirrored, int brightness, int overlay, int colour) {
            Matrix4f m = pose.pose();
            float size = m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02(), far = m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32();
            boolean flat = size > 64; // icons are drawn at their size in pixels. In the world one block is about one, and the camera is at zero
            Part part = flat ? size < 90 * 90 && light != null ? light : this : far > FAR * FAR * Math.min(size, 1.2F) && light != null ? light : far > NEAR * NEAR * Math.min(size, 1.2F) && middle != null ? middle : this;
            part.write(m, pose.normal(), out, onlyGlow, sideX, sideY, mirrored, brightness, overlay, colour, flat);
        }

        private void write(Matrix4f m, Matrix3f d, VertexConsumer out, boolean onlyGlow, int sideX, int sideY, boolean mirrored, int brightness, int overlay, int colour, boolean flat) {
            float a = m.m00() * sideX, b = m.m01() * sideX, c = m.m02() * sideX, e = m.m10() * sideY, f = m.m11() * sideY, g = m.m12() * sideY, h = m.m20(), i = m.m21(), j = m.m22(), x0 = m.m30(), y0 = m.m31(), z0 = m.m32();
            float na = d.m00() * sideX, nb = d.m01() * sideX, nc = d.m02() * sideX, ne = d.m10() * sideY, nf = d.m11() * sideY, ng = d.m12() * sideY, nh = d.m20(), ni = d.m21(), nj = d.m22();
            // Where the camera is, seen from the model
            float eyeX = 0, eyeY = 0, eyeZ = 0, whole = a * (f * j - g * i) - e * (b * j - c * i) + h * (b * g - c * f);
            boolean all = flat || Math.abs(whole) < 1e-12F;
            if (!all) {
                float x = -x0 / whole, y = -y0 / whole, z = -z0 / whole;
                eyeX = (f * j - i * g) * x + (h * g - e * j) * y + (e * i - h * f) * z;
                eyeY = (i * c - b * j) * x + (a * j - h * c) * y + (h * b - a * i) * z;
                eyeZ = (b * g - f * c) * x + (e * c - a * g) * y + (a * f - e * b) * z;
            }
            int count = onlyGlow ? glowing : this.all;
            for (int q = 0; q < count; q++) {
                int face = q * 4;
                if (!all && faces[face] * eyeX + faces[face + 1] * eyeY + faces[face + 2] * eyeZ < faces[face + 3] - 0.002F) continue;
                for (int k = 0; k < 4; k++) {
                    int at = (q * 4 + (mirrored ? 3 - k : k)) * SIZE;
                    float x = corners[at], y = corners[at + 1], z = corners[at + 2], nx = corners[at + 3], ny = corners[at + 4], nz = corners[at + 5];
                    out.addVertex(x * a + y * e + z * h + x0, x * b + y * f + z * i + y0, x * c + y * g + z * j + z0, colour, corners[at + 6], corners[at + 7], overlay, brightness,
                            nx * na + ny * ne + nz * nh, nx * nb + ny * nf + nz * ni, nx * nc + ny * ng + nz * nj);
                }
            }
        }
    }

    /** From how many blocks away the lighter versions are used. */
    private static final float NEAR = 4, FAR = 11;
    private static final Map<String, Mesh> LOADED = new HashMap<>();
    private final Map<String, Part> parts = new HashMap<>();

    /** file is like "item/pistol". */
    public static synchronized Mesh get(String file) {
        return LOADED.computeIfAbsent(file, f -> {
            Mesh mesh = new Mesh(f), far = new Mesh(f + "_far"), middle = there(f + "_mid") ? new Mesh(f + "_mid") : null;
            mesh.parts.forEach((bone, part) -> {
                part.light = far.parts.get(bone);
                part.middle = middle == null ? null : middle.parts.get(bone);
            });
            return mesh;
        });
    }
    private static boolean there(String file) { return Minecraft.getInstance().getResourceManager().getResource(ChromeNeon.id("mesh/" + file + ".mesh")).isPresent(); }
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
