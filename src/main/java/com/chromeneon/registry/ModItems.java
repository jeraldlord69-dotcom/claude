package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.item.DatashardItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every item in the mod is listed here. */
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ChromeNeon.MOD_ID);

    public static final RegistryObject<Item> DATASHARD = ITEMS.register("datashard",
            () -> new DatashardItem(new Item.Properties()
                    .setId(ITEMS.key("datashard"))
                    .stacksTo(1)
                    .rarity(Rarity.UNCOMMON)));

    private ModItems() {}
}
