package com.chromeneon.block;

import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Takes an emerald and gives you something to eat. You don't get to choose. */
public class SnackMachineBlock extends HorizontalDirectionalBlock {
    public SnackMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }

    @Override
    protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!held.is(Items.EMERALD)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        held.consume(1, player);
        give(state, level, pos, player);
        return InteractionResult.SUCCESS;
    }

    private static void give(BlockState state, Level level, BlockPos pos, Player player) {
        if (player instanceof net.minecraft.server.level.ServerPlayer someone) com.chromeneon.cyberware.Cyberware.giveGoal(someone, "snack", "bought");
        var random = level.getRandom();
        ItemStack out = switch (random.nextInt(12)) {
            case 0, 1, 2 -> new ItemStack(ModItems.NOODLE_CUP.get(), 2);
            case 3, 4, 5 -> new ItemStack(ModItems.VOLT_COLA.get(), 2);
            case 6, 7 -> new ItemStack(ModItems.STREET_BURGER.get(), 2);
            case 8, 9 -> new ItemStack(ModItems.STREET_SKEWER.get(), 3);
            case 10 -> new ItemStack(ModItems.SUPPLIES.get(com.chromeneon.item.SupplyItem.Kind.FIRST_AID).get());
            default -> new ItemStack(ModItems.NEUROBLOCKER.get());
        };
        Block.popResourceFromFace(level, pos, state.getValue(FACING), out);
        level.playSound(null, pos, ModSounds.MAG_OUT.get(), SoundSource.BLOCKS, 0.7F, 0.8F);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof net.minecraft.server.level.ServerPlayer someone && com.chromeneon.cyberware.Cyberware.of(someone).guest.snack(someone)) give(state, level, pos, player);
        else player.sendOverlayMessage(Component.translatable("block.chromeneon.snack_machine.price").withColor(0x2EE6DA));
        return InteractionResult.SUCCESS;
    }
}
