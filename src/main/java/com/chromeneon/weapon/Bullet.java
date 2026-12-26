package com.chromeneon.weapon;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.network.DamageCounter;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/** One round in flight. It is a real thing in the world, so a Sandevistan slows it, a katana can turn it, and everyone sees the same one. */
public class Bullet extends Projectile {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ChromeNeon.id("bullet"));
    private static final EntityDataAccessor<Integer> GUN = SynchedEntityData.defineId(Bullet.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(Bullet.class, EntityDataSerializers.INT);
    /** The tier of the implant in the shooter's hands that helps this round, or 0. */
    private static final EntityDataAccessor<Integer> CHIP = SynchedEntityData.defineId(Bullet.class, EntityDataSerializers.INT);
    private static final int LIFE = 60;

    private float own = -1; // what a round of someone who isn't a player does, or -1
    private double travelled;
    private int bounces;
    /** On screen only: where it has been in the last few ticks, newest first, and whether it has hit something and waits for the server to take it away. */
    public final java.util.ArrayDeque<Vec3> past = new java.util.ArrayDeque<>();
    public boolean spent;
    public int gone;

    public Bullet(EntityType<? extends Bullet> type, Level level) { super(type, level); }

    Bullet(LivingEntity shooter, Gun gun, Vec3 way, LivingEntity target, Tier chip) {
        this(ModEntities.BULLET.get(), shooter.level());
        setOwner(shooter);
        entityData.set(GUN, gun.ordinal());
        entityData.set(TARGET, target == null ? -1 : target.getId());
        entityData.set(CHIP, chip == null ? 0 : chip.number());
        Vec3 from = shooter.getEyePosition();
        setPos(from.x, from.y - 0.05, from.z);
        fly(way.scale(gun.speed));
        yRotO = getYRot();
        xRotO = getXRot();
    }

    /** A round fired by a ganger, a drone or the cyberpsycho. It only looks like it came from this gun. */
    public Bullet(LivingEntity shooter, Gun look, Vec3 from, Vec3 way, float damage, float speed) {
        this(shooter, look, way, null, null);
        own = damage;
        setPos(from.x, from.y, from.z);
        fly(way.scale(speed));
        yRotO = getYRot();
        xRotO = getXRot();
    }

    private Tier shock;
    private boolean[] shocked;

    /** Fills this round with the charge of a Microgenerator. The rounds of one shot share a single shock. */
    Bullet charge(Tier shock, boolean[] shocked) {
        this.shock = shock;
        this.shocked = shocked;
        return this;
    }

    /** Crooks don't stop each other's rounds, so a group can fight side by side. */
    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(getOwner() instanceof com.chromeneon.mob.Fighter crook && target instanceof LivingEntity mob && !crook.hates(mob));
    }

    public Gun gun() { return Gun.values()[Math.clamp(entityData.get(GUN), 0, Gun.values().length - 1)]; }
    private Tier chip() { int tier = entityData.get(CHIP); return tier < 1 || tier > 5 ? null : Tier.values()[tier - 1]; }
    public double travelled() { return travelled; }

    private void fly(Vec3 way) {
        setDeltaMovement(way);
        setYRot((float) (Mth.atan2(way.x, way.z) * Mth.RAD_TO_DEG));
        setXRot((float) (Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    @Override
    public void tick() {
        super.tick();
        boolean server = !level().isClientSide();
        if (!server) {
            past.addFirst(position());
            if (past.size() > 6) past.removeLast();
        }
        if (spent) {
            gone++;
            return;
        }
        if (server && (tickCount > LIFE || travelled > gun().weakest * 1.5)) {
            discard();
            return;
        }
        if (entityData.get(TARGET) >= 0) steer();
        if (isInWater()) setDeltaMovement(getDeltaMovement().scale(0.7));
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        Vec3 from = position(), to = hit.getType() == HitResult.Type.MISS ? from.add(getDeltaMovement()) : hit.getLocation();
        if (hit instanceof EntityHitResult struck) to = struck.getEntity().getBoundingBox().inflate(0.1).clip(from, from.add(getDeltaMovement())).orElse(to);
        travelled += to.distanceTo(from);
        setPos(to);
        if (hit.getType() == HitResult.Type.MISS || hit instanceof BlockHitResult block && bounce(block)) return;
        if (!server) {
            // Katanas turn bullets, so wait and see what the server says about a player
            if (!(hit instanceof EntityHitResult struck && struck.getEntity() instanceof net.minecraft.world.entity.player.Player)) spent = true;
            return;
        }
        if (ForgeEventFactory.onProjectileImpact(this, hit)) return;
        hitTargetOrDeflectSelf(hit);
    }

    /** Turns towards the target a little every tick. If the target is gone, it flies on straight. */
    private void steer() {
        Entity target = level().getEntity(entityData.get(TARGET));
        if (!(target instanceof LivingEntity mob) || !mob.isAlive()) return;
        Vec3 now = getDeltaMovement(), want = SmartAim.middle(mob).subtract(position());
        double speed = now.length(), far = want.length();
        if (far < 0.01 || speed < 0.01) return;
        now = now.scale(1 / speed);
        want = want.scale(1 / far);
        double angle = Math.acos(Math.clamp(now.dot(want), -1, 1)), most = Math.toRadians(Gun.SMART_TURN + tickCount * 1.5);
        Vec3 way = angle <= most ? want : now.scale(Math.sin(angle - most)).add(want.scale(Math.sin(most))).normalize();
        fly(way.scale(speed));
    }

    /** Pistol rounds skip off a wall once if they hit it at a flat angle. A Ballistic Coprocessor makes that happen much more often, for shotguns too, and finds someone to bounce to. */
    private boolean bounce(BlockHitResult hit) {
        Tier chip = gun() == Gun.SMART_RIFLE ? null : chip();
        if (gun() != Gun.PISTOL && chip == null || bounces >= (chip == null ? 1 : Stats.bounces(chip)) || hit.isWorldBorderHit() || level().getBlockState(hit.getBlockPos()).isAir()) return false;
        Vec3 way = getDeltaMovement(), out = hit.getDirection().getUnitVec3();
        double into = -way.normalize().dot(out);
        if (into > Math.sin(Math.toRadians(chip == null ? 20 : Stats.bounceAngle(chip)))) return false; // too steep
        bounces++;
        way = way.add(out.scale(2 * into * way.length())).scale(0.85);
        LivingEntity next = chip == null ? null : nextTarget(way.normalize(), out);
        fly(next == null ? way : SmartAim.middle(next).subtract(position()).normalize().scale(way.length()));
        setPos(position().add(out.scale(0.02)));
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 5, 0.02, 0.02, 0.02, 0.15);
            server.playSound(null, getX(), getY(), getZ(), ModSounds.RICOCHET.get(), SoundSource.PLAYERS, 0.8F, 0.9F + random.nextFloat() * 0.3F);
            needsSync = true;
        }
        return true;
    }

    /** The enemy closest to where a bounced round is going, if there is one it can reach. */
    private LivingEntity nextTarget(Vec3 way, Vec3 out) {
        LivingEntity best = null;
        double least = 0.35; // about 70 degrees to each side
        for (LivingEntity mob : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(Stats.BOUNCE_SEEKS))) {
            if (mob == getOwner() || !mob.isAlive() || !SmartAim.isEnemy(mob)) continue;
            Vec3 to = SmartAim.middle(mob).subtract(position());
            double far = to.length(), straight = to.dot(way) / Math.max(0.01, far);
            if (far > Stats.BOUNCE_SEEKS || straight < least || to.dot(out) <= 0.05) continue;
            if (level().clip(new ClipContext(position().add(out.scale(0.05)), SmartAim.middle(mob), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
            least = straight;
            best = mob;
        }
        return best;
    }

    /** Called when a katana turns this round around. */
    void turned(LivingEntity by) {
        entityData.set(TARGET, -1);
        setOwner(by);
        fly(by.getLookAngle().scale(gun().speed));
        if (own >= 0) own *= 2; // it hits harder on the way back
        travelled = 0;
        needsSync = true;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!(level() instanceof ServerLevel server)) return;
        Entity target = hit.getEntity(), owner = getOwner();
        Gun gun = gun();
        boolean head = own < 0 && gun == Gun.PISTOL && target instanceof LivingEntity && target.getBbHeight() > 1 && getY() > target.getEyeY() - target.getBbHeight() * 0.1;
        var source = new DamageSource(server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE), this, owner);
        Tier chip = chip();
        float power = chip == null ? 1 : gun == Gun.SMART_RIFLE ? 1 + Stats.linkPower(chip) : bounces > 0 ? 1 + Stats.bouncePower(chip) : 1;
        DamageCounter.strong = head;
        boolean hurt = target.hurtServer(server, source, (own >= 0 ? own : gun.damageAt(travelled)) * power * (head ? Gun.HEADSHOT : 1));
        DamageCounter.strong = false;
        if (hurt && target instanceof LivingEntity mob) {
            Vec3 way = getDeltaMovement();
            float push = gun == Gun.SHOTGUN ? travelled < 6 ? 0.16F : 0.04F : gun == Gun.PISTOL ? 0.18F : 0.06F;
            mob.knockback(push, -way.x, -way.z, source, gun.damage);
            if (shock != null && !shocked[0] && owner instanceof ServerPlayer shooter) {
                shocked[0] = true;
                com.chromeneon.cyberware.Quiet.discharge(shooter, mob, shock);
            }
            server.sendParticles(ParticleTypes.CRIT, getX(), getY(), getZ(), 3, 0.05, 0.05, 0.05, 0.12);
            if (owner instanceof ServerPlayer shooter && head && mob instanceof net.minecraft.world.entity.monster.Enemy) com.chromeneon.mob.Jobs.did(shooter, com.chromeneon.mob.Job.Kind.HEADSHOTS, 1);
            if (owner instanceof ServerPlayer shooter) Network.hit(shooter, !mob.isAlive() ? 2 : head ? 1 : 0);
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!(level() instanceof ServerLevel server)) return;
        var state = server.getBlockState(hit.getBlockPos());
        Vec3 out = hit.getDirection().getUnitVec3().scale(0.05);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX() + out.x, getY() + out.y, getZ() + out.z, gun() == Gun.SHOTGUN ? 2 : 5, 0.04, 0.04, 0.04, 0.06);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX() + out.x, getY() + out.y, getZ() + out.z, gun() == Gun.SHOTGUN ? 1 : 3, 0.02, 0.02, 0.02, 0.1);
        if (gun() != Gun.SHOTGUN || random.nextInt(3) == 0) server.playSound(null, getX(), getY(), getZ(), ModSounds.BULLET_HIT.get(), SoundSource.PLAYERS, 0.6F, 0.85F + random.nextFloat() * 0.3F);
        discard();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(GUN, 0).define(TARGET, -1).define(CHIP, 0); }
    @Override protected void readAdditionalSaveData(ValueInput in) { super.readAdditionalSaveData(in); }
    @Override protected void addAdditionalSaveData(ValueOutput out) { super.addAdditionalSaveData(out); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isIgnoringBlockTriggers() { return true; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 128 * 128; }
}
