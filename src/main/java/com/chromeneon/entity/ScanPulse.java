package com.chromeneon.entity;

import com.chromeneon.registry.ModEntities;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The scan wave. It has no body and touches nothing: it only marks where and when a scan started,
 * and ScanPulseRenderer draws the light. It removes itself after LIFE ticks.
 */
public class ScanPulse extends Entity {
    public static final int RANGE = 12;
    public static final int CHARGE = 4;   // ticks before the wave leaves the player
    public static final int TRAVEL = 20;  // ticks the wave takes to reach RANGE
    public static final int LIFE = 64;
    private static final int MAX_TARGETS = 24;
    private static final EntityDataAccessor<Integer> OWNER =
            SynchedEntityData.defineId(ScanPulse.class, EntityDataSerializers.INT);

    /** Set by the client when the game starts. Stays empty on a dedicated server. */
    public static Consumer<ScanPulse> onClientStart = pulse -> {};
    public static Consumer<ScanPulse> onClientTick = pulse -> {};

    /** One glowing square of ground, relative to the pulse. */
    public record Tile(float x, float y, float z, float distance, float seed) {}
    /** One marked mob, and how far away it was when the scan started. */
    public record Target(LivingEntity mob, float distance) {}

    public final List<Tile> tiles = new ArrayList<>();
    public final List<Target> targets = new ArrayList<>();

    public ScanPulse(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void spawn(ServerLevel level, Entity owner) {
        ScanPulse pulse = new ScanPulse(ModEntities.SCAN_PULSE.get(), level);
        pulse.setPos(owner.getX(), owner.getY(), owner.getZ());
        pulse.entityData.set(OWNER, owner.getId());
        level.addFreshEntity(pulse);
    }

    public int ownerId() {
        return entityData.get(OWNER);
    }

    /** How far the wave has travelled after this many ticks. Starts fast and eases to a stop. */
    public static float radius(float age) {
        float t = Math.clamp((age - CHARGE) / TRAVEL, 0, 1);
        return RANGE * (1 - (1 - t) * (1 - t));
    }

    /** The tick at which the wave reaches this distance. */
    public static float arrival(float distance) {
        float left = Math.clamp(1 - distance / RANGE, 0, 1);
        return CHARGE + TRAVEL * (1 - Mth.sqrt(left));
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            if (tickCount <= 1 && tiles.isEmpty()) {
                findGround();
                findTargets();
                onClientStart.accept(this);
            }
            onClientTick.accept(this);
        }
        if (tickCount >= LIFE) discard();
    }

    private void findTargets() {
        for (LivingEntity mob : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RANGE),
                e -> e instanceof Enemy && e.isAlive())) {
            targets.add(new Target(mob, (float) Math.min(RANGE, mob.position().distanceTo(position()))));
        }
        targets.sort(Comparator.comparingDouble(Target::distance));
        if (targets.size() > MAX_TARGETS) targets.subList(MAX_TARGETS, targets.size()).clear();
    }

    /** Finds the floor in each column around the player, so the light follows hills, stairs and caves. */
    private void findGround() {
        BlockPos centre = blockPosition();
        for (int dx = -RANGE; dx <= RANGE; dx++) {
            for (int dz = -RANGE; dz <= RANGE; dz++) {
                double x = centre.getX() + dx + 0.5 - getX();
                double z = centre.getZ() + dz + 0.5 - getZ();
                double distance = Math.sqrt(x * x + z * z);
                if (distance > RANGE) continue;
                Double top = groundHeight(centre.offset(dx, 0, dz));
                if (top == null) continue;
                float seed = Mth.frac(Mth.sin(dx * 12.9898F + dz * 78.233F) * 43758.547F);
                tiles.add(new Tile((float) x, (float) (top - getY()), (float) z, (float) distance, seed));
            }
        }
    }

    private Double groundHeight(BlockPos start) {
        var pos = start.mutable();
        if (isOpen(pos)) {
            for (int i = 0; i < 7; i++) {
                pos.move(0, -1, 0);
                if (!isOpen(pos)) return top(pos);
            }
            return null;
        }
        for (int i = 0; i < 5; i++) {
            double top = top(pos);
            pos.move(0, 1, 0);
            if (isOpen(pos)) return top;
        }
        return null;
    }

    private boolean isOpen(BlockPos pos) {
        return level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()
                && level().getFluidState(pos).isEmpty();
    }

    private double top(BlockPos pos) {
        var shape = level().getBlockState(pos).getCollisionShape(level(), pos);
        return pos.getY() + (shape.isEmpty() ? 0.9 : shape.max(net.minecraft.core.Direction.Axis.Y));
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(OWNER, -1); }
    @Override protected void readAdditionalSaveData(ValueInput in) {}
    @Override protected void addAdditionalSaveData(ValueOutput out) {}
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isIgnoringBlockTriggers() { return true; }
}
