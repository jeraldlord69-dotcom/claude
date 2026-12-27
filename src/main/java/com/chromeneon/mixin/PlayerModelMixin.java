package com.chromeneon.mixin;

import com.chromeneon.client.body.Looks;
import com.chromeneon.client.weapon.Carried;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Raises a player's arms while their Mantis Blades are out, or while they hold one of our weapons. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void chromeneon$raiseBlades(AvatarRenderState state, CallbackInfo info) {
        if (state.isPassenger && com.chromeneon.client.body.Riding.pose((PlayerModel) (Object) this, state)) return;
        Looks.pose((PlayerModel) (Object) this, state);
        Carried.pose((PlayerModel) (Object) this, state);
    }
}
