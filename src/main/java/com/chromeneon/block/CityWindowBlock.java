package com.chromeneon.block;

import com.chromeneon.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A window somebody lives behind. Right click to switch the light on or off. */
public class CityWindowBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public CityWindowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LIT); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.mayBuild()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, state.cycle(LIT));
            level.playSound(null, pos, ModSounds.UI_CLICK.get(), SoundSource.BLOCKS, 0.4F, state.getValue(LIT) ? 0.8F : 1.1F);
        }
        return InteractionResult.SUCCESS;
    }
}
