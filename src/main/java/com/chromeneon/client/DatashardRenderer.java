package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.item.DatashardItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Draws the Datashard with its moving parts, plus a second pass for the parts that glow in the dark. */
public class DatashardRenderer extends GeoItemRenderer<DatashardItem> {
    public DatashardRenderer() {
        super(new DefaultedItemGeoModel<>(ChromeNeon.id("datashard")));
        withRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            protected RenderType getRenderType(GeoRenderState state) {
                return RenderTypes.eyes(getTextureResource(state)) /* never shaded, so it stays bright from every side */;
            }
        });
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
