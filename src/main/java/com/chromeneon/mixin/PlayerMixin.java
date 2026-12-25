package com.chromeneon.mixin;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.TimeSlow;
import com.chromeneon.weapon.KatanaItem;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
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

    /** A katana draws its own thin cut, so the game's big white sweep stays away. Everything close by still gets hit. */
    @Redirect(method = "doSweepAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"), require = 0)
    private int chromeneon$thinCut(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        return ((Player) (Object) this).getMainHandItem().getItem() instanceof KatanaItem ? 0 : level.sendParticles(particle, x, y, z, count, dx, dy, dz, speed);
    }
}
