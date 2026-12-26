package com.chromeneon.client.body;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.mesh.Mesh;
import com.chromeneon.client.mesh.MeshModels;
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
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A model that is part of someone's body. It reads the same files as the item models, but is drawn on a player's
 * arm, leg or back, or held in their hands. Moving parts are turned in code, because they follow what the player does.
 */
public final class BodyMesh {
    /** Moves one part. The drawing position is already at the part's hinge. */
    public interface Mover { void move(String part, PoseStack pose); }

    private static final class Part {
        final String name;
        final Vector3f hinge, turn;
        final Mesh.Part shape;
        final List<Part> children = new ArrayList<>();

        Part(String name, Vector3f hinge, Vector3f turn, Mesh.Part shape) {
            this.name = name;
            this.hinge = hinge;
            this.turn = turn;
            this.shape = shape;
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
        Mesh mesh = Mesh.get(file);
        Map<String, Part> parts = new LinkedHashMap<>();
        for (var element : model.getAsJsonArray("bones")) {
            JsonObject bone = element.getAsJsonObject();
            Vector3f pivot = vector(bone.getAsJsonArray("pivot"));
            Part part = new Part(bone.get("name").getAsString(), new Vector3f(pivot.x, -pivot.y, pivot.z).div(16), bone.has("rotation") ? vector(bone.getAsJsonArray("rotation")).mul((float) Math.PI / 180) : null, mesh.part(bone.get("name").getAsString()));
            parts.put(part.name, part);
            if (bone.has("parent")) parts.get(bone.get("parent").getAsString()).children.add(part);
            else roots.add(part);
        }
    }

    private static Vector3f vector(JsonArray a) { return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()); }

    public void draw(PoseStack pose, SubmitNodeCollector out, int light, int overlay, String texture, Mover mover) {
        draw(pose, out, RenderTypes.entityCutout(MeshModels.picture(texture)), light, overlay, false, mover);
        draw(pose, out, RenderTypes.eyes(MeshModels.picture(texture + "_glowmask")), 0xF000F0, OverlayTexture.NO_OVERLAY, true, mover);
    }

    private void draw(PoseStack pose, SubmitNodeCollector out, RenderType type, int light, int overlay, boolean onlyGlow, Mover mover) {
        for (Part part : roots) draw(part, pose, out, type, light, overlay, onlyGlow, mover);
    }

    private static void draw(Part part, PoseStack pose, SubmitNodeCollector out, RenderType type, int light, int overlay, boolean onlyGlow, Mover mover) {
        pose.pushPose();
        pose.translate(part.hinge.x, part.hinge.y, part.hinge.z);
        if (part.turn != null) pose.rotate(new Quaternionf().rotationZYX(part.turn.z, part.turn.y, part.turn.x));
        mover.move(part.name, pose);
        pose.translate(-part.hinge.x, -part.hinge.y, -part.hinge.z);
        // Bodies in the game have y pointing down, and x to the other side
        if (part.shape != null) out.submitCustomGeometry(pose, type, (p, buffer) -> part.shape.draw(p, buffer, onlyGlow, -1, -1, p.pose().determinant() < 0, light, overlay, -1));
        for (Part child : part.children) draw(child, pose, out, type, light, overlay, onlyGlow, mover);
        pose.popPose();
    }
}
