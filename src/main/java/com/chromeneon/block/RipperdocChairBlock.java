package com.chromeneon.block;

import com.chromeneon.entity.ChairSeat;
import com.chromeneon.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Two blocks long, like a bed. The foot half does the work; the head half just fills its space. */
public class RipperdocChairBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING; // points at the head end
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
    public static final BooleanProperty OCCUPIED = BlockStateProperties.OCCUPIED;
    private static final VoxelShape FOOT = Block.box(1, 0, 1, 15, 9, 15), HEAD = Block.box(1, 0, 1, 15, 16, 15);

    public RipperdocChairBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, BedPart.FOOT).setValue(OCCUPIED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, PART, OCCUPIED); }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(PART) == BedPart.FOOT ? FOOT : HEAD; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; } // GeckoLib draws it instead
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == BedPart.FOOT ? new RipperdocChairEntity(pos, state) : null;
    }

    /** Now and then, checks that an "occupied" chair really has someone in it, for example after a crash. */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlocks.RIPPERDOC_CHAIR_ENTITY.get(), (l, pos, s, chair) -> {
            if (l.getGameTime() % 40 == 0 && s.getValue(OCCUPIED) && !ChairSeat.isTaken((ServerLevel) l, pos)) ChairSeat.setOccupied(l, pos, false);
        });
    }

    private static Direction towardsOther(BlockState state) {
        return state.getValue(PART) == BedPart.FOOT ? state.getValue(FACING) : state.getValue(FACING).getOpposite();
    }

    public static BlockPos footOf(BlockState state, BlockPos pos) {
        return state.getValue(PART) == BedPart.FOOT ? pos : pos.relative(towardsOther(state));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockPos head = context.getClickedPos().relative(facing);
        Level level = context.getLevel();
        boolean room = level.getBlockState(head).canBeReplaced(context) && level.getWorldBorder().isWithinBounds(head);
        return room ? defaultBlockState().setValue(FACING, facing) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        level.setBlockAndUpdate(pos.relative(state.getValue(FACING)), state.setValue(PART, BedPart.HEAD));
    }

    /** If one half goes, the other half goes too. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
                                     BlockPos otherPos, BlockState other, RandomSource random) {
        if (side == towardsOther(state)) {
            return other.is(this) && other.getValue(PART) != state.getValue(PART)
                    ? state.setValue(OCCUPIED, other.getValue(OCCUPIED)) : Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, side, otherPos, other, random);
    }

    /** In creative, breaking the head half must not make the foot half drop a free chair. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && player.preventsBlockDrops() && state.getValue(PART) == BedPart.HEAD) {
            BlockPos foot = footOf(state, pos);
            BlockState other = level.getBlockState(foot);
            if (other.is(this) && other.getValue(PART) == BedPart.FOOT) {
                level.setBlock(foot, Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, foot, Block.getId(other));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sitter) {
            BlockPos foot = footOf(state, pos);
            BlockState seat = level.getBlockState(foot);
            if (!seat.is(this)) return InteractionResult.PASS;
            if (sitter.getVehicle() instanceof ChairSeat own && own.blockPosition().equals(foot)) ChairSeat.openScreen(sitter);
            else if (ChairSeat.isTaken(server, foot)) sitter.sendOverlayMessage(Component.translatable("block.chromeneon.ripperdoc_chair.taken"));
            else ChairSeat.sit(server, foot, seat, sitter);
        }
        return InteractionResult.SUCCESS;
    }
}
