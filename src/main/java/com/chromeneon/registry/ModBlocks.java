package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.block.RipperdocChairBlock;
import com.chromeneon.block.RipperdocChairEntity;
import com.chromeneon.block.TechBenchBlock;
import com.chromeneon.block.TechBenchEntity;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Every block in the mod, and the "block entities" that let machines remember things. */
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ChromeNeon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ChromeNeon.MOD_ID);


    public static final RegistryObject<TechBenchBlock> TECH_BENCH = block("tech_bench", TechBenchBlock::new, machine()
            .lightLevel(state -> state.getValue(TechBenchBlock.WORKING) ? 11 : 6));
    public static final RegistryObject<RipperdocChairBlock> RIPPERDOC_CHAIR = block("ripperdoc_chair", RipperdocChairBlock::new, machine()
            .pushReaction(PushReaction.IMMOVEABLE)
            .lightLevel(state -> state.getValue(RipperdocChairBlock.OCCUPIED) ? 11 : 6));

    public static final RegistryObject<BlockEntityType<TechBenchEntity>> TECH_BENCH_ENTITY = ENTITIES.register("tech_bench",
            () -> new BlockEntityType<>(TechBenchEntity::new, Set.of(TECH_BENCH.get())));
    public static final RegistryObject<BlockEntityType<RipperdocChairEntity>> RIPPERDOC_CHAIR_ENTITY = ENTITIES.register("ripperdoc_chair",
            () -> new BlockEntityType<>(RipperdocChairEntity::new, Set.of(RIPPERDOC_CHAIR.get())));

    private static <B extends Block> RegistryObject<B> block(String name, Function<BlockBehaviour.Properties, B> make, BlockBehaviour.Properties properties) {
        return BLOCKS.register(name, () -> make.apply(properties.setId(BLOCKS.key(name))));
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops()
                .strength(3.5F, 6).sound(BlockSoundSets.METAL).noOcclusion();
    }

    /** What the ores and materials of versions before 0.11.0 have become, for worlds that still have them. */
    private static final java.util.Map<String, String> OLD_BLOCKS = java.util.Map.of("scrap_ore", "stone", "chrome_ore", "stone", "deepslate_scrap_ore", "deepslate", "deepslate_chrome_ore", "deepslate"),
            OLD_ITEMS = java.util.Map.of("scrap", "iron_nugget", "scrap_ore", "iron_nugget", "deepslate_scrap_ore", "iron_nugget", "circuit", "gold_nugget", "raw_chrome", "diamond", "chrome_ingot", "diamond", "chrome_ore", "diamond", "deepslate_chrome_ore", "diamond", "chrome_alloy", "netherite_scrap", "gang_tag", "emerald");

    /** The vanilla name for an old one of ours, or null. Used by NamespacedWrapperMixin while a world is read. */
    public static net.minecraft.resources.Identifier now(net.minecraft.resources.ResourceKey<?> registry, net.minecraft.resources.Identifier old) {
        if (!old.getNamespace().equals(ChromeNeon.MOD_ID)) return null;
        String path = registry.identifier().getPath(), now = path.equals("block") ? OLD_BLOCKS.get(old.getPath()) : path.equals("item") ? OLD_ITEMS.get(old.getPath()) : null;
        return now == null ? null : net.minecraft.resources.Identifier.withDefaultNamespace(now);
    }

    public static void listen() {
        net.minecraftforge.registries.MissingMappingsEvent.BUS.addListener((net.minecraftforge.registries.MissingMappingsEvent event) -> {
            replace(event, net.minecraft.core.registries.Registries.BLOCK, OLD_BLOCKS, net.minecraft.core.registries.BuiltInRegistries.BLOCK);
            replace(event, net.minecraft.core.registries.Registries.ITEM, OLD_ITEMS, net.minecraft.core.registries.BuiltInRegistries.ITEM);
        });
    }

    private static <T> void replace(net.minecraftforge.registries.MissingMappingsEvent event, net.minecraft.resources.ResourceKey<? extends net.minecraft.core.Registry<T>> kind, java.util.Map<String, String> known, net.minecraft.core.Registry<T> registry) {
        for (var old : event.getMappings(kind, ChromeNeon.MOD_ID)) if (known.containsKey(old.getKey().getPath())) old.remap(registry.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(known.get(old.getKey().getPath()))));
    }

    private ModBlocks() {}
}
