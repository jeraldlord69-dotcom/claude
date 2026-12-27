package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.BleedEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ChromeNeon.MOD_ID);

    public static final RegistryObject<MobEffect> BLEEDING = EFFECTS.register("bleeding", BleedEffect::new);

    /** From Red Haze: everything you do hurts more. The bonus itself is in Skills.strengthen. */
    public static final RegistryObject<MobEffect> RED_HAZE = EFFECTS.register("red_haze", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0xFF5A2E) {});

    private ModEffects() {}
}
