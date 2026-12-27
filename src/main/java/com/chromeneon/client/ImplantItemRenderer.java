package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.mesh.GlowLayer;
import com.chromeneon.client.mesh.MeshModels;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.GeoItemRenderer.RenderData;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.constant.dataticket.DataTicket;
import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import com.chromeneon.client.weapon.Fittings;
import com.chromeneon.weapon.Attachment;
import com.chromeneon.weapon.Gun;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** Draws a moving item model. Items can share one model and wear different colours. */
public class ImplantItemRenderer<T extends Item & GeoItem> extends GeoItemRenderer<T> {
    public ImplantItemRenderer(String model, String colours, Gun gun) {
        super(new DefaultedItemGeoModel<T>(ChromeNeon.id(model)) {
            private final Identifier texture = MeshModels.picture("item/" + colours);
            @Override public Identifier getTextureResource(GeoRenderState state) { return texture; }
            @Override public BakedGeoModel getBakedModel(Identifier model) { return MeshModels.dress(super.getBakedModel(model), model); }
        });
        withRenderLayer(new GlowLayer<>(this));
        if (gun != null) withRenderLayer(new Fitted<>(this, gun));
    }

    private static final DataTicket<List<Attachment>> PARTS = DataTicket.create("chromeneon_gun_parts", new TypeToken<List<Attachment>>() {});

    /** What is fitted to a gun that someone else holds, or that lies on the ground. */
    private static class Fitted<T extends Item & GeoItem> extends GeoRenderLayer<T, RenderData, GeoRenderState> {
        private final Gun gun;

        Fitted(GeoItemRenderer<T> renderer, Gun gun) {
            super(renderer);
            this.gun = gun;
        }

        @Override public void addRenderData(T item, RenderData data, GeoRenderState state, float partial) { state.addGeckolibData(PARTS, Attachment.in(data.itemStack())); }

        @Override
        public void preRender(RenderPassInfo<GeoRenderState> pass, SubmitNodeCollector out) {
            List<Attachment> parts = pass.getOrDefaultGeckolibData(PARTS, List.of());
            if (parts.isEmpty()) return;
            pass.addBoneUpdater((p, bones) -> {
                bones.ifPresent("magazine", bone -> bone.setScaleY(Fittings.length(parts)));
                if (parts.stream().anyMatch(part -> part.place == Attachment.Place.BELOW)) bones.ifPresent("stop", bone -> bone.setScale(0, 0, 0));
            });
        }

        @Override
        public void submitRenderTask(RenderPassInfo<GeoRenderState> pass, SubmitNodeCollector out) {
            List<Attachment> parts = pass.getOrDefaultGeckolibData(PARTS, List.of());
            if (parts.isEmpty() || !pass.willRender()) return;
            PoseStack pose = pass.poseStack();
            pose.pushPose();
            pose.last().set(pass.getModelRenderMatrixPose());
            Fittings.draw(pose, out, pass.packedLight(), pass.packedOverlay(), gun, parts, 0);
            pose.popPose();
        }
    }

    public static class Provider implements GeoRenderProvider {
        private final String model, colours;
        private final Gun gun;
        private GeoItemRenderer<?> renderer;

        public Provider(String model, String colours) { this(model, colours, null); }

        public Provider(String model, String colours, Gun gun) {
            this.gun = gun;
            this.model = model;
            this.colours = colours;
        }

        @Override
        public GeoItemRenderer<?> getGeoItemRenderer() {
            if (renderer == null) renderer = new ImplantItemRenderer<>(model, colours, gun);
            return renderer;
        }
    }
}
