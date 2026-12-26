package com.chromeneon.client.mob;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.mesh.Boxes;
import com.chromeneon.client.mesh.Mesh;
import com.chromeneon.client.mesh.MeshModels;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * A character on the game's own kind of skeleton: people are made of boxes like a player, and the drone comes from Blender. The game draws it like any of its mobs, so outlines, the red flash of a hit
 * and the copies a Sandevistan leaves behind all work by themselves.
 */
public abstract class MeshModel extends EntityModel<MobLook> {
    private static final Set<String> BLENDER = Set.of("security_drone");
    protected final Map<String, ModelPart> parts;
    private final Map<String, String> parents;

    private record Skeleton(ModelPart root, Map<String, ModelPart> parts, Map<String, String> parents) {}

    protected MeshModel(String name) { this(read(name)); }

    private MeshModel(Skeleton skeleton) {
        super(skeleton.root);
        parts = skeleton.parts;
        parents = skeleton.parents;
    }

    /** One moving part. The game thinks it is a box, but it draws our shape. */
    private static final class Shape extends ModelPart.Cube {
        private final Mesh.Part shape;
        private final Vector3f hinge;

        Shape(Mesh.Part shape, Vector3f hinge) {
            super(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, false, 16, 16, Set.of());
            this.shape = shape;
            this.hinge = hinge;
        }

        @Override
        public void compile(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int colour) {
            PoseStack.Pose own = pose.copy();
            own.translate(-hinge.x / 16, -hinge.y / 16, -hinge.z / 16);
            shape.draw(own, out, light == MeshModels.GLOW, -1, -1, own.pose().determinant() < 0, light, overlay, colour);
        }
    }

    private static Skeleton read(String name) {
        Map<String, ModelPart> parts = new HashMap<>();
        Map<String, String> parents = new HashMap<>();
        Map<String, Map<String, ModelPart>> children = new HashMap<>();
        Map<String, ModelPart> top = new LinkedHashMap<>();
        Map<String, Vector3f> hinges = new HashMap<>();
        Mesh mesh = null; // only the drone still has one
        try (var in = Minecraft.getInstance().getResourceManager().openAsReader(ChromeNeon.id("mesh/mob/" + name + ".json"))) {
            for (var element : JsonParser.parseReader(in).getAsJsonArray()) {
                var bone = element.getAsJsonObject();
                var pivot = bone.getAsJsonArray("pivot");
                String own = bone.get("name").getAsString(), parent = bone.has("parent") ? bone.get("parent").getAsString() : null;
                Vector3f hinge = new Vector3f(pivot.get(0).getAsFloat(), -pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat()), from = parent == null ? new Vector3f() : hinges.get(parent);
                hinges.put(own, hinge);
                List<ModelPart.Cube> cubes = Boxes.read(bone);
                if (cubes.isEmpty() && BLENDER.contains(name)) {
                    if (mesh == null) mesh = Mesh.get("mob/" + name);
                    Mesh.Part shape = mesh.part(own);
                    if (shape != null) cubes = List.of(new Shape(shape, hinge));
                }
                Map<String, ModelPart> below = new LinkedHashMap<>();
                ModelPart part = new ModelPart(cubes, below);
                part.setInitialPose(PartPose.offset(hinge.x - from.x, hinge.y - from.y, hinge.z - from.z));
                part.resetPose();
                children.put(own, below);
                (parent == null ? top : children.get(parent)).put(own, part);
                parts.put(own, part);
                if (parent != null) parents.put(own, parent);
            }
        } catch (Exception e) {
            ChromeNeon.LOGGER.error("Could not read the skeleton of {}", name, e);
        }
        return new Skeleton(new ModelPart(List.of(), top), parts, parents);
    }

    /** Moves the drawing position to a part, with everything it hangs from. Places after this are counted from its hinge. */
    public void go(PoseStack pose, String part) {
        String parent = parents.get(part);
        if (parent != null) go(pose, parent);
        else root.translateAndRotate(pose);
        parts.get(part).translateAndRotate(pose);
    }

    protected void show(String part, boolean visible) {
        ModelPart p = parts.get(part);
        if (p != null) p.visible = visible;
    }

    /** Adds to how a part is turned, in degrees. */
    protected void turn(String part, float x, float y, float z) {
        ModelPart p = parts.get(part);
        if (p == null) return;
        p.xRot += x * Mth.DEG_TO_RAD;
        p.yRot += y * Mth.DEG_TO_RAD;
        p.zRot += z * Mth.DEG_TO_RAD;
    }

    /** Moves a part in pixels. y points down. */
    protected void shift(String part, float x, float y, float z) {
        ModelPart p = parts.get(part);
        if (p == null) return;
        p.x += x;
        p.y += y;
        p.z += z;
    }

    protected void scale(String part, float size) {
        ModelPart p = parts.get(part);
        p.xScale = p.yScale = p.zScale = size;
    }

    /** Puts a movement over the pose there is now. strength runs from 0 (not at all) to 1 (nothing else). */
    protected void play(Clip clip, float time, float strength) {
        if (strength <= 0) return;
        clip.each(time, (part, now) -> {
            ModelPart p = parts.get(part);
            if (p == null) return;
            if (clip.moves(part)) { // a shift instead of a turn
                p.x += now[0] * strength;
                p.y += now[1] * strength;
                p.z += now[2] * strength;
                return;
            }
            p.xRot = Mth.lerp(strength, p.xRot, now[0] * Mth.DEG_TO_RAD);
            p.yRot = Mth.lerp(strength, p.yRot, now[1] * Mth.DEG_TO_RAD);
            p.zRot = Mth.lerp(strength, p.zRot, now[2] * Mth.DEG_TO_RAD);
        });
    }

    /** Eases in at the start of a move and out at its end. */
    protected static float blend(float age, float length, float in, float out) {
        float t = Math.clamp(Math.min(age / in, (length - age) / out), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
