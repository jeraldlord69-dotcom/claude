package com.chromeneon.client;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.mesh.GlowLayer;
import com.chromeneon.client.mesh.MeshModels;
import com.chromeneon.item.MachineItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.model.DefaultedBlockGeoModel;
import com.geckolib.renderer.GeoItemRenderer;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

/** Draws a machine in your hand and inventory, using the block's own model. */
public class MachineItemRenderer extends GeoItemRenderer<MachineItem> {
    public MachineItemRenderer(String name) {
        super(new DefaultedBlockGeoModel<MachineItem>(ChromeNeon.id(name)) {
            @Override public Identifier getTextureResource(GeoRenderState state) { return MeshModels.picture("block/" + name); }
            @Override public BakedGeoModel getBakedModel(Identifier model) { return MeshModels.dress(super.getBakedModel(model), model); }
        });
        withRenderLayer(new GlowLayer<>(this));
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
