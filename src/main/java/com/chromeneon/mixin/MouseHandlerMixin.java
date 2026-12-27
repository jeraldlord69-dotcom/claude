package com.chromeneon.mixin;

import com.chromeneon.client.weapon.Trigger;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Turns you more slowly while you look through a scope, or aiming at something far away would be a matter of luck. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
    private double chromeneon$slowerSideways(double turn) { return turn * Trigger.turning(); }

    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1)
    private double chromeneon$slowerUp(double turn) { return turn * Trigger.turning(); }
}
