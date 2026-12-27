package com.chromeneon;

import com.chromeneon.client.ClientSetup;
import com.chromeneon.cyberware.CyberCommand;
import com.chromeneon.cyberware.Combat;
import com.chromeneon.cyberware.Quiet;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModBlocks;
import com.chromeneon.registry.ModData;
import com.chromeneon.registry.ModEffects;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModLoot;
import com.chromeneon.registry.ModMenus;
import com.chromeneon.registry.ModRecipes;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.registry.ModTabs;
import com.chromeneon.weapon.Gunner;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/** Starting point of the mod. Forge creates this class once when the game loads. */
@Mod(ChromeNeon.MOD_ID)
public final class ChromeNeon {
    public static final String MOD_ID = "chromeneon";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ChromeNeon(FMLJavaModLoadingContext context) {
        context.registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER, com.chromeneon.config.WorldConfig.SPEC);
        var modBus = context.getModBusGroup();
        ModSounds.SOUNDS.register(modBus);
        ModData.TYPES.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModRecipes.TYPES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModLoot.MODIFIERS.register(modBus);
        ModTabs.TABS.register(modBus);
        com.chromeneon.world.CityStructure.TYPES.register(modBus);
        ModEntities.listen();
        Network.init();
        Cyberware.listen();
        Combat.listen();
        ModBlocks.listen();
        Quiet.listen();
        com.chromeneon.mob.Jobs.listen();
        Gunner.listen();
        com.chromeneon.mob.Calls.listen();
        CyberCommand.listen();
        if (FMLEnvironment.dist.isClient()) ClientSetup.init(context);
        LOGGER.info("Chrome & Neon loaded");
    }

    /** Builds an id such as "chromeneon:datashard". */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
