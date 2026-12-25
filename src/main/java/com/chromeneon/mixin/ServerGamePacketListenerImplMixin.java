package com.chromeneon.mixin;

import com.chromeneon.cyberware.TimeSlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A jump in slowed time takes long enough to look like flying, which servers kick you for. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow public ServerPlayer player;
    @Shadow private int aboveGroundTickCount;
    @Shadow private int aboveGroundVehicleTickCount;

    @Inject(method = "tickPlayer", at = @At("HEAD"))
    private void chromeneon$slowIsNotFlying(CallbackInfoReturnable<Boolean> info) {
        if (TimeSlow.speed(player) < 1) aboveGroundTickCount = aboveGroundVehicleTickCount = 0;
    }
}
