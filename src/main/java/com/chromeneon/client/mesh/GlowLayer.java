package com.chromeneon.client.mesh;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Draws what glows on a model. It is never shaded, so it stays bright from every side. */
public class GlowLayer<T extends GeoAnimatable, O, R extends GeoRenderState> extends AutoGlowingGeoLayer<T, O, R> {
    public GlowLayer(GeoRenderer<T, O, R> renderer) { super(renderer); }

    @Override protected RenderType getRenderType(R state) { return RenderTypes.eyes(getTextureResource(state)); }
    @Override protected int getBrightness(R state) { return MeshModels.GLOW; }
}
