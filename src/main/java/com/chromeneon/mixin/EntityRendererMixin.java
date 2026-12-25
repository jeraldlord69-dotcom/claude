package com.chromeneon.mixin;

import com.chromeneon.client.Optics;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives enemies the game's own glowing outline while you have Kiroshi Optics. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void chromeneon$outlineEnemies(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo info) {
        int colour = Optics.outline(entity);
        if (colour != 0) state.outlineColor = colour;
    }
}
