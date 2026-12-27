package com.chromeneon.block;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Asphalt with a yellow line. The line goes the way you look. */
public class RoadLineBlock extends RotatedPillarBlock {
    public RoadLineBlock(Properties properties) { super(properties); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis()); }
}
