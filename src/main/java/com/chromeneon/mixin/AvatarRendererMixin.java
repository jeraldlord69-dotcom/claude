package com.chromeneon.mixin;

import com.chromeneon.client.body.BodyLayer;
import com.chromeneon.client.body.Looks;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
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

    /** Optical Camo hides everything: the body, armour, what is in the hands, and the name. BodyLayer draws a faint shimmer in its place. */
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void chromeneon$hide(Avatar player, AvatarRenderState state, float partial, CallbackInfo info) {
        if (!Looks.hidden(state.id)) return;
        state.isInvisible = state.isInvisibleToPlayer = true;
        state.headEquipment = state.chestEquipment = state.legsEquipment = state.feetEquipment = ItemStack.EMPTY;
        state.rightHandItemState.clear();
        state.leftHandItemState.clear();
        state.nameTag = null;
        state.showCape = false;
        state.arrowCount = state.stingerCount = 0;
        state.parrotOnLeftShoulder = state.parrotOnRightShoulder = null;
    }

    /** Riders lean over together with their bike. */
    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("HEAD"))
    private void chromeneon$lean(AvatarRenderState state, com.mojang.blaze3d.vertex.PoseStack pose, float bodyRot, float scale, CallbackInfo info) {
        if (state.isPassenger) com.chromeneon.client.body.Riding.lean(state, pose);
    }
}
