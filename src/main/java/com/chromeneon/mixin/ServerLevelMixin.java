package com.chromeneon.mixin;

import com.chromeneon.cyberware.TimeSlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets a Sandevistan hold back mobs and projectiles on the server. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void chromeneon$slowTime(Entity entity, CallbackInfo info) {
        if (TimeSlow.mustWait(entity)) info.cancel();
    }
}
