package com.chromeneon.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;

/** Finds somewhere to stand near a place, on the surface and in caves alike. */
public final class Spots {
    public static BlockPos near(ServerLevel level, BlockPos middle, int least, int most, EntityType<?> type) {
        var random = level.getRandom();
        for (int attempt = 0; attempt < 60; attempt++) {
            double turn = random.nextFloat() * Math.PI * 2, far = least + random.nextFloat() * (most - least);
            BlockPos column = middle.offset((int) Math.round(Math.cos(turn) * far), 0, (int) Math.round(Math.sin(turn) * far));
            if (!level.hasChunkAt(column)) continue;
            // Tries heights close to yours first, then further up and down
            for (int step = 0; step < 24; step++) {
                BlockPos at = column.above((step % 2 == 0 ? 1 : -1) * ((step + 1) / 2));
                var below = level.getBlockState(at.below());
                if (!below.isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP) || !level.getFluidState(at).isEmpty()) continue;
                if (level.noCollision(type.getSpawnAABB(at.getX() + 0.5, at.getY(), at.getZ() + 0.5))) return at;
            }
        }
        return null;
    }

    private Spots() {}
}
