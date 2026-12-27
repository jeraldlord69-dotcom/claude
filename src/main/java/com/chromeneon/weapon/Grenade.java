package com.chromeneon.weapon;

import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Deck;
import com.chromeneon.cyberware.Quiet;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.mob.Fighter;
import com.chromeneon.mob.SecurityDrone;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A thrown grenade. It bounces until its time is up, except the fire one, which breaks at once, and the seeker, which flies to the closest enemy.
 * None of them breaks blocks, and none hurts whoever threw it. The numbers are in Kind.
 */
public class Grenade extends Projectile implements ItemSupplier {
    public enum Kind {
        /** Ticks until it goes off, how far it reaches, how much it hurts in the middle, and how long what it leaves behind stays. */
        FRAG(32, 4.5F, 16, 0), FLASH(26, 8, 0, 0), EMP(26, 6, 10, 0), FIRE(60, 3, 5, 120), SMOKE(20, 4, 0, 200), SEEKER(90, 3, 14, 0);

        public final int fuse, stays;
        public final float reach, damage;

        Kind(int fuse, float reach, float damage, int stays) {
            this.fuse = fuse;
            this.reach = reach;
            this.damage = damage;
            this.stays = stays;
        }

        public String id() { return name().toLowerCase(Locale.ROOT) + "_grenade"; }
        public Component title() { return Component.translatable("item.chromeneon." + id()); }
    }

    public static final int STUN = 80, SHUT_DRONE = 100, SHUT = 60;
    private static final float BURN = 2, PUSH = 0.75F, SEEK = 24;
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Grenade.class, EntityDataSerializers.INT), OPEN = SynchedEntityData.defineId(Grenade.class, EntityDataSerializers.INT);
    /** Clouds of smoke in all worlds, on the server. */
    private static final List<Grenade> CLOUDS = new CopyOnWriteArrayList<>();

    private int age;
    private boolean resting;
    private int clouded; // for how long this computer has shown its fire or smoke
    private LivingEntity prey;
    private ItemStack shown = ItemStack.EMPTY;

    public Grenade(EntityType<? extends Grenade> type, Level level) { super(type, level); }

    public static Grenade toss(LivingEntity by, Kind kind, Vec3 from, Vec3 speed) {
        Grenade grenade = new Grenade(ModEntities.GRENADE.get(), by.level());
        grenade.setOwner(by);
        grenade.entityData.set(KIND, kind.ordinal());
        grenade.setPos(from.x, from.y, from.z);
        grenade.setDeltaMovement(speed);
        by.level().addFreshEntity(grenade);
        return grenade;
    }

    public Kind kind() { return Kind.values()[Math.clamp(entityData.get(KIND), 0, Kind.values().length - 1)]; }
    /** How long its fire or smoke stays, or 0 while it is still closed. */
    public int open() { return entityData.get(OPEN); }
    public boolean resting() { return resting; }

    @Override
    public ItemStack getItem() {
        if (shown.isEmpty()) shown = new ItemStack(ModItems.GRENADES.get(kind()).get());
        return shown;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && target != getOwner() && !(getOwner() instanceof Fighter crook && target instanceof LivingEntity mob && !crook.hates(mob));
    }

    @Override
    public void tick() {
        super.tick();
        age++;
        if (open() > 0) {
            if (level() instanceof ServerLevel server) burn(server);
            else cloud();
            return;
        }
        Kind kind = kind();
        if (level() instanceof ServerLevel server) {
            if (age >= kind.fuse || isInLava()) {
                goOff(server);
                return;
            }
            if (kind == Kind.SEEKER && age > 9 && seek(server)) return;
        } else if (kind == Kind.SEEKER && age > 9) level().addParticle(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.1, getZ(), 0, 0, 0);
        fly(kind);
    }

    private void fly(Kind kind) {
        if (kind == Kind.SEEKER && prey != null) {
            setPos(position().add(getDeltaMovement()));
            return;
        }
        setDeltaMovement(getDeltaMovement().add(0, -0.05, 0).scale(isInWater() ? 0.8 : 0.985));
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        Vec3 way = getDeltaMovement();
        if (hit.getType() == HitResult.Type.MISS) {
            resting = false;
            setPos(position().add(way));
            return;
        }
        if (kind == Kind.FIRE && level() instanceof ServerLevel server) {
            setPos(hit.getLocation());
            goOff(server);
            return;
        }
        if (hit instanceof BlockHitResult block) {
            Vec3 out = block.getDirection().getUnitVec3();
            setPos(hit.getLocation().add(out.scale(0.02)));
            double into = -way.dot(out);
            way = way.add(out.scale(into * 1.38)).multiply(0.62, 1, 0.62);
            resting = out.y > 0.5 && into < 0.14;
            if (resting) way = new Vec3(way.x * 0.6, 0, way.z * 0.6);
            else if (!level().isClientSide()) sound(ModSounds.GRENADE_BOUNCE.get(), 0.5F, 0.9F + random.nextFloat() * 0.25F);
        } else {
            setPos(hit.getLocation());
            way = way.multiply(-0.15, 0.2, -0.15); // it drops at the feet of whoever it hits
        }
        setDeltaMovement(way);
        needsSync = true;
    }

    /** Flies towards an enemy, faster and faster, and says whether it got there. */
    private boolean seek(ServerLevel level) {
        if (prey == null || !prey.isAlive()) {
            prey = null;
            for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SEEK), mob -> mob.isAlive() && after(mob)))
                if ((prey == null || near.distanceToSqr(this) < prey.distanceToSqr(this)) && clear(near)) prey = near;
            if (prey == null) return false;
            sound(ModSounds.GRENADE_SEEK.get(), 1, 1);
        }
        Vec3 want = SmartAim.middle(prey).subtract(position());
        if (want.length() < 1.1) {
            goOff(level);
            return true;
        }
        double speed = Math.min(1.15, getDeltaMovement().length() + 0.08);
        Vec3 way = getDeltaMovement().normalize().scale(0.55).add(want.normalize().scale(0.6)).normalize().scale(Math.min(want.length(), speed));
        if (level.clip(new net.minecraft.world.level.ClipContext(position(), position().add(way), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) {
            goOff(level);
            return true;
        }
        setDeltaMovement(way);
        needsSync = true;
        return false;
    }

    private boolean after(LivingEntity mob) { return getOwner() instanceof Fighter crook ? crook.hates(mob) : SmartAim.isEnemy(mob) && mob != getOwner(); }

    private boolean clear(LivingEntity near) {
        return level().clip(new net.minecraft.world.level.ClipContext(position().add(0, 0.2, 0), SmartAim.middle(near), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    // ---- Going off ---------------------------------------------------------------------------------------------------

    private void goOff(ServerLevel level) {
        Kind kind = kind();
        Vec3 at = position().add(0, 0.25, 0);
        if (getOwner() instanceof ServerPlayer player) Cyberware.of(player).quiet.reveal(player);
        switch (kind) {
            case FRAG, SEEKER -> {
                level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.7, 0.4, 0.7, 0);
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 26, 0.2, 0.2, 0.2, 0.16);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 14, 0.7, 0.4, 0.7, 0.02);
                Burst.spawn(level, Burst.Kind.BLAST, kind == Kind.FRAG ? Tier.COPPER : Tier.NETHERITE, at, 0, 0);
                sound(ModSounds.ROCKET_BLAST.get(), 1.8F, kind == Kind.FRAG ? 0.9F : 1.05F);
                each(level, at, near -> strike(level, at, near, kind.damage, PUSH));
            }
            case FLASH -> {
                level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 40, 0.1, 0.1, 0.1, 0.35);
                Burst.spawn(level, Burst.Kind.HACK_BLAST, Tier.IRON, at, 0, 0);
                sound(ModSounds.GRENADE_FLASH.get(), 1.8F, 1);
                each(level, at, near -> stun(near, STUN));
            }
            case EMP -> {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 60, 0.5, 0.5, 0.5, 0.9);
                Burst.spawn(level, Burst.Kind.HACK_BLAST, Tier.GOLD, at, 0, 0);
                sound(ModSounds.GRENADE_EMP.get(), 1.6F, 1);
                each(level, at, near -> {
                    boolean drone = near instanceof SecurityDrone, chromed = Quiet.chromed(near);
                    strike(level, at, near, drone ? kind.damage * 1.6F : chromed ? kind.damage : 2, 0);
                    if (near instanceof ServerPlayer other) Cyberware.of(other).jam(other);
                    else if (drone || chromed) stun(near, drone ? SHUT_DRONE : SHUT);
                });
            }
            case FIRE -> {
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 60, 1.2, 0.2, 1.2, 0.08);
                Burst.spawn(level, Burst.Kind.FURNACE, Tier.COPPER, at, 0, 0);
                sound(ModSounds.GRENADE_FIRE.get(), 1.5F, 1);
                each(level, at, near -> { near.igniteForSeconds(5); strike(level, at, near, kind.damage, 0); });
            }
            case SMOKE -> {
                sound(ModSounds.GRENADE_SMOKE.get(), 1.4F, 1);
                CLOUDS.add(this);
            }
        }
        if (kind.stays == 0) {
            discard();
            return;
        }
        // Fire and smoke lie on the ground
        var ground = level.clip(new net.minecraft.world.level.ClipContext(position().add(0, 0.3, 0), position().add(0, -4, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.ANY, this));
        if (ground.getType() != HitResult.Type.MISS) setPos(ground.getLocation());
        setDeltaMovement(Vec3.ZERO);
        entityData.set(OPEN, kind.stays);
        needsSync = true;
    }

    private void each(ServerLevel level, Vec3 at, Consumer<LivingEntity> what) {
        Entity owner = getOwner();
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reach() + 1))) {
            if (near == owner || !near.isAlive() || far(at, near) > reach() || owner instanceof Fighter crook && !crook.hates(near) || owner instanceof ServerPlayer player && !Quiet.mayHurt(player, near) || !clear(near)) continue;
            what.accept(near);
        }
    }

    /** A perk makes a player's own reach further. */
    private float reach() { return kind().reach * (getOwner() instanceof ServerPlayer player ? Cyberware.of(player).skills.perk.blastReach() : 1); }
    private static double far(Vec3 at, LivingEntity near) { return Math.max(0, near.position().add(0, near.getBbHeight() * 0.5, 0).distanceTo(at) - near.getBbWidth() * 0.5); }

    private void strike(ServerLevel level, Vec3 at, LivingEntity near, float damage, float push) {
        var source = damageSources().explosion(this, getOwner());
        float hurt = (float) (damage * (1 - 0.6 * far(at, near) / reach())) * (getOwner() instanceof Fighter ? com.chromeneon.config.WorldConfig.enemies().dealt * 0.6F : 1);
        near.damageCooldownTime = 0;
        if (!near.hurtServer(level, source, hurt) || push <= 0) return;
        Vec3 way = at.subtract(near.position());
        near.knockback(push, way.x, way.z, source, hurt);
    }

    private void stun(LivingEntity near, int ticks) {
        if (getOwner() instanceof ServerPlayer player) ticks = Math.round(ticks * Cyberware.of(player).skills.perk.stunTime());
        if (getOwner() instanceof ServerPlayer player && !(near instanceof ServerPlayer)) Deck.stun(player, near, ticks);
        near.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0, false, false), getOwner());
        near.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 2, false, false), getOwner());
    }

    // ---- What stays --------------------------------------------------------------------------------------------------

    private void burn(ServerLevel level) {
        int left = open() - 1;
        if (left % 10 == 0 || left <= 0) entityData.set(OPEN, Math.max(1, left));
        else entityData.set(OPEN, left, false);
        if (left <= 0) {
            CLOUDS.remove(this);
            discard();
            return;
        }
        if (kind() == Kind.FIRE) {
            if (isInWater()) discard();
            if (left % 10 == 0) each(level, position().add(0, 0.4, 0), near -> {
                if (Math.abs(near.getY() - getY()) > 1.6) return;
                near.igniteForSeconds(3);
                near.damageCooldownTime = 0;
                near.hurtServer(level, new net.minecraft.world.damagesource.DamageSource(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(net.minecraft.world.damagesource.DamageTypes.EXPLOSION), this, getOwner()), BURN);
                near.damageCooldownTime = 0;
            });
            if (left % 26 == 0) sound(net.minecraft.sounds.SoundEvents.FIRE_AMBIENT, 1, 0.9F);
        } else if (left % 5 == 0) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(24))) if (mob.getTarget() != null && hides(mob.getTarget(), mob)) mob.setTarget(null);
        }
    }

    /** Whether someone stands in smoke, too far from this one to be seen. */
    public static boolean hides(LivingEntity who, Entity from) {
        if (CLOUDS.isEmpty() || from != null && (from.distanceToSqr(who) < 9 || Quiet.boss(from))) return false;
        for (Grenade cloud : CLOUDS) {
            if (cloud.isRemoved()) CLOUDS.remove(cloud);
            else if (cloud.level() == who.level() && cloud.distanceToSqr(who) < Kind.SMOKE.reach * Kind.SMOKE.reach) return true;
        }
        return false;
    }

    /** What everyone sees of it. */
    private void cloud() {
        var effects = ClientConfig.EFFECTS.get();
        boolean fire = kind() == Kind.FIRE, first = clouded++ == 0;
        int many = effects == ClientConfig.Effects.FULL ? 9 : effects == ClientConfig.Effects.MINIMAL ? 3 : 6;
        if (first && !fire) many *= 9;
        for (int i = 0; i < many; i++) {
            double r = kind().reach * (fire ? 0.95 : 0.85) * Math.sqrt(random.nextDouble()), t = random.nextDouble() * Math.PI * 2, x = getX() + r * Math.cos(t), z = getZ() + r * Math.sin(t);
            if (fire) level().addParticle(random.nextInt(5) == 0 ? ParticleTypes.LARGE_SMOKE : random.nextInt(9) == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, x, getY() + 0.05 + random.nextDouble() * 0.3, z, 0, 0.03 + random.nextDouble() * 0.05, 0);
            else level().addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x, getY() + random.nextDouble() * 2.2, z, 0, 0.004, 0);
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) { level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch); }

    @Override public void remove(RemovalReason reason) { CLOUDS.remove(this); super.remove(reason); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) { data.define(KIND, 0).define(OPEN, 0); }
    @Override protected void readAdditionalSaveData(ValueInput in) { super.readAdditionalSaveData(in); }
    @Override protected void addAdditionalSaveData(ValueOutput out) { super.addAdditionalSaveData(out); }
    @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 80 * 80; }
}
