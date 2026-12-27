package com.chromeneon.block;

import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The game keeps the constructor of its own stairs to itself. */
public class CityStairs extends StairBlock {
    public CityStairs(BlockState full, Properties properties) { super(full, properties); }
}
