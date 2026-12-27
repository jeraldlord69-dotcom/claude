package com.chromeneon.mob;

import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.item.AttachmentItem;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Attachment;
import com.chromeneon.weapon.Rocket;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Grist runs the scrapyard, and everything in it ends up under his hammer. Jump over the wave when he brings it down, and don't let his magnet pull you in. */
public class Grist extends Keeper {
    public static final float SIZE = 1.42F;
    private static final double WAVE = 0.72; // how fast the wave runs, in blocks a tick
    private final Set<Integer> hit = new HashSet<>();
    private Vec3 struck = Vec3.ZERO;

    public Grist(EntityType<? extends Grist> type, Level level) { super(type, level, BossEvent.BossBarColor.YELLOW); }

    public static AttributeSupplier.Builder attributes() {
        return Cyberpsycho.attributes().add(Attributes.MAX_HEALTH, 340).add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.ARMOR, 12).add(Attributes.ARMOR_TOUGHNESS, 4).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override public boolean has(ImplantType type) { return type == ImplantType.BERSERK; }
    @Override protected Tier shine() { return Tier.COPPER; }
    @Override protected ItemStack keepsake() { return AttachmentItem.of(Attachment.WRECKER); }
    @Override protected String goal() { return "grist"; }

    @Override
    protected boolean plan(LivingEntity target, double far, boolean sees) {
        if (first == 0 && sees && far < 10 && onGround()) {
            first = 240 - 40 * phase();
            begin(Move.QUAKE);
        } else if (second == 0 && phase() >= 2 && sees && far > 4 && far < 14) {
            second = 280;
            begin(Move.MAGNET);
        } else return false;
        return true;
    }

    @Override
    protected void during(ServerLevel level, Move move, int age) {
        LivingEntity target = getTarget();
        switch (move) {
            case QUAKE -> {
                getNavigation().stop();
                if (age < move.hit - 8) face(target);
                if (age == 1) sound(ModSounds.PSYCHO_ROAR.get(), 1, 0.65F);
                if (age == move.hit - 3) sound(ModSounds.PSYCHO_SWING.get(), 1.2F, 0.55F);
                if (age < move.hit) return;
                if (age == move.hit) {
                    hit.clear();
                    struck = floor(beside(2.1, 0, 0.3));
                    sound(ModSounds.QUAKE.get(), 1.8F, 1);
                    Burst.spawn(level, Burst.Kind.SLAM, shine(), struck.add(0, 0.1, 0), getYRot(), 0);
                }
                double r = 1.3 + (age - move.hit) * WAVE;
                var ground = level.getBlockState(net.minecraft.core.BlockPos.containing(struck.x, struck.y - 0.2, struck.z));
                int many = (int) (8 + r * 3);
                for (int i = 0; i < many; i++) {
                    double a = Math.PI * 2 * i / many;
                    Vec3 at = struck.add(Math.cos(a) * r, 0.1, Math.sin(a) * r);
                    if (!ground.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y, at.z, 2, 0.1, 0.25, 0.1, 0.1);
                    if (i % 3 == 0) level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 0, Math.cos(a), 0.5, Math.sin(a), 0.12);
                }
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(struck, struck).inflate(r + 1, 1.5, r + 1))) {
                    double away = near.position().subtract(struck).horizontalDistance();
                    if (!hates(near) || hit.contains(near.getId()) || away > r + 0.5 || away < r - 1.1 || near.getY() > struck.y + 0.45) continue; // in the air it goes under you
                    hit.add(near.getId());
                    strike(level, near, age == move.hit ? 15 : 9, 0.9);
                }
            }
            case MAGNET -> {
                getNavigation().stop();
                face(target);
                if (age == 1) sound(ModSounds.MAGNET.get(), 1.5F, 1);
                if (age < move.hit || age > 36) return;
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(14, 5, 14))) {
                    if (!hates(near) || !hasLineOfSight(near) || distanceTo(near) < 2.6) continue;
                    Vec3 way = position().subtract(near.position()).normalize();
                    near.setDeltaMovement(near.getDeltaMovement().multiply(0.72, 1, 0.72).add(way.x * 0.17, near.onGround() ? 0.02 : 0, way.z * 0.17));
                    near.needsSync = true;
                    if (near instanceof ServerPlayer player) player.connection.send(new ClientboundSetEntityMotionPacket(player));
                    Vec3 from = beside(1, -0.9, 2.1), to = near.position().add(0, 1, 0), at = to.lerp(from, random.nextDouble());
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0.05);
                }
            }
            default -> super.during(level, move, age);
        }
    }

    @Override
    protected void finished(ServerLevel level, Move move) {
        super.finished(level, move);
        if (move == Move.QUAKE) {
            if (phase() == 3 && first < 160 && random.nextInt(3) == 0) begin(Move.QUAKE); // and once more
            else openFor(34);
        }
        if (move == Move.MAGNET) {
            LivingEntity target = getTarget();
            if (target != null && distanceTo(target) < 5) begin(Move.CUT_ONE);
        }
    }

    /** Lumps of scrap, thrown by hand. */
    @Override
    protected void volley(ServerLevel level, LivingEntity target, Vec3 from, int since) {
        if (since % 12 != 0) return;
        Vec3 out = beside(1, -0.6, 2.2), way = ahead(target, out, 0.9F, 0.5F).subtract(out);
        Rocket.fire(this, out, way.add((random.nextDouble() - 0.5) * 1.4, way.length() * 0.1, (random.nextDouble() - 0.5) * 1.4), 0.9F, 8, 2.2F, Tier.IRON);
        sound(ModSounds.PSYCHO_SWING.get(), 1, 0.7F);
    }

    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() { return ModSounds.GRIST_IDLE.get(); }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return ModSounds.GRIST_DEATH.get(); }
}
