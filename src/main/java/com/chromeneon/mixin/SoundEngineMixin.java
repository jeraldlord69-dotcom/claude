package com.chromeneon.mixin;

import com.chromeneon.client.ScreenEffects;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes the world sound deep and slow while your Sandevistan runs. */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    @Inject(method = "calculatePitch", at = @At("RETURN"), cancellable = true)
    private void chromeneon$slowSounds(SoundInstance sound, CallbackInfoReturnable<Float> info) {
        info.setReturnValue(ScreenEffects.pitch(sound, info.getReturnValue()));
    }
}
