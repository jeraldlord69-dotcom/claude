package com.chromeneon.client.mesh;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.Identifier;

/** Puts Blender shapes on the bones of GeckoLib's models, so all its animations move them. */
public final class MeshModels {
    /**
     * Where the picture of a detailed model is. The ones for items and blocks have a folder of their own: the game packs everything in
     * textures/item and textures/block into its two big sheets, and pictures this large would make those a gigabyte for nothing.
     */
    public static Identifier picture(String name) { return com.chromeneon.ChromeNeon.id("textures/" + (name.startsWith("item/") || name.startsWith("block/") ? "mesh/" : "") + name + ".png"); }

    /** The brightness that only our glow layers use. It tells a part to draw just its glowing faces. */
    public static final int GLOW = 0xF000F1;
    private static final Map<BakedGeoModel, BakedGeoModel> MADE = new WeakHashMap<>();

    private MeshModels() {}

    /** The same model with the shape file that belongs to it, such as item/pistol. */
    public static synchronized BakedGeoModel dress(BakedGeoModel bones, Identifier model) {
        if (bones == null || bones.isMissingno()) return bones;
        return MADE.computeIfAbsent(bones, plain -> {
            String path = model.getPath().replaceFirst("^geckolib/models/", "").replaceFirst("\\.geo\\.json$|\\.json$", "");
            Mesh mesh = Mesh.get(path);
            GeoBone[] top = new GeoBone[plain.topLevelBones().length];
            for (int i = 0; i < top.length; i++) top[i] = new Bone(null, plain.topLevelBones()[i], mesh);
            return new BakedGeoModel(top, plain.locators(), plain.properties());
        });
    }

    private static final class Bone extends GeoBone {
        private final Mesh.Part part;

        Bone(GeoBone parent, GeoBone plain, Mesh mesh) {
            super(parent, plain.name(), new GeoBone[plain.children().length], plain.locators(), plain.pivotX(), plain.pivotY(), plain.pivotZ(), plain.baseRotX(), plain.baseRotY(), plain.baseRotZ());
            part = mesh.part(plain.name());
            for (int i = 0; i < children.length; i++) children[i] = new Bone(this, plain.children()[i], mesh);
        }

        @Override
        public <R extends GeoRenderState> void render(RenderPassInfo<R> pass, PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            if (part == null || frameSnapshot != null && frameSnapshot.isHidden()) return;
            part.draw(pose.last(), out, light == GLOW, 1, 1, false, light, overlay, colour);
        }

        // Two bones are only the same if they are the same one. The parts can be large, so nothing should compare them
        @Override public boolean equals(Object other) { return this == other; }
        @Override public int hashCode() { return System.identityHashCode(this); }
    }
}
