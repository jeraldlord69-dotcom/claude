package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.block.RipperdocChairBlock;
import com.chromeneon.block.RipperdocChairEntity;
import com.chromeneon.block.TechBenchBlock;
import com.chromeneon.block.TechBenchEntity;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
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

    public static final RegistryObject<Block> SCRAP_ORE = ore("scrap_ore", 0, 2, false);
    public static final RegistryObject<Block> DEEPSLATE_SCRAP_ORE = ore("deepslate_scrap_ore", 0, 2, true);
    public static final RegistryObject<Block> CHROME_ORE = ore("chrome_ore", 3, 7, false);
    public static final RegistryObject<Block> DEEPSLATE_CHROME_ORE = ore("deepslate_chrome_ore", 3, 7, true);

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

    private static RegistryObject<Block> ore(String name, int minXp, int maxXp, boolean deep) {
        var properties = BlockBehaviour.Properties.of().requiresCorrectToolForDrops()
                .mapColor(deep ? MapColor.DEEPSLATE : MapColor.STONE).strength(deep ? 4.5F : 3, 3);
        if (deep) properties.sound(BlockSoundSets.DEEPSLATE);
        return block(name, p -> new DropExperienceBlock(UniformInt.of(minXp, maxXp), p), properties);
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops()
                .strength(3.5F, 6).sound(BlockSoundSets.METAL).noOcclusion();
    }

    private ModBlocks() {}
}
