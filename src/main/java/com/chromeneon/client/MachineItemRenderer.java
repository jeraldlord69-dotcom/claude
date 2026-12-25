package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.item.MachineItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Draws a machine in your hand and inventory, using the block's own model. */
public class MachineItemRenderer extends GeoItemRenderer<MachineItem> {
    public MachineItemRenderer(String name) {
        super(new DefaultedBlockGeoModel<>(ChromeNeon.id(name)));
        withRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            protected RenderType getRenderType(GeoRenderState state) {
                return RenderTypes.eyes(getTextureResource(state)) /* never shaded, so it stays bright from every side */;
            }
        });
    }

    public static class Provider implements GeoRenderProvider {
        private final String name;
        private MachineItemRenderer renderer;

        public Provider(String name) {
            this.name = name;
        }

        @Override
        public GeoItemRenderer<?> getGeoItemRenderer() {
            if (renderer == null) renderer = new MachineItemRenderer(name);
            return renderer;
        }
    }
}
