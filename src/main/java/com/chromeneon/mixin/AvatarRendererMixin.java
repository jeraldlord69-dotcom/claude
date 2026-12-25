package com.chromeneon.mixin;

import com.chromeneon.client.body.BodyLayer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets everyone see the implants on a player's body. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin extends LivingEntityRenderer<Avatar, AvatarRenderState, PlayerModel> {
    private AvatarRendererMixin(EntityRendererProvider.Context context) { super(context, null, 0); }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void chromeneon$showImplants(EntityRendererProvider.Context context, boolean slim, CallbackInfo info) {
        addLayer(new BodyLayer(this));
    }
}
