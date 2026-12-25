package com.chromeneon.mixin;

import com.chromeneon.weapon.KatanaItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets a raised katana send arrows, bullets and everything else that flies back where it came from. */
@Mixin(Projectile.class)
public abstract class ProjectileMixin {
    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
    private void chromeneon$turnAway(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> info) {
        if (hit instanceof EntityHitResult struck && struck.getEntity() instanceof ServerPlayer player && KatanaItem.deflects(player, (Projectile) (Object) this)) info.setReturnValue(ProjectileDeflection.AIM_DEFLECT);
    }
}
