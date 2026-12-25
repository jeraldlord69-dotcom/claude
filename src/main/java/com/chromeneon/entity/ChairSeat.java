package com.chromeneon.entity;

import com.chromeneon.block.RipperdocChairBlock;
import com.chromeneon.menu.ChairMenu;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An invisible seat that holds a player in the Ripperdoc Chair. It removes itself when they stand up. */
public class ChairSeat extends Entity {
    private static final int SCREEN_DELAY = 36; // lets the arms swing down before the screen opens

    /** True for someone who just sat down. Stays false when a player rejoins the game already seated. */
    private boolean justSatDown;

    public ChairSeat(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static boolean isTaken(ServerLevel level, BlockPos foot) {
        return !level.getEntitiesOfClass(ChairSeat.class, new AABB(foot), Entity::isVehicle).isEmpty();
    }

    public static void sit(ServerLevel level, BlockPos foot, BlockState state, ServerPlayer player) {
        Direction head = state.getValue(RipperdocChairBlock.FACING);
        ChairSeat seat = new ChairSeat(ModEntities.CHAIR_SEAT.get(), level);
        seat.setPos(foot.getX() + 0.5 + head.getStepX() * 0.43, foot.getY() + 0.62, foot.getZ() + 0.5 + head.getStepZ() * 0.43);
        seat.justSatDown = true;
        level.addFreshEntity(seat);
        if (!player.startRiding(seat)) {
            seat.discard();
            return;
        }
        player.forceSetRotation(head.getOpposite().toYRot(), false, 0, false);
        setOccupied(level, foot, true);
        level.playSound(null, foot, ModSounds.CHAIR_SIT.get(), SoundSource.BLOCKS, 0.8F, 1);
    }

    public static void openScreen(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new ChairMenu(id),
                net.minecraft.network.chat.Component.translatable("block.chromeneon.ripperdoc_chair")));
    }

    public static void setOccupied(Level level, BlockPos foot, boolean occupied) {
        BlockState state = level.getBlockState(foot);
        if (state.getBlock() instanceof RipperdocChairBlock) level.setBlockAndUpdate(foot, state.setValue(RipperdocChairBlock.OCCUPIED, occupied));
    }

    @Override
    public void tick() {
        if (level().isClientSide()) return;
        boolean chairHere = level().getBlockState(blockPosition()).getBlock() instanceof RipperdocChairBlock;
        if (!isVehicle() || !chairHere) {
            ejectPassengers();
            if (chairHere) setOccupied(level(), blockPosition(), false);
            discard();
            return;
        }
        BlockState chair = level().getBlockState(blockPosition());
        if (!chair.getValue(RipperdocChairBlock.OCCUPIED)) setOccupied(level(), blockPosition(), true);
        if (justSatDown && tickCount == SCREEN_DELAY && getFirstPassenger() instanceof ServerPlayer player && player.containerMenu == player.inventoryMenu) {
            openScreen(player);
        }
    }

    /** Steps you off at the foot of the chair, or beside it if that is blocked. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockState state = level().getBlockState(blockPosition());
        if (state.getBlock() instanceof RipperdocChairBlock) {
            Direction out = state.getValue(RipperdocChairBlock.FACING).getOpposite();
            for (Direction way : new Direction[] {out, out.getClockWise(), out.getCounterClockWise()}) {
                for (int drop = 0; drop <= 1; drop++) {
                    Vec3 spot = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), blockPosition().relative(way).below(drop), false);
                    if (spot != null) return spot;
                }
            }
        }
        return new Vec3(getX(), blockPosition().getY() + 1, getZ());
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
    @Override protected void readAdditionalSaveData(ValueInput in) {}
    @Override protected void addAdditionalSaveData(ValueOutput out) {}
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isIgnoringBlockTriggers() { return true; }
}
