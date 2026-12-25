package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Things the mod remembers on an item. */
public final class ModData {
    public static final DeferredRegister<DataComponentType<?>> TYPES = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ChromeNeon.MOD_ID);

    /** How many rounds are in a gun. */
    public static final RegistryObject<DataComponentType<Integer>> ROUNDS = TYPES.register("rounds",
            () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private ModData() {}
}
