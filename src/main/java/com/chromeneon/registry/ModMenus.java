package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.menu.ChairMenu;
import com.chromeneon.menu.TechBenchMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every screen that talks to the server. */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, ChromeNeon.MOD_ID);

    public static final RegistryObject<MenuType<TechBenchMenu>> TECH_BENCH =
            MENUS.register("tech_bench", () -> IForgeMenuType.create(TechBenchMenu::new));
    public static final RegistryObject<MenuType<ChairMenu>> RIPPERDOC_CHAIR =
            MENUS.register("ripperdoc_chair", () -> IForgeMenuType.create((id, inventory, data) -> new ChairMenu(id)));

    public static final RegistryObject<MenuType<com.chromeneon.menu.FixerMenu>> FIXER =
            MENUS.register("fixer", () -> IForgeMenuType.create(com.chromeneon.menu.FixerMenu::new));

    private ModMenus() {}
}
