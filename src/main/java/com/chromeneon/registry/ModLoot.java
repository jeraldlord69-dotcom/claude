package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.loot.AddLootModifier;
import com.mojang.serialization.MapCodec;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Loot changes. Which items go where is set in data/chromeneon/loot_modifiers. */
public final class ModLoot {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ChromeNeon.MOD_ID);

    static {
        MODIFIERS.register("add_item", () -> AddLootModifier.CODEC);
    }

    private ModLoot() {}
}
