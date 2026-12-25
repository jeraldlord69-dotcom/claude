package com.chromeneon.mixin;

import com.chromeneon.cyberware.TimeSlow;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps your own view and hands smooth while someone else's Sandevistan slows you. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private Entity entity;

    @Inject(method = "getCameraEntityPartialTicks", at = @At("RETURN"), cancellable = true)
    private void chromeneon$stretchTime(CallbackInfoReturnable<Float> info) {
        if (entity != null) info.setReturnValue(TimeSlow.stretch(entity, info.getReturnValue()));
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void chromeneon$slowTime(CallbackInfo info) {
        if (entity != null && TimeSlow.isWaiting(entity)) info.cancel();
    }
}
