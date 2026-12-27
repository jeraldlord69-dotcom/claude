package com.chromeneon.world;

import com.chromeneon.ChromeNeon;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.chromeneon.registry.ModBlocks;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** The game's own way to put buildings together, but only on ground that is dry and flat enough. Otherwise half a city could hang over a cliff. */
public class CityStructure extends Structure {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ChromeNeon.MOD_ID);
    public static final MapCodec<CityStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i), JigsawStructure.CODEC.forGetter(s -> s.plan), Codec.INT.fieldOf("reach").forGetter(s -> s.reach), Codec.INT.fieldOf("steepest").forGetter(s -> s.steepest)).apply(i, CityStructure::new));
    public static final RegistryObject<StructureType<CityStructure>> TYPE = TYPES.register("city", () -> () -> CODEC);

    private final JigsawStructure plan;
    private final int reach, steepest; // how far from the middle it looks, and how many blocks of difference are fine

    public CityStructure(StructureSettings settings, JigsawStructure plan, int reach, int steepest) {
        super(settings);
        this.plan = plan;
        this.reach = reach;
        this.steepest = steepest;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ(), low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int side = -1; side <= 1; side++) {
            for (int ahead = -1; ahead <= 1; ahead++) { // nine spots, and it stops at the first that is no good
                int top = height(context, x + side * reach, z + ahead * reach, Heightmap.Types.WORLD_SURFACE_WG);
                low = Math.min(low, top);
                high = Math.max(high, top);
                if (high - low > steepest || top != height(context, x + side * reach, z + ahead * reach, Heightmap.Types.OCEAN_FLOOR_WG)) return Optional.empty(); // too steep, or under water
            }
        }
        return plan.findValidGenerationPoint(context);
    }

    /** A foundation: from under every building down to solid ground. */
    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox area, ChunkPos chunk, PiecesContainer pieces) {
        var fill = ModBlocks.CITY.get("concrete_panel").get().defaultBlockState();
        var at = new BlockPos.MutableBlockPos();
        for (StructurePiece piece : pieces.pieces()) {
            BoundingBox box = piece.getBoundingBox();
            for (int x = Math.max(box.minX(), area.minX()); x <= Math.min(box.maxX(), area.maxX()); x++) {
                for (int z = Math.max(box.minZ(), area.minZ()); z <= Math.min(box.maxZ(), area.maxZ()); z++) {
                    for (int y = box.minY() - 1; y > level.getMinY() && y > box.minY() - 40; y--) {
                        var now = level.getBlockState(at.set(x, y, z));
                        if (!now.isAir() && !now.liquid() && !now.canBeReplaced()) break;
                        level.setBlock(at, fill, 2);
                    }
                }
            }
        }
    }

    private static int height(GenerationContext context, int x, int z, Heightmap.Types of) { return context.chunkGenerator().getFirstOccupiedHeight(x, z, of, context.heightAccessor(), context.randomState()); }

    @Override public StructureType<?> type() { return TYPE.get(); }
}
