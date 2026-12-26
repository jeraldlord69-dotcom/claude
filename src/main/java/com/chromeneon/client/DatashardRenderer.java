package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.mesh.GlowLayer;
import com.chromeneon.client.mesh.MeshModels;
import com.chromeneon.item.DatashardItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

/** Draws the Datashard with its moving parts, plus a second pass for the parts that glow in the dark. */
public class DatashardRenderer extends GeoItemRenderer<DatashardItem> {
    public DatashardRenderer() {
        super(new DefaultedItemGeoModel<DatashardItem>(ChromeNeon.id("datashard")) {
            @Override public Identifier getTextureResource(GeoRenderState state) { return MeshModels.picture("item/datashard"); }
            @Override public BakedGeoModel getBakedModel(Identifier model) { return MeshModels.dress(super.getBakedModel(model), model); }
        });
        withRenderLayer(new GlowLayer<>(this));
    }

    public static class Provider implements GeoRenderProvider {
        private DatashardRenderer renderer;

        @Override
        public GeoItemRenderer<?> getGeoItemRenderer() {
            if (renderer == null) renderer = new DatashardRenderer();
            return renderer;
        }
    }
}
