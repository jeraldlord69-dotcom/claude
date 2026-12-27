package com.chromeneon.mob;

import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Gun;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A street fighter with too much cheap chrome. Some carry a machete and some a gun; they come in small groups of one gang. */
public class Ganger extends Fighter {
    private static final EntityDataAccessor<Boolean> GUNNER = SynchedEntityData.defineId(Ganger.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> FACE = SynchedEntityData.defineId(Ganger.class, EntityDataSerializers.INT);
    public static final int FACES = 4;
    private static final EntityDataAccessor<Integer> GANG = SynchedEntityData.defineId(Ganger.class, EntityDataSerializers.INT);
    public static final int GANGS = 3, CORPORATE = 3; // and one that isn't a gang: the guards of the tower
    private static final int CALM_TIME = 24000; // none in the first day of a world, so your first night is an ordinary one
    private static final float ROUND = 3, ROUND_SPEED = 1.5F;

    private int magazine = 4, lungeWait; // bursts left
    private boolean struck;

    public Ganger(EntityType<? extends Ganger> type, Level level) {
        super(type, level);
        if (!level.isClientSide()) entityData.set(FACE, random.nextInt(FACES));
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.ARMOR, 3).add(Attributes.FOLLOW_RANGE, 26);
    }

    /** Only at night, under the open sky, and never where even monsters stay away. */
    public static boolean maySpawn(EntityType<? extends Fighter> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!Monster.checkSurfaceMonstersSpawnRules(type, level, reason, pos, random)) return false;
        return EntitySpawnReason.isSpawner(reason) || level.getLevel().getGameTime() > CALM_TIME && random.nextFloat() < com.chromeneon.config.WorldConfig.nights().chance && !level.getBiome(pos).is(Biomes.MUSHROOM_FIELDS);
    }

    public boolean gunner() { return entityData.get(GUNNER); }
    /** Which of the people in this gang it is. */
    public int face() { return Math.floorMod(entityData.get(FACE), FACES); }
    public int gang() { return Math.floorMod(entityData.get(GANG), GANGS + 1); }
    /** Better trained, better paid, better armoured. */
    public boolean corporate() { return gang() == CORPORATE; }
    @Override protected net.minecraft.network.chat.Component getTypeName() { return corporate() ? net.minecraft.network.chat.Component.translatable("entity.chromeneon.ganger.corporate") : super.getTypeName(); }

    public void dress(boolean gunner, int gang) {
        entityData.set(GUNNER, gunner);
        entityData.set(GANG, gang);
        if (!corporate()) return;
        boolean fresh = getHealth() >= getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(44);
        getAttribute(Attributes.ARMOR).setBaseValue(9);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7.5);
        if (fresh) setHealth(44);
    }

    private record Crew(int gang) implements SpawnGroupData {}

    @Override
    @SuppressWarnings("deprecation")
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData group) {
        Crew crew = group instanceof Crew known ? known : new Crew(random.nextInt(GANGS));
        if (reason == EntitySpawnReason.STRUCTURE) { // they live here: one gang to a building, and they don't stray far
            crew = new Crew(gang());
            setHomeTo(blockPosition(), 12);
        }
        dress(random.nextFloat() < 0.4F, crew.gang);
        super.finalizeSpawn(level, difficulty, reason, group);
        return crew;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new Fight());
        goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Fighter.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (lungeWait > 0) lungeWait--;
        setAggressive(getTarget() != null);
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target != null && getTarget() == null && !level().isClientSide()) sound(ModSounds.GANGER_ALERT.get(), 0.9F, 1);
        super.setTarget(target);
    }

    @Override
    protected void during(ServerLevel level, Move move, int age) {
        LivingEntity target = getTarget();
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        switch (move) {
            case SLASH, BACKHAND -> {
                if (age < move.hit - 2 && target != null) face(target);
                if (age == move.hit - 2) sound(ModSounds.KATANA_SWING.get(), 0.7F, 0.8F);
                if (age == move.hit && cut(level, 2.4, 60, damage, 0.35)) sound(ModSounds.KATANA_CUT.get(), 0.6F, 0.85F);
            }
            case LUNGE -> {
                if (age < move.hit) { // crouches first: that is the moment to step aside
                    getNavigation().stop();
                    if (target != null) face(target);
                    if (age == 1) {
                        sound(ModSounds.GANGER_LUNGE.get(), 0.8F, 1);
                        struck = false;
                    }
                } else if (age == move.hit) {
                    Vec3 look = Vec3.directionFromRotation(0, getYRot());
                    double far = target == null ? 5 : Math.clamp(distanceTo(target) + 0.5, 3, 8);
                    setDeltaMovement(look.x * far * 0.17, 0.26, look.z * far * 0.17);
                    needsSync = true;
                    sound(ModSounds.KATANA_SWING.get(), 0.9F, 0.65F);
                } else if (age < move.hit + 9 && !struck && cut(level, 1.7, 75, damage + 1, 0.7)) {
                    struck = true;
                    sound(ModSounds.KATANA_CUT.get(), 0.7F, 0.75F);
                }
            }
            case SHOOT -> {
                getNavigation().stop();
                if (target != null) face(target);
                int since = age - move.hit;
                if (since >= 0 && since < 12 && since % 4 == 0 && target != null) {
                    Vec3 from = beside(0.9, 0.28, 1.42);
                    shoot(level, Gun.PISTOL, from, ahead(target, from, ROUND_SPEED, corporate() ? 0.8F : 0.5F), corporate() ? ROUND + 1 : ROUND, ROUND_SPEED, corporate() ? 3 : 4.5F);
                    sound(ModSounds.SMG_FIRE.get(), 0.9F, 1);
                }
            }
            case RELOAD -> {
                if (age == 6) sound(ModSounds.MAG_OUT.get(), 0.7F, 1);
                if (age == move.hit) {
                    sound(ModSounds.MAG_IN.get(), 0.7F, 1);
                    magazine = 4;
                }
            }
            case BASH -> {
                if (target != null && age < move.hit) face(target);
                if (age == move.hit && cut(level, 2.1, 60, 2, 1.1)) sound(ModSounds.GORILLA_PUNCH.get(), 0.4F, 1.3F);
            }
            default -> {}
        }
    }

    @Override
    protected void finished(ServerLevel level, Move move) {
        super.finished(level, move);
        rest = switch (move) {
            case SLASH -> random.nextInt(3) == 0 ? 0 : 14 + random.nextInt(8);
            case SHOOT -> 26 + random.nextInt(20);
            case LUNGE -> 24;
            case RELOAD -> 8;
            default -> 16;
        };
        if (corporate()) rest = rest * 2 / 3;
        if (move == Move.SLASH && rest == 0 && getTarget() != null && distanceTo(getTarget()) < 3.2F) begin(Move.BACKHAND); // sometimes there is a second cut
    }

    /** One plan for both kinds: blades run at you, guns keep their distance and walk sideways between bursts. */
    private class Fight extends Goal {
        private int unseen, side = 1, turn;

        Fight() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { getNavigation().stop(); }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || busy() && move() != Move.RELOAD && move() != Move.SLASH && move() != Move.BACKHAND) return;
            boolean sees = getSensing().hasLineOfSight(target);
            unseen = sees ? 0 : unseen + 1;
            double far = distanceTo(target);
            getLookControl().setLookAt(target, 30, 30);
            if (gunner()) gun(target, far, sees);
            else blade(target, far, sees);
        }

        private void blade(LivingEntity target, double far, boolean sees) {
            if (tickCount % 5 == 0) getNavigation().moveTo(target, busy() ? 0.55 : 1.2);
            if (busy() || rest > 0 || !sees) return;
            if (far < 2.3 + target.getBbWidth() * 0.5) begin(Move.SLASH);
            else if (far > 3.6 && far < 7.5 && lungeWait == 0 && onGround() && Math.abs(target.getY() - getY()) < 2) {
                begin(Move.LUNGE);
                lungeWait = 130 + random.nextInt(60);
            }
        }

        private void gun(LivingEntity target, double far, boolean sees) {
            if (--turn < 0) {
                turn = 25 + random.nextInt(40);
                side = random.nextBoolean() ? 1 : -1;
            }
            if (!sees && unseen > 12 || far > 15) {
                if (tickCount % 6 == 0) getNavigation().moveTo(target, 1.1);
            } else {
                getNavigation().stop();
                getMoveControl().strafe(far < 6.5 ? -0.55F : far > 12 ? 0.45F : 0, side * (move() == Move.RELOAD ? 0.55F : 0.4F));
                lookAt(target, 30, 30);
            }
            if (busy() || rest > 0) return;
            if (far < 2.4) begin(Move.BASH);
            else if (magazine <= 0) begin(Move.RELOAD);
            else if (sees && far < 20) {
                magazine--;
                begin(Move.SHOOT);
            }
        }
    }

    @Override protected SoundEvent getAmbientSound() { return ModSounds.GANGER_IDLE.get(); }
    @Override public int getAmbientSoundInterval() { return 220; }
    @Override protected SoundEvent getDeathSound() { return ModSounds.GANGER_DEATH.get(); }
    @Override public float getVoicePitch() { return (gunner() ? 1.12F : 0.92F) + (random.nextFloat() - 0.5F) * 0.12F; }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FACE, 0).define(GUNNER, false).define(GANG, 0);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("gunner", gunner());
        out.putInt("gang", gang());
        out.putInt("face", face());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        dress(in.getBooleanOr("gunner", false), in.getIntOr("gang", 0));
        entityData.set(FACE, in.getIntOr("face", face()));
    }

    /** Guns drop with the gunners, blades don't. */
    @Override protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(level, source, byPlayer);
        if (byPlayer && gunner()) {
            if (random.nextInt(3) == 0) spawnAtLocation(level, new net.minecraft.world.item.ItemStack(com.chromeneon.registry.ModItems.PISTOL_ROUNDS.get(), 3 + random.nextInt(6)));
            if (random.nextInt(40) == 0) {
                var pistol = new net.minecraft.world.item.ItemStack(com.chromeneon.registry.ModItems.PISTOL.get());
                pistol.setDamageValue(pistol.getMaxDamage() / 2 + random.nextInt(pistol.getMaxDamage() / 3));
                spawnAtLocation(level, pistol);
            }
        }
    }
}
