package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** Draws a moving item model. Items can share one model and wear different colours. */
public class ImplantItemRenderer<T extends Item & GeoItem> extends GeoItemRenderer<T> {
    public ImplantItemRenderer(String model, String colours) {
        super(new DefaultedItemGeoModel<T>(ChromeNeon.id(model)) {
            private final Identifier texture = ChromeNeon.id("textures/item/" + colours + ".png");
            @Override public Identifier getTextureResource(GeoRenderState state) { return texture; }
        });
        withRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            protected RenderType getRenderType(GeoRenderState state) {
                return RenderTypes.eyes(getTextureResource(state)) /* never shaded, so it stays bright from every side */;
            }
        });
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
