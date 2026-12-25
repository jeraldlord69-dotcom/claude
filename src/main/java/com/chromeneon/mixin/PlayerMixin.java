package com.chromeneon.mixin;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.TimeSlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    /** Holds back a player's body on the server while someone else's Sandevistan slows them. Implants keep real time. */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void chromeneon$slowTime(CallbackInfo info) {
        if (!((Object) this instanceof ServerPlayer player) || !TimeSlow.bodyMustWait(player)) return;
        Cyberware.tickPlayer(player);
        info.cancel();
    }

    /** The key press that makes you jump in mid-air should not also open an elytra. The next one does. */
    @Inject(method = "tryToStartFallFlying", at = @At("HEAD"), cancellable = true)
    private void chromeneon$jumpFirst(CallbackInfoReturnable<Boolean> info) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide() && Cyberware.jumpedInAir && player.isLocalPlayer()) info.setReturnValue(false);
    }
}
