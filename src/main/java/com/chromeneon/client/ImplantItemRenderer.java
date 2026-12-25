package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.mesh.GlowLayer;
import com.chromeneon.client.mesh.MeshModels;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** Draws a moving item model. Items can share one model and wear different colours. */
public class ImplantItemRenderer<T extends Item & GeoItem> extends GeoItemRenderer<T> {
    public ImplantItemRenderer(String model, String colours) {
        super(new DefaultedItemGeoModel<T>(ChromeNeon.id(model)) {
            private final Identifier texture = ChromeNeon.id("textures/item/" + colours + ".png");
            @Override public Identifier getTextureResource(GeoRenderState state) { return texture; }
            @Override public BakedGeoModel getBakedModel(Identifier model) { return MeshModels.dress(super.getBakedModel(model), model); }
        });
        withRenderLayer(new GlowLayer<>(this));
    }

    public static class Provider implements GeoRenderProvider {
        private final String model, colours;
        private GeoItemRenderer<?> renderer;

        public Provider(String model, String colours) {
            this.model = model;
            this.colours = colours;
        }

        @Override
        public GeoItemRenderer<?> getGeoItemRenderer() {
            if (renderer == null) renderer = new ImplantItemRenderer<>(model, colours);
            return renderer;
        }
    }
}
