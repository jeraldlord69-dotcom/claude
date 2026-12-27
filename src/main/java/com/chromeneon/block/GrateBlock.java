package com.chromeneon.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A see-through floor or wall of steel. Sides that touch another grate aren't drawn. */
public class GrateBlock extends Block {
    public GrateBlock(Properties properties) { super(properties); }

    @Override protected boolean skipRendering(BlockState state, BlockState other, Direction side) { return other.is(this) || super.skipRendering(state, other, side); }
    @Override protected boolean propagatesSkylightDown(BlockState state) { return true; }
}
