package com.chromeneon.entity;

import com.chromeneon.ChromeNeon;
import com.chromeneon.registry.ModData;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The motorbike. Like a boat, it is steered on the rider's own computer, so it never feels late, and the server and everyone else follow.
 * The server looks after the battery, the boost and whoever gets hit.
 */
public class Bike extends VehicleEntity {
    public static final float SCALE = 2.15F; // how much bigger than its item it is in the world
    public static final int PAINTS = 6, FULL = 1000;
    /** Blocks for a full battery. */
    public static final double RANGE = 3000;
    private static final DyeColor[] DYES = {DyeColor.CYAN, DyeColor.MAGENTA, DyeColor.YELLOW, DyeColor.ORANGE, DyeColor.LIME, DyeColor.PURPLE};
    /** The light of each colour. */
    public static final int[] LIGHT = {0x2EE6DA, 0xFF4696, 0xFFD646, 0xFF963C, 0x5AFF8C, 0xB074FF};
    public static final TagKey<Block> GOOD_ROADS = TagKey.create(Registries.BLOCK, ChromeNeon.id("good_roads")), BAD_ROADS = TagKey.create(Registries.BLOCK, ChromeNeon.id("bad_roads"));
    private static final EntityDataAccessor<Integer> PAINT = SynchedEntityData.defineId(Bike.class, EntityDataSerializers.INT), CHARGE = SynchedEntityData.defineId(Bike.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BOOST = SynchedEntityData.defineId(Bike.class, EntityDataSerializers.BOOLEAN);

    /** The keys of the player on this computer, and a call for every bike that shows up. Filled in by ClientSetup. */
    public static Supplier<Input> keys = () -> Input.EMPTY;
    public static Consumer<Bike> onClientStart = bike -> {};

    private float speed, steer, turned; // blocks a tick, the handlebars from -1 to 1, and how far it turned this tick
    private double used; // battery that isn't taken off yet
    private Vec3 last; // where the server saw it a tick ago
    // Only for how it looks: each with its value a tick ago
    public float spin, spinO, lean, leanO, bars, barsO, tilt, tiltO;
    private float moved;

    public Bike(EntityType<? extends Bike> type, Level level) { super(type, level); }

    // ---- What it is ------------------------------------------------------------------------------------------------

    public int paint() { return Math.floorMod(entityData.get(PAINT), PAINTS); }
    public void paint(int colour) { entityData.set(PAINT, colour); }
    public int charge() { return entityData.get(CHARGE); }
    public void charge(int left) { entityData.set(CHARGE, Math.clamp(left, 0, FULL)); }
    public boolean boosting() { return entityData.get(BOOST); }
    /** How fast it goes right now, in blocks a tick, as everyone can see it. */
    public float pace() { return moved; }
    /** Whether it goes through a bend at speed. */
    public boolean drifting() { return Math.abs(speed) > 0.3F && Math.abs(turned) > 2.5F; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(PAINT, 0).define(CHARGE, FULL).define(BOOST, false);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        out.putInt("paint", paint());
        out.putInt("charge", charge());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        paint(in.getIntOr("paint", 0));
        charge(in.getIntOr("charge", FULL));
    }

    @Override protected Item getDropItem() { return ModItems.BIKES.get(paint()).get(); }

    /** The bike as an item. It remembers how full the battery is. */
    public ItemStack asItem() {
        ItemStack stack = new ItemStack(getDropItem());
        stack.set(ModData.CHARGE.get(), charge());
        return stack;
    }

    @Override public ItemStack getPickResult() { return asItem(); }

    @Override
    protected void destroy(ServerLevel level, DamageSource source) {
        level.playSound(null, getX(), getY(), getZ(), ModSounds.BIKE_HIT.get(), SoundSource.PLAYERS, 0.8F, 0.7F);
        ItemStack stack = asItem();
        if (hasCustomName()) stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, getCustomName());
        kill(level);
        if (level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.ENTITY_DROPS)) spawnAtLocation(level, stack);
    }

    // ---- Getting on and off ----------------------------------------------------------------------------------------

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 at) {
        InteractionResult before = super.interact(player, hand, at);
        if (before != InteractionResult.PASS) return before;
        ItemStack held = player.getItemInHand(hand);
        int more = held.is(Items.REDSTONE) ? FULL / 10 : held.is(Items.REDSTONE_BLOCK) ? FULL * 9 / 10 : 0;
        if (more > 0) {
            if (charge() >= FULL) return InteractionResult.PASS;
            if (level() instanceof ServerLevel level) {
                charge(charge() + more);
                held.consume(1, player);
                level.playSound(null, getX(), getY(), getZ(), ModSounds.BIKE_CHARGE.get(), SoundSource.PLAYERS, 0.7F, 0.9F + 0.3F * charge() / FULL);
                player.sendOverlayMessage(Component.translatable("entity.chromeneon.bike.charge", charge() * 100 / FULL).withColor(0x2EE6DA));
            }
            return InteractionResult.SUCCESS;
        }
        for (int i = 0; i < DYES.length; i++) if (held.is(Items.DYE.pick(DYES[i]))) {
            if (paint() == i) return InteractionResult.PASS;
            if (!level().isClientSide()) {
                paint(i);
                held.consume(1, player);
                level().playSound(null, getX(), getY(), getZ(), net.minecraft.sounds.SoundEvents.DYE_USE, SoundSource.PLAYERS, 1, 1);
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() || !canAddPassenger(player)) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (!player.startRiding(this)) return InteractionResult.PASS;
        if (getFirstPassenger() == player) level().playSound(null, getX(), getY(), getZ(), ModSounds.BIKE_START.get(), SoundSource.PLAYERS, 0.8F, 1);
        return InteractionResult.SUCCESS;
    }

    @Override protected boolean canAddPassenger(Entity passenger) { return passenger instanceof Player && getPassengers().size() < 2 && !isInWaterDeep(); }
    @Override public LivingEntity getControllingPassenger() { return getFirstPassenger() instanceof Player player ? player : null; }
    private boolean isInWaterDeep() { return getFluidHeight(net.minecraft.tags.FluidTags.WATER) > 0.8; }

    /** Beside it, on whichever side there is room. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        for (float side : new float[] {-90, 90, 180, 0}) {
            Vec3 away = getCollisionHorizontalEscapeVector(getBbWidth() + 0.3, passenger.getBbWidth(), getYRot() + side);
            net.minecraft.core.BlockPos.MutableBlockPos spot = net.minecraft.core.BlockPos.containing(getX() + away.x, getY() + 0.6, getZ() + away.z).mutable();
            for (int down = 0; down < 3; down++, spot.move(0, -1, 0)) {
                double floor = level().getBlockFloorHeight(spot);
                if (!DismountHelper.isBlockFloorValid(floor)) continue;
                Vec3 to = new Vec3(getX() + away.x, spot.getY() + floor, getZ() + away.z);
                for (var pose : passenger.getDismountPoses()) if (DismountHelper.canDismountTo(level(), to, passenger, pose)) {
                    passenger.setPose(pose);
                    return to;
                }
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    /** Riders turn along with the bike, and can look around freely, but not backwards. */
    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        if (!(passenger instanceof LivingEntity rider)) return;
        if (rider.isLocalInstanceAuthoritative()) {
            rider.setYRot(rider.getYRot() + turned);
            rider.setYHeadRot(rider.getYHeadRot() + turned);
        }
        keepAhead(rider);
    }

    private void keepAhead(Entity rider) {
        rider.setYBodyRot(getYRot());
        float off = Mth.wrapDegrees(rider.getYRot() - getYRot()), ok = Math.clamp(off, -110, 110);
        rider.yRotO += ok - off;
        rider.setYRot(rider.getYRot() + ok - off);
        rider.setYHeadRot(rider.getYRot());
    }

    @Override public void onPassengerTurned(Entity passenger) { keepAhead(passenger); }

    // ---- Riding ----------------------------------------------------------------------------------------------------

    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this, 3); }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return true; }
    @Override public float maxUpStep() { return 1.05F; }
    @Override protected double getDefaultGravity() { return 0.07; }

    /** On screen only: where it was a tick ago, and which way it looked. */
    private Vec3 seen;
    private float seenYaw;

    @Override
    public void tick() {
        if (getHurtTime() > 0) setHurtTime(getHurtTime() - 1);
        if (getDamage() > 0) setDamage(getDamage() - 1);
        if (firstTick && level().isClientSide()) onClientStart.accept(this);
        Vec3 from = position();
        super.tick();
        turned = 0;
        if (isLocalInstanceAuthoritative()) {
            if (level().isClientSide()) ride(keys.get());
            else ride(Input.EMPTY);
            move(MoverType.SELF, getDeltaMovement());
            bump(from);
        } else {
            setDeltaMovement(Vec3.ZERO);
            speed = 0;
        }
        applyEffectsFromBlocks();
        if (level() instanceof ServerLevel level) look(level);
        else {
            // Someone else's bike has already been moved along before this, so look at where it was a tick ago
            Vec3 way = seen == null || position().distanceToSqr(seen) > 25 ? Vec3.ZERO : position().subtract(seen);
            show(way, Mth.wrapDegrees(getYRot() - seenYaw));
            seen = position();
            seenYaw = getYRot();
        }
    }

    private void ride(Input keys) {
        BlockState under = level().getBlockState(getBlockPosBelowThatAffectsMyMovement());
        boolean ground = onGround(), wet = isInWater(), power = charge() > 0;
        float top = under.is(GOOD_ROADS) ? 0.80F : under.is(BAD_ROADS) ? 0.42F : 0.60F;
        if (!power) top = 0.16F;
        else if (boosting() && !wet) top *= 1.4F;
        if (wet) top = 0.10F;
        boolean rider = getControllingPassenger() != null;
        if (rider && keys.forward() && !keys.backward()) speed += (top - speed) * (speed > top ? 0.04F : boosting() ? 0.075F : 0.05F) * (ground || wet ? 1 : 0.2F);
        else if (rider && keys.backward()) speed = speed > 0.02F ? Math.max(0, speed - (ground ? 0.045F : 0.005F)) : speed + (-0.16F - speed) * 0.12F;
        else speed *= rider ? ground ? 0.975F : 0.995F : 0.88F;
        if (wet && speed > top) speed *= 0.85F;
        if (Math.abs(speed) < 0.003F) speed = 0;
        float want = rider ? (keys.right() ? 1 : 0) - (keys.left() ? 1 : 0) : 0;
        steer += (want - steer) * 0.22F;
        float quick = Math.min(1, Math.abs(speed) / 0.14F) * (1 - 0.52F * Math.min(1, Math.abs(speed) / 0.85F));
        turned = steer * 6.2F * quick * Math.signum(speed) * (ground || wet ? 1 : 0.35F);
        setYRot(getYRot() + turned);
        // It slides a little in fast turns, and a lot on ice
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(speed), now = getDeltaMovement();
        float slippery = under.getBlock().getFriction(), grip = !ground ? 0.06F : slippery > 0.8F ? 0.07F : 0.42F;
        double down = wet ? Math.max(now.y * 0.8 - 0.02, -0.08) : now.y * 0.98 - getDefaultGravity();
        setDeltaMovement(Mth.lerp(grip, now.x, ahead.x), down, Mth.lerp(grip, now.z, ahead.z));
    }

    /** What is left of the speed after running into something. */
    private void bump(Vec3 from) {
        if (!horizontalCollision) return;
        Vec3 gone = position().subtract(from);
        float real = (float) gone.dot(Vec3.directionFromRotation(0, getYRot())), lost = Math.abs(speed) - Math.abs(real);
        if (lost > 0.28F && level().isClientSide()) level().playLocalSound(getX(), getY(), getZ(), ModSounds.BIKE_HIT.get(), SoundSource.PLAYERS, Math.min(1, lost), 1, false);
        if (lost > 0.05F) speed = real * 0.7F;
        setDeltaMovement(gone.x, getDeltaMovement().y, gone.z);
    }

    /** The server's part: battery, boost and hitting things. */
    private void look(ServerLevel level) {
        Vec3 way = last == null ? Vec3.ZERO : position().subtract(last);
        last = position();
        double far = way.horizontalDistance();
        if (far > 4) far = 0; // it was moved, not ridden
        moved = (float) far;
        boolean fast = getFirstPassenger() instanceof ServerPlayer rider && rider.getLastClientInput().jump() && rider.getLastClientInput().forward() && charge() > 0;
        if (fast != boosting()) {
            entityData.set(BOOST, fast);
            if (fast) level.playSound(null, getX(), getY(), getZ(), ModSounds.BIKE_BOOST.get(), SoundSource.PLAYERS, 0.8F, 1);
        }
        boolean free = getFirstPassenger() instanceof Player player && player.hasInfiniteMaterials();
        if (isVehicle() && !free) used += far * FULL / RANGE * (fast ? 3 : 1);
        if (used >= 1) {
            int before = charge();
            charge(before - (int) used);
            used -= (int) used;
            if (before > FULL / 10 && charge() <= FULL / 10 && getFirstPassenger() instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("entity.chromeneon.bike.low").withColor(0xFFA23A));
            if (before > 0 && charge() == 0 && getFirstPassenger() instanceof ServerPlayer player) player.sendOverlayMessage(Component.translatable("entity.chromeneon.bike.empty").withColor(0xFF4D5E));
        }
        if (far > 0.34) ram(level, way, far);
    }

    /** Whoever stands in the way is thrown aside. Never a player who rides along, or one you may not fight. */
    private void ram(ServerLevel level, Vec3 way, double far) {
        for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(way).inflate(0.35, 0, 0.35))) {
            if (hasPassenger(hit) || !hit.isAlive() || hit.isSpectator() || hit.isPassenger() || hit.damageCooldownTime > 10) continue;
            LivingEntity rider = getControllingPassenger();
            if (hit instanceof Player other && (!(rider instanceof Player me) || !me.canHarmPlayer(other))) continue;
            if (rider != null && hit.isAlliedTo(rider)) continue;
            DamageSource source = rider instanceof Player player ? damageSources().playerAttack(player) : damageSources().flyIntoWall();
            if (!hit.hurtServer(level, source, (float) Math.min(12, (far - 0.2) * 14) * (rider instanceof Player me && com.chromeneon.cyberware.Skills.has(me, com.chromeneon.cyberware.Perk.FURY_ROAD) ? 1.5F : 1))) continue;
            hit.push(way.x * 0.9, 0.28, way.z * 0.9);
            hit.needsSync = true;
            level.playSound(null, hit.getX(), hit.getY(), hit.getZ(), ModSounds.BIKE_HIT.get(), SoundSource.PLAYERS, 0.8F, 1.1F);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return super.hurtServer(level, source, getControllingPassenger() instanceof Player rider && com.chromeneon.cyberware.Skills.has(rider, com.chromeneon.cyberware.Perk.GEARHEAD) ? amount * 0.67F : amount);
    }

    @Override public boolean causeFallDamage(double far, float how, DamageSource source) { return super.causeFallDamage(Math.max(0, far - 4), how * 0.5F, source); } // springs
    @Override public boolean canCollideWith(Entity other) { return other.canBeCollidedWith(this) && !isPassengerOfSameVehicle(other); }

    // ---- How it looks ----------------------------------------------------------------------------------------------

    private void show(Vec3 way, float turn) {
        spinO = spin;
        leanO = lean;
        barsO = bars;
        tiltO = tilt;
        float ahead = (float) way.dot(Vec3.directionFromRotation(0, getYRot()));
        moved += ((float) way.horizontalDistance() - moved) * 0.5F;
        spin += ahead / (3.3F * SCALE / 16);
        lean += (Math.clamp(turn * Math.abs(ahead) * 9, -21, 21) - lean) * 0.24F;
        bars += (Math.clamp(turn * (Math.abs(ahead) < 0.05F ? 9 : 5), -26, 26) - bars) * 0.35F;
        float slope = way.horizontalDistance() < 0.03 ? 0 : (float) (Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG);
        tilt += (Math.clamp(slope, -32, 32) - (boosting() && isVehicle() && moved < 0.55F ? -9 : 0) - tilt) * 0.2F; // the nose comes up when a boost begins
    }
}
