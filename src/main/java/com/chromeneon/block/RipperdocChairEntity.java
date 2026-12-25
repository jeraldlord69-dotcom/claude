package com.chromeneon.block;

import com.chromeneon.registry.ModBlocks;
import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Runs the chair's animations: arms folded away when empty, lowered and working when someone sits down. */
public class RipperdocChairEntity extends BlockEntity implements GeoBlockEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation OPERATE = RawAnimation.begin().thenPlay("lower").thenLoop("operate");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public RipperdocChairEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RIPPERDOC_CHAIR_ENTITY.get(), pos, state);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(2, 2, 2); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RipperdocChairEntity>("main", 12, state ->
                state.setAndContinue(getBlockState().getValue(RipperdocChairBlock.OCCUPIED) ? OPERATE : IDLE)));
    }
}
