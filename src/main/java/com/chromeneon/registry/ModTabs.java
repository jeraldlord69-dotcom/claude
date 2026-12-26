package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.ImplantType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** The mod's own tab in the creative inventory. New items appear in it automatically. */
public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ChromeNeon.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.chromeneon.main"))
                    .icon(() -> new ItemStack(ModItems.IMPLANTS.get(ImplantType.SANDEVISTAN).getLast().get()))
                    .displayItems((params, output) ->
                            ModItems.ITEMS.getEntries().stream().distinct().filter(item -> item != ModItems.DATASHARD).forEach(item -> output.accept(item.get())))
                    .build());

    private ModTabs() {}
}
