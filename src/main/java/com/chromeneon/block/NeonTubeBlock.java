package com.chromeneon.block;

import com.chromeneon.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A glowing tube along any side of a block. FACING is where it looks. ACROSS is false for upright on a wall, or north to south on a floor or ceiling.
 * It goes the way you look, and a right click turns it.
 */
public class NeonTubeBlock extends DirectionalBlock {
    public static final BooleanProperty ACROSS = BooleanProperty.create("across");

    public NeonTubeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACROSS, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, ACROSS); }

    /** Which way the tube runs. */
    public static Direction.Axis along(BlockState state) {
        Direction.Axis out = state.getValue(FACING).getAxis();
        boolean across = state.getValue(ACROSS);
        if (out == Direction.Axis.Y) return across ? Direction.Axis.X : Direction.Axis.Z;
        return !across ? Direction.Axis.Y : out == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double[] low = {6, 6, 6}, high = {10, 10, 10};
        int run = along(state).ordinal(), out = state.getValue(FACING).getAxis().ordinal();
        low[run] = 0;
        high[run] = 16;
        boolean up = state.getValue(FACING).getAxisDirection() == Direction.AxisDirection.POSITIVE;
        low[out] = up ? 0 : 13;
        high[out] = up ? 3 : 16;
        return box(low[0], low[1], low[2], high[0], high[1], high[2]);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        boolean across = face.getAxis() == Direction.Axis.Y ? context.getHorizontalDirection().getAxis() == Direction.Axis.X : context.isSecondaryUseActive();
        return defaultBlockState().setValue(FACING, face).setValue(ACROSS, across);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, state.cycle(ACROSS));
            level.playSound(null, pos, ModSounds.UI_CLICK.get(), SoundSource.BLOCKS, 0.4F, 1.4F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation turn) {
        Direction now = turn.rotate(state.getValue(FACING));
        boolean quarter = turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90;
        return state.setValue(FACING, now).setValue(ACROSS, now.getAxis() == Direction.Axis.Y && quarter != state.getValue(ACROSS) || now.getAxis() != Direction.Axis.Y && state.getValue(ACROSS));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.setValue(FACING, mirror.mirror(state.getValue(FACING))); }
}
