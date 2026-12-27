package com.chromeneon.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A thick pipe with a collar at each end. */
public class PipeBlock extends RotatedPillarBlock {
    private static final VoxelShape X = box(0, 4, 4, 16, 12, 12), Y = box(4, 0, 4, 12, 16, 12), Z = box(4, 4, 0, 12, 12, 16);

    public PipeBlock(Properties properties) { super(properties); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) { case X -> X; case Y -> Y; case Z -> Z; };
    }
}
