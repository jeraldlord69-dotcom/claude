package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Half a heart every second, straight through armour. Milk stops it. */
public class BleedEffect extends MobEffect {
    private static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ChromeNeon.id("bleeding"));

    public BleedEffect() { super(MobEffectCategory.HARMFUL, 0xC01830); }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplifier) {
        int protectedFor = mob.getInvulnerableTime(); // bleeding must not shield anyone from the next real hit
        mob.setInvulnerableTime(0);
        mob.hurtServer(level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE)), 1 + amplifier);
        mob.setInvulnerableTime(protectedFor);
        level.sendParticles(new DustParticleOptions(0xC01830, 0.9F), mob.getX(), mob.getY(0.6), mob.getZ(), 6, mob.getBbWidth() * 0.3, mob.getBbHeight() * 0.2, mob.getBbWidth() * 0.3, 0);
        return true;
    }

    @Override public boolean shouldApplyEffectTickThisTick(int left, int amplifier) { return left % 20 == 0; }
}
