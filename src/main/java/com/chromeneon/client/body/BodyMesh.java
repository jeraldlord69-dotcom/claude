package com.chromeneon.client.body;

import com.chromeneon.ChromeNeon;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A model that is part of someone's body. It reads the same files as the item models, but is drawn on a player's
 * arm, leg or back, or held in their hands. Moving parts are turned in code, because they follow what the player does.
 */
public final class BodyMesh {
    /** Moves one part. The drawing position is already at the part's hinge. */
    public interface Mover { void move(String part, PoseStack pose); }

    private record Quad(float[] at, float[] uv, Vector3f normal) {}

    private static final class Part {
        final String name;
        final Vector3f hinge, turn;
        final List<Quad> quads = new ArrayList<>();
        final List<Part> children = new ArrayList<>();

        Part(String name, Vector3f hinge, Vector3f turn) {
            this.name = name;
            this.hinge = hinge;
            this.turn = turn;
        }
    }

    private static final Map<String, BodyMesh> LOADED = new HashMap<>();
    private final List<Part> roots = new ArrayList<>();

    public static BodyMesh get(String file) { return LOADED.computeIfAbsent(file, BodyMesh::new); }

    private BodyMesh(String file) {
        JsonObject model;
        try (var in = Minecraft.getInstance().getResourceManager().openAsReader(ChromeNeon.id("geckolib/models/" + file + ".geo.json"))) {
            model = JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        } catch (Exception e) {
            ChromeNeon.LOGGER.error("Could not read the body model {}", file, e);
            return;
        }
        float size = model.getAsJsonObject("description").get("texture_width").getAsFloat();
        Map<String, Part> parts = new LinkedHashMap<>();
        for (var element : model.getAsJsonArray("bones")) {
            JsonObject bone = element.getAsJsonObject();
            Vector3f pivot = vector(bone.getAsJsonArray("pivot"));
            Part part = new Part(bone.get("name").getAsString(), new Vector3f(pivot.x, -pivot.y, pivot.z).div(16), bone.has("rotation") ? vector(bone.getAsJsonArray("rotation")).mul((float) Math.PI / 180) : null);
            for (var cube : bone.getAsJsonArray("cubes")) read(cube.getAsJsonObject(), size, part.quads);
            parts.put(part.name, part);
            if (bone.has("parent")) parts.get(bone.get("parent").getAsString()).children.add(part);
            else roots.add(part);
        }
    }

    private static Vector3f vector(JsonArray a) { return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()); }

    /** The files count x from the other side and y upwards; bodies in the game have y pointing down. */
    private static void read(JsonObject cube, float size, List<Quad> quads) {
        Vector3f o = vector(cube.getAsJsonArray("origin")), s = vector(cube.getAsJsonArray("size"));
        float x0 = -(o.x + s.x), x1 = -o.x, y0 = o.y, y1 = o.y + s.y, z0 = o.z, z1 = o.z + s.z;
        Matrix4f turn = new Matrix4f();
        if (cube.has("rotation")) {
            Vector3f p = vector(cube.getAsJsonArray("pivot")), r = vector(cube.getAsJsonArray("rotation")).mul((float) Math.PI / 180);
            turn.translate(-p.x, p.y, p.z).rotateZ(r.z).rotateY(-r.y).rotateX(-r.x).translate(p.x, -p.y, -p.z);
        }
        turn = new Matrix4f().scale(-1 / 16F, -1 / 16F, 1 / 16F).mul(turn);
        for (var entry : cube.getAsJsonObject("uv").entrySet()) {
            float[][] c = switch (entry.getKey()) { // top left, top right and bottom left corner of each side
                case "north" -> new float[][] {{x1, y1, z0}, {x0, y1, z0}, {x1, y0, z0}};
                case "south" -> new float[][] {{x0, y1, z1}, {x1, y1, z1}, {x0, y0, z1}};
                case "west" -> new float[][] {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z0}};
                case "east" -> new float[][] {{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z1}};
                case "up" -> new float[][] {{x1, y1, z1}, {x0, y1, z1}, {x1, y1, z0}};
                default -> new float[][] {{x1, y0, z0}, {x0, y0, z0}, {x1, y0, z1}};
            };
            Vector3f a = turn.transformPosition(new Vector3f(c[0])), b = turn.transformPosition(new Vector3f(c[1])), d = turn.transformPosition(new Vector3f(c[2]));
            Vector3f e = new Vector3f(b).add(d).sub(a), normal = new Vector3f(d).sub(a).cross(new Vector3f(b).sub(a)).normalize();
            JsonObject face = entry.getValue().getAsJsonObject();
            JsonArray at = face.getAsJsonArray("uv"), wide = face.getAsJsonArray("uv_size");
            float u0 = at.get(0).getAsFloat() / size, v0 = at.get(1).getAsFloat() / size, u1 = u0 + wide.get(0).getAsFloat() / size, v1 = v0 + wide.get(1).getAsFloat() / size;
            quads.add(new Quad(new float[] {a.x, a.y, a.z, d.x, d.y, d.z, e.x, e.y, e.z, b.x, b.y, b.z}, new float[] {u0, v0, u0, v1, u1, v1, u1, v0}, normal));
        }
    }

    public void draw(PoseStack pose, SubmitNodeCollector out, int light, int overlay, String texture, Mover mover) {
        draw(pose, out, RenderTypes.entityCutout(ChromeNeon.id("textures/" + texture + ".png")), light, overlay, mover);
        draw(pose, out, RenderTypes.eyes(ChromeNeon.id("textures/" + texture + "_glowmask.png")), 0xF000F0, OverlayTexture.NO_OVERLAY, mover);
    }

    private void draw(PoseStack pose, SubmitNodeCollector out, RenderType type, int light, int overlay, Mover mover) {
        for (Part part : roots) draw(part, pose, out, type, light, overlay, mover);
    }

    private static void draw(Part part, PoseStack pose, SubmitNodeCollector out, RenderType type, int light, int overlay, Mover mover) {
        pose.pushPose();
        pose.translate(part.hinge.x, part.hinge.y, part.hinge.z);
        if (part.turn != null) pose.rotate(new Quaternionf().rotationZYX(part.turn.z, part.turn.y, part.turn.x));
        mover.move(part.name, pose);
        pose.translate(-part.hinge.x, -part.hinge.y, -part.hinge.z);
        if (!part.quads.isEmpty()) out.submitCustomGeometry(pose, type, (p, buffer) -> {
            boolean mirrored = p.pose().determinant() < 0; // on the left arm and leg the corners have to go round the other way
            for (Quad q : part.quads) for (int n = 0; n < 4; n++) {
                int i = mirrored ? 3 - n : n;
                buffer.addVertex(p, q.at[i * 3], q.at[i * 3 + 1], q.at[i * 3 + 2]).setColor(-1).setUv(q.uv[i * 2], q.uv[i * 2 + 1]).setOverlay(overlay).setLight(light).setNormal(p, q.normal.x, q.normal.y, q.normal.z);
            }
        });
        for (Part child : part.children) draw(child, pose, out, type, light, overlay, mover);
        pose.popPose();
    }
}
