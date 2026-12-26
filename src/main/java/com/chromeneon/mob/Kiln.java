package com.chromeneon.mob;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.entity.Burst;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Rocket;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Magnus Kiln, who worked the foundries until he bolted himself into one. The rarest cyberpsycho of all: slower than the others, but his Kiln Frame
 * hits like a falling wall and spills fire. Now and then a part of it survives him.
 */
public class Kiln extends Cyberpsycho {
    public static final float SIZE = 1.3F, PART = 0.05F; // the chance of each part of the frame
    private static final ImplantType[] FRAME = {ImplantType.KILN_HEART, ImplantType.KILN_FISTS, ImplantType.KILN_STRIDERS};

    public Kiln(EntityType<? extends Kiln> type, Level level) {
        super(type, level);
        bar.setColor(net.minecraft.world.BossEvent.BossBarColor.YELLOW);
        xpReward = 500;
    }

    public static AttributeSupplier.Builder attributes() {
        return Cyberpsycho.attributes().add(Attributes.MAX_HEALTH, 480).add(Attributes.ATTACK_DAMAGE, 12).add(Attributes.ARMOR, 14).add(Attributes.ARMOR_TOUGHNESS, 6).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override protected void dress() {}

    @Override
    public void fit(int kit, int tier, int face) {}

    @Override protected boolean fists() { return true; }
    @Override protected boolean early() { return true; }
    @Override protected Tier shine() { return Tier.COPPER; }
    @Override protected void wound(ServerLevel level, LivingEntity target) { target.igniteForSeconds(2); }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 3 == 0) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 2.9, getZ(), 0, 0, 1, 0, 0.05);
        if (tickCount % 6 == 0) level.sendParticles(ParticleTypes.LAVA, getX(), getY(0.65), getZ(), 1, 0.25, 0.2, 0.25, 0);
    }

    /** Lumps of slag out of the furnace in his chest. */
    @Override
    protected void volley(ServerLevel level, LivingEntity target, Vec3 from, int since) {
        if (since % 7 != 0) return;
        Vec3 out = beside(0.9, 0, 1.7), way = ahead(target, out, 0.95F, 0.5F).subtract(out);
        Rocket.fire(this, out, way.add((random.nextDouble() - 0.5) * 1.6, way.length() * 0.09, (random.nextDouble() - 0.5) * 1.6), 0.95F, 9, 2.8F, Tier.COPPER);
        sound(ModSounds.ROCKET_FIRE.get(), 1.2F, 0.7F);
    }

    /** Opens every vent at once. Step back when his chest starts to glow. */
    @Override
    protected void unleash(ServerLevel level, LivingEntity target, int age, int hit) {
        if (age == 1) sound(ModSounds.PSYCHO_CHARGE.get(), 1.4F, 0.6F);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(0.6), getZ(), 5, 0.5, 0.7, 0.5, 0.02);
        if (age != hit) return;
        resting(phase() == 3 ? 150 : 220);
        sound(ModSounds.KILN_BLAST.get(), 1.6F, 0.8F);
        Burst.spawn(level, Burst.Kind.FURNACE, Tier.COPPER, position().add(0, 1.2, 0), getYRot(), 0);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY(0.5), getZ(), 130, 0.5, 0.6, 0.5, 0.4);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(6.5, 2, 6.5))) if (hates(near) && distanceTo(near) < 6.5 && hasLineOfSight(near)) strike(level, near, 13, 1.8);
    }

    @Override
    protected void treasure(ServerLevel level) {
        Cyberware.goalNear(level, this, 48, "kiln", "beaten");
        for (ImplantType part : FRAME) if (random.nextFloat() < PART) spawnAtLocation(level, new ItemStack(ModItems.IMPLANTS.get(part).getFirst().get()));
    }
}
