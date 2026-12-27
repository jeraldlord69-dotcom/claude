package com.chromeneon.mob;

import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.item.AttachmentItem;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Attachment;
import com.chromeneon.weapon.Gun;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Matron builds security drones, and nobody ever told her to stop. She hovers, so she never gets close. Jump over her beam when it comes around. */
public class Matron extends Keeper {
    /** How far to each side her beam turns, how long that takes, and how high above the ground it is. */
    public static final float TURN = 78, RANGE = 20, HEIGHT = 0.7F;
    public static final int SWEEPS = 44;
    private final Map<Integer, Integer> burnt = new HashMap<>();

    public Matron(EntityType<? extends Matron> type, Level level) { super(type, level, BossEvent.BossBarColor.BLUE); }

    public static AttributeSupplier.Builder attributes() {
        return Cyberpsycho.attributes().add(Attributes.MAX_HEALTH, 330).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.ARMOR, 14).add(Attributes.ARMOR_TOUGHNESS, 4).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override public boolean has(ImplantType type) { return false; }
    @Override protected Tier shine() { return Tier.DIAMOND; }
    @Override protected ItemStack keepsake() { return AttachmentItem.of(Attachment.HIVE_LINK); }
    @Override protected String goal() { return "matron"; }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(getTarget() != null && distanceTo(getTarget()) < 7 ? 0.02 : 0.26);
        if (tickCount % 3 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.1, getZ(), 1, 0.5, 0, 0.5, 0.02);
    }

    @Override
    protected boolean plan(LivingEntity target, double far, boolean sees) {
        if (far < 3.4 && sees) begin(Move.PULSE);
        else if (first == 0 && phase() >= 2 && far < RANGE - 3 && sees) {
            first = 300 - 40 * phase();
            begin(Move.SWEEP);
        } else if (third == 0 && drones().size() < 2) {
            third = 460 - 60 * phase();
            begin(Move.CALL);
        } else if (second == 0 && far < 26) {
            second = 190 - 30 * phase();
            begin(Move.BOMBS);
        } else if (sees && far < 24 && random.nextInt(8) == 0) begin(Move.BARRAGE);
        return true;
    }

    /** Where her beam points at a moment of the move, in degrees from straight ahead. */
    public static float turned(float age) { return Mth.lerp(Math.clamp((age - Move.SWEEP.hit) / SWEEPS, 0, 1), -TURN, TURN); }
    public Vec3 eye() { return position().add(0, HEIGHT, 0); }
    /** How far the beam gets in this direction. */
    public double beam(float yaw) { return reach(eye(), Vec3.directionFromRotation(0, yaw), RANGE); }

    @Override
    protected void during(ServerLevel level, Move move, int age) {
        LivingEntity target = getTarget();
        getNavigation().stop();
        switch (move) {
            case BARRAGE -> {
                if (age < move.hit) face(target);
                if (age == 4) sound(ModSounds.DRONE_CHARGE.get(), 1.3F, 0.7F);
                int since = age - move.hit;
                if (since < 0 || since > 42 || since % 3 != 0 || target == null) return;
                face(target);
                Vec3 out = beside(1.1, since % 2 == 0 ? 0.7 : -0.7, 1.2), way = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(out);
                shoot(level, Gun.SMART_RIFLE, out, out.add(way.yRot(Mth.sin(since * 0.3F) * 0.42F)), 4, 1.05F, 1);
                sound(ModSounds.DRONE_FIRE.get(), 1.1F, 0.8F);
            }
            case BOMBS -> { // out of her back, high up, and down again
                face(target);
                int since = age - move.hit, many = 4 + 2 * phase();
                if (since < 0 || since % 3 != 0 || since / 3 >= many || target == null) return;
                sound(ModSounds.ROCKET_FIRE.get(), 0.8F, 1.3F);
                level.sendParticles(ParticleTypes.SMOKE, getX(), getY(1), getZ(), 6, 0.2, 0.4, 0.2, 0.05);
                double a = random.nextDouble() * Math.PI * 2, r = since == 0 ? 0 : 1.5 + random.nextDouble() * 5;
                mark(level, target.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 2, 10);
            }
            case SWEEP -> {
                if (age < move.hit - 12) face(target);
                if (age == 1) {
                    burnt.clear();
                    sound(ModSounds.PSYCHO_CHARGE.get(), 1.4F, 0.6F);
                }
                if (age == move.hit) sound(ModSounds.SWEEP.get(), 1.8F, 1);
                if (age < move.hit || age > move.hit + SWEEPS) return;
                float yaw = getYRot() + turned(age);
                Vec3 from = eye(), way = Vec3.directionFromRotation(0, yaw), to = from.add(way.scale(beam(yaw)));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 3, 0.1, 0.1, 0.1, 0.2);
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.2))) {
                    if (!hates(near) || tickCount < burnt.getOrDefault(near.getId(), 0) || near.getBoundingBox().inflate(0.12, 0, 0.12).clip(from.add(way.scale(0.4)), to).isEmpty()) continue;
                    burnt.put(near.getId(), tickCount + 14);
                    near.igniteForSeconds(2);
                    strike(level, near, 9, 0.3);
                }
            }
            case CALL -> {
                if (age == 4) sound(ModSounds.DRONE_CHARGE.get(), 1.4F, 0.6F);
                if (age == move.hit) call(level, target, phase() == 1 ? 2 : 3, 3);
            }
            default -> super.during(level, move, age);
        }
    }

    @Override
    protected void finished(ServerLevel level, Move move) {
        super.finished(level, move);
        switch (move) {
            case SWEEP -> openFor(44); // overheated
            case BARRAGE, BOMBS -> rest = 26 - 5 * phase();
            case PULSE -> rest = 70;
            default -> {}
        }
    }

    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return ModSounds.MATRON_IDLE.get(); }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return ModSounds.MATRON_DEATH.get(); }
}
