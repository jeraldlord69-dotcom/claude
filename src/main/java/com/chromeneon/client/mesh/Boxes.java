package com.chromeneon.client.mesh;

import com.chromeneon.ChromeNeon;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;

/** Single parts of the blocky characters, to put on somebody else: a player who wears a Kiln Frame or a Projectile Launcher. Places are the same as on the character. */
public final class Boxes {
    private static final Map<String, Boxes> LOADED = new HashMap<>();
    private record Part(float x, float y, float z, List<ModelPart.Cube> cubes) {}
    private final Map<String, Part> parts = new HashMap<>();

    public static Boxes get(String kind) { return LOADED.computeIfAbsent(kind, Boxes::new); }

    /** The boxes of one part in the file, counted from its hinge. */
    public static List<ModelPart.Cube> read(JsonObject part) {
        List<ModelPart.Cube> cubes = new ArrayList<>();
        if (part.has("boxes")) for (JsonElement element : part.getAsJsonArray("boxes")) {
            var b = element.getAsJsonArray();
            float grow = b.get(8).getAsFloat();
            cubes.add(new ModelPart.Cube(b.get(6).getAsInt(), b.get(7).getAsInt(), b.get(0).getAsFloat(), b.get(1).getAsFloat(), b.get(2).getAsFloat(), b.get(3).getAsFloat(), b.get(4).getAsFloat(), b.get(5).getAsFloat(), grow, grow, grow, false, 128, 128, Set.of(Direction.values())));
        }
        return cubes;
    }

    private Boxes(String kind) {
        try (var in = Minecraft.getInstance().getResourceManager().openAsReader(ChromeNeon.id("mesh/mob/" + kind + ".json"))) {
            for (var element : JsonParser.parseReader(in).getAsJsonArray()) {
                var part = element.getAsJsonObject();
                var at = part.getAsJsonArray("pivot");
                parts.put(part.get("name").getAsString(), new Part(at.get(0).getAsFloat(), -at.get(1).getAsFloat(), at.get(2).getAsFloat(), read(part)));
            }
        } catch (Exception e) {
            ChromeNeon.LOGGER.error("Could not read the boxes of {}", kind, e);
        }
    }

    /** Draws one part. The drawing position has to be at this place on the character: its shoulder, for an arm. */
    public void draw(PoseStack pose, SubmitNodeCollector out, String name, String texture, float x, float y, float z, int light, int overlay) {
        Part part = parts.get(name);
        if (part == null) return;
        pose.pushPose();
        pose.translate((part.x - x) / 16, (part.y - y) / 16, (part.z - z) / 16);
        draw(pose, out, RenderTypes.entityCutout(ChromeNeon.id("textures/mob/" + texture + ".png")), part, light, overlay);
        draw(pose, out, RenderTypes.eyes(ChromeNeon.id("textures/mob/" + texture + "_glowmask.png")), part, 0xF000F0, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static void draw(PoseStack pose, SubmitNodeCollector out, RenderType type, Part part, int light, int overlay) {
        out.submitCustomGeometry(pose, type, (p, buffer) -> { for (ModelPart.Cube cube : part.cubes) cube.compile(p, buffer, light, overlay, -1); });
    }
}
