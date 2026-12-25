package com.chromeneon.mixin;

import com.chromeneon.cyberware.TimeSlow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holding the use key places blocks more slowly in slowed time. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow private int rightClickDelay;
    @Shadow public LocalPlayer player;

    @Inject(method = "startUseItem", at = @At("RETURN"))
    private void chromeneon$slowHands(CallbackInfo info) {
        if (player != null && rightClickDelay > 0) rightClickDelay = Math.round(rightClickDelay / TimeSlow.speed(player));
    }
}
