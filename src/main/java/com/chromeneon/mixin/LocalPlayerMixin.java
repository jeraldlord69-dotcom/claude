package com.chromeneon.mixin;

import com.chromeneon.client.ScreenEffects;
import java.util.List;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the mod's screen effects to the ones the game already draws for you. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Inject(method = "getActivePostEffects", at = @At("RETURN"), cancellable = true)
    private void chromeneon$addScreenEffects(CallbackInfoReturnable<List<Identifier>> info) {
        info.setReturnValue(ScreenEffects.with(info.getReturnValue()));
    }
}
