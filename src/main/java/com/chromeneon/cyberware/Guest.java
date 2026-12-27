package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.Ashwing;
import com.chromeneon.entity.Burst;
import com.chromeneon.mob.SecurityDrone;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.SmartAim;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Ashwing, the mind on the shard, once you carry her: what she can do, how well you know each other, and what she says. */
public final class Guest {
    /** Everything she can do. from is how well she has to know you, rest and time are in ticks, and price is Humanity. */
    public enum Power {
        SPARK(1, 900, 8, 0), OVERDRIVE(1, 1800, 10, 240), PULL(2, 700, 8, 0), VOLLEY(2, 440, 6, 0), THREEFOLD(3, 640, 8, 0), TAKEOVER(4, 3000, 14, 140), LAMPGUARD(5, 4800, 20, 500);

        public final int from, rest, price, time;

        Power(int from, int rest, int price, int time) {
            this.from = from;
            this.rest = rest;
            this.price = price;
            this.time = time;
        }

        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
        public Component title() { return Component.translatable("guest.chromeneon." + id()); }
        public Component about() { return Component.translatable("guest.chromeneon." + id() + ".about"); }
    }

    /** How much of your Humanity she takes up, how many levels there are, and what each one costs altogether. */
    public static final int STRAIN = 12, MOST = 5;
    private static final int[] STEPS = {0, 60, 170, 340, 600};
    public static final int ICE_REST = 800, SNACK_REST = 6000;
    private static final float DAMAGE = 1.3F, TAKEOVER_LEFT = 0.25F, PLATED = 0.3F, THIN = 0.5F;
    private static final Identifier BODY = ChromeNeon.id("lampguard");

    private final Cyberware body;
    public boolean carried;
    public float bond;
    /** The one the quick key uses. */
    public int chosen;
    public final int[] rests = new int[Power.values().length], left = new int[Power.values().length];
    public int iceRest, snackRest;
    /** How much metal there was for the Lampguard, from 0 to 1. */
    public float metal;

    private record Later(int at, Runnable what) {}
    private final List<Later> later = new ArrayList<>();
    private int age, saidAt = -10000, lowAt = -100000;
    private boolean own, dancing; // a hit of hers, which doesn't count twice; and in the middle of a Threefold
    private double fell;
    private Ashwing seen;

    Guest(Cyberware body) { this.body = body; }

    // ---- Reading -----------------------------------------------------------------------------------------------------

    public int level() {
        int level = 1;
        while (level < MOST && bond >= STEPS[level]) level++;
        return level;
    }
    /** How far you are to the next level, from 0 to 1. */
    public float part() { return level() == MOST ? 1 : (bond - STEPS[level() - 1]) / (STEPS[level()] - STEPS[level() - 1]); }
    public boolean knows(Power power) { return carried && level() >= power.from; }
    public int rest(Power power) { return rests[power.ordinal()]; }
    public int left(Power power) { return carried ? left[power.ordinal()] : 0; }
    public boolean ready(Power power) { return knows(power) && rest(power) == 0 && left(power) == 0 && !body.psychosis; }
    public Power chosen() { return Power.values()[Math.floorMod(chosen, Power.values().length)]; }
    /** Everything gets a little stronger with each level. */
    private float power() { return 1 + 0.12F * (level() - 1); }
    /** For Look: 0 for your own body, 1 for a thin shell of scrap, 2 for the whole Lampguard. */
    int shell() { return left(Power.LAMPGUARD) == 0 ? 0 : metal >= 0.5F ? 2 : 1; }

    CompoundTag write() {
        var tag = new CompoundTag();
        tag.putBoolean("carried", carried);
        tag.putFloat("bond", bond);
        tag.putInt("chosen", chosen);
        tag.putIntArray("rests", rests);
        tag.putIntArray("left", left);
        tag.putInt("ice", iceRest);
        tag.putInt("snack", snackRest);
        tag.putFloat("metal", metal);
        return tag;
    }

    void read(CompoundTag tag) {
        carried = tag.getBooleanOr("carried", false);
        bond = tag.getFloatOr("bond", 0);
        chosen = tag.getIntOr("chosen", 0);
        int[] a = tag.getIntArray("rests").orElse(new int[0]), b = tag.getIntArray("left").orElse(new int[0]);
        for (int i = 0; i < rests.length; i++) {
            rests[i] = i < a.length ? a[i] : 0;
            left[i] = i < b.length ? b[i] : 0;
        }
        iceRest = tag.getIntOr("ice", 0);
        snackRest = tag.getIntOr("snack", 0);
        metal = tag.getFloatOr("metal", 0);
    }

    void died() { java.util.Arrays.fill(left, 0); }
    void refresh() {
        java.util.Arrays.fill(rests, 0);
        iceRest = snackRest = 0;
    }

    /** The countdowns, on both sides. */
    void count() {
        for (int i = 0; i < rests.length; i++) {
            if (left[i] > 0) left[i]--;
            if (rests[i] > 0) rests[i]--;
        }
        if (iceRest > 0) iceRest--;
        if (snackRest > 0) snackRest--;
    }

    // ---- Moving in and out -------------------------------------------------------------------------------------------

    /** Whether your body has room for one more mind. */
    public boolean fits() { return !carried && body.roomFor(STRAIN); }

    /** Plugs the shard in. Says whether she could stay. */
    public boolean enter(ServerPlayer player) {
        if (carried) return refuse(player, "already");
        if (!fits()) return refuse(player, "full");
        carried = true;
        body.humanity = Math.min(body.humanity, body.limit());
        hum(player, ModSounds.GUEST_ENTER.get(), 1, 1);
        Burst.spawn(player.level(), Burst.Kind.GUEST, Tier.IRON, player.position().add(0, 1, 0), player.getYRot(), 0);
        say(player, bond > 0 ? "back" : "hello");
        Cyberware.giveGoal(player, "ashwing", "carried");
        body.changed = true;
        return true;
    }

    public void leave(ServerPlayer player) {
        if (!carried) return;
        if (left(Power.LAMPGUARD) > 0) apart(player);
        carried = false;
        died();
        later.clear();
        ItemStack shard = new ItemStack(ModItems.ASHWING_SHARD.get());
        if (!player.getInventory().add(shard)) player.drop(shard, false, Prediction.SERVER_ONLY);
        hum(player, ModSounds.GUEST_LEAVE.get(), 0.9F, 1);
        body.changed = true;
    }

    private static boolean refuse(ServerPlayer player, String why, Object... with) {
        player.sendOverlayMessage(Component.translatable("hud.chromeneon.guest." + why, with).withColor(0xFF4D5E));
        Cyberware.play(player, ModSounds.HACK_FAIL.get(), 0.5F);
        return false;
    }

    // ---- What she says -----------------------------------------------------------------------------------------------

    /** How many different lines there are for each moment. The words are in tools/guest_texts.py. */
    private static final java.util.Map<String, Integer> LINES = java.util.Map.ofEntries(java.util.Map.entry("hello", 1), java.util.Map.entry("back", 2), java.util.Map.entry("spark", 3), java.util.Map.entry("overdrive", 2), java.util.Map.entry("pull", 3),
            java.util.Map.entry("volley", 2), java.util.Map.entry("threefold", 2), java.util.Map.entry("takeover", 2), java.util.Map.entry("lampguard", 2), java.util.Map.entry("boss", 2), java.util.Map.entry("low", 3), java.util.Map.entry("ice", 2),
            java.util.Map.entry("snack", 2), java.util.Map.entry("closer", 4), java.util.Map.entry("quiet", 6), java.util.Map.entry("burning", 2), java.util.Map.entry("dark", 2));

    private void say(ServerPlayer player, String moment) {
        saidAt = age;
        int number = moment.equals("closer") ? level() - 1 : 1 + player.getRandom().nextInt(LINES.get(moment));
        Network.said(player, "guest.chromeneon.say." + moment + "." + number);
    }

    // ---- Using her ---------------------------------------------------------------------------------------------------

    public void use(ServerPlayer player, int which) {
        if (!carried || which < 0 || which >= Power.values().length) return;
        Power power = Power.values()[which];
        chosen = which;
        body.changed = true;
        if (body.psychosis) {
            refuse(player, "burning");
            return;
        }
        if (!knows(power)) {
            refuse(player, "stranger", power.title(), power.from);
            return;
        }
        if (power == Power.LAMPGUARD && left(power) > 0) { // the key once more: back to your own size
            apart(player);
            return;
        }
        if (rest(power) > 0 || left(power) > 0) {
            refuse(player, "rest", power.title());
            return;
        }
        int reached = switch (power) {
            case SPARK -> spark(player);
            case OVERDRIVE -> overdrive(player);
            case PULL -> pull(player);
            case VOLLEY -> volley(player);
            case THREEFOLD -> threefold(player);
            case TAKEOVER -> 2;
            case LAMPGUARD -> lampguard(player);
        };
        if (reached < 0) return; // she has already said why
        rests[which] = power.rest + power.time;
        left[which] = power.time;
        if (power == Power.TAKEOVER) hum(player, ModSounds.GUEST_TAKEOVER.get(), 1, 1);
        body.quiet.reveal(player);
        body.adjustHumanity(player, -power.price);
        grow(player, 2 + Math.min(8, reached * 1.5F));
        if (!body.psychosis) say(player, body.humanity < 20 ? "burning" : power.id());
        for (Power other : Power.values()) if (rest(other) == 0) return;
        Cyberware.giveGoal(player, "seven_lamps", "used");
    }

    private void grow(ServerPlayer player, float amount) {
        int before = level();
        bond = Math.min(STEPS[MOST - 1], bond + amount);
        body.changed = true;
        if (level() == before) return;
        hum(player, ModSounds.GUEST_ENTER.get(), 0.9F, 1.2F);
        Burst.spawn(player.level(), Burst.Kind.GUEST, Tier.IRON, player.position().add(0, 1, 0), player.getYRot(), 0);
        say(player, "closer");
        if (level() == MOST) Cyberware.giveGoal(player, "closest", "known");
    }
    /** For the test command. */
    public void know(ServerPlayer player, int level) {
        bond = STEPS[Math.clamp(level, 1, MOST) - 1];
        body.changed = true;
    }

    /** Enemies around a point, nearest first. */
    private static List<LivingEntity> enemies(ServerPlayer player, Vec3 at, double reach) {
        return player.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, reach * 2, reach * 2, reach * 2)).stream()
                .filter(near -> Quiet.mayHurt(player, near) && SmartAim.isEnemy(near) && SmartAim.middle(near).distanceTo(at) <= reach + near.getBbWidth() / 2)
                .sorted(Comparator.comparingDouble(near -> near.distanceToSqr(at))).toList();
    }

    /** Enemies in front of you that you can see, the ones closest to your crosshair first. */
    private static List<LivingEntity> ahead(ServerPlayer player, double reach, double narrowest) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        return enemies(player, eye, reach).stream().filter(near -> SmartAim.middle(near).subtract(eye).normalize().dot(look) > narrowest && player.hasLineOfSight(near))
                .sorted(Comparator.comparingDouble(near -> -SmartAim.middle(near).subtract(eye).normalize().dot(look))).toList();
    }

    private void hit(ServerPlayer player, LivingEntity on, float amount, boolean blade) {
        own = true;
        try {
            on.damageCooldownTime = 0;
            on.hurtServer(player.level(), blade ? player.damageSources().playerAttack(player)
                    : new DamageSource(player.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.LIGHTNING_BOLT), player), amount * power());
            on.damageCooldownTime = 0;
        } finally {
            own = false;
        }
    }

    private static void move(LivingEntity who, Vec3 speed) {
        who.setDeltaMovement(speed);
        who.syncVelocity = who.needsSync = true;
    }
    private static void hum(ServerPlayer player, SoundEvent sound, float volume, float pitch) { player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch); }
    private static void hum(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) { level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch); }
    private void after(int ticks, Runnable what) { later.add(new Later(age + ticks, what)); }

    /** She walks into every machine and every head around you at once. Bosses only lose their implants for a while. */
    private int spark(ServerPlayer player) {
        List<LivingEntity> all = enemies(player, player.position().add(0, 1, 0), 16).stream().limit(3 + level()).toList();
        if (all.isEmpty()) {
            refuse(player, "nobody");
            return -1;
        }
        int time = 160 + 20 * level();
        Vec3 hand = player.position().add(0, 1.3, 0);
        hum(player, ModSounds.GUEST_SPARK.get(), 1, 1);
        Burst.spawn(player.level(), Burst.Kind.HACK_WAVE, Tier.IRON, player.position().add(0, 0.2, 0), 0, 0);
        for (LivingEntity on : all) {
            streak(player.level(), hand, SmartAim.middle(on));
            if (Deck.tough(on) || on instanceof Player) {
                if (on instanceof ServerPlayer other && !Cyberware.of(other).jam(other)) continue;
                Deck.force(player, on, Hack.CYBERWARE_MALFUNCTION, time);
                Deck.stun(player, on, 50);
            } else Deck.force(player, on, Hack.TAKE_CONTROL, time);
        }
        return all.size();
    }

    /** Every implant is ready again, your deck is full, and everything you do hits harder for a while. */
    private int overdrive(ServerPlayer player) {
        body.wake();
        hum(player, ModSounds.GUEST_OVERDRIVE.get(), 1, 1);
        Burst.spawn(player.level(), Burst.Kind.GUEST, Tier.IRON, player.position().add(0, 1, 0), player.getYRot(), 0);
        return 2;
    }

    /** Pulls everyone near where you look into one spot in the air, together with everything that lies around, and throws them down. */
    private int pull(ServerPlayer player) {
        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition(), far = eye.add(player.getLookAngle().scale(16));
        var wall = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        List<LivingEntity> seen = ahead(player, 18, 0.9);
        Vec3 spot = seen.isEmpty() ? wall.getType() == HitResult.Type.MISS ? far : wall.getLocation().subtract(player.getLookAngle().scale(0.6)) : seen.getFirst().position();
        while (spot.y > level.getMinY() && level.getBlockState(BlockPos.containing(spot.add(0, -0.2, 0))).isAir() && spot.distanceTo(eye) < 24) spot = spot.add(0, -0.5, 0);
        Vec3 ground = spot, middle = spot.add(0, 2.6, 0);
        hum(level, middle, ModSounds.GUEST_PULL.get(), 1.3F, 1);
        Burst.spawn(level, Burst.Kind.PULL, Tier.IRON, middle, 0, 0, 7);
        for (int t = 1; t <= 28; t++) after(t, () -> {
            for (LivingEntity on : enemies(player, middle, 7.5)) {
                Vec3 way = middle.subtract(on.position().add(0, on.getBbHeight() / 2, 0));
                move(on, on.getDeltaMovement().scale(0.55).add(way.normalize().scale(Math.min(1, way.length() * 0.3) * (Deck.tough(on) ? 0.06 : 0.24))));
                on.resetFallDistance();
            }
            for (var thing : level.getEntities(player, AABB.ofSize(middle, 26, 14, 26), e -> e instanceof ItemEntity || e instanceof ExperienceOrb)) { // these come to you
                Vec3 way = player.position().add(0, 0.6, 0).subtract(thing.position());
                thing.setDeltaMovement(way.normalize().scale(Math.min(0.9, 0.25 + way.length() * 0.06)));
                thing.needsSync = true;
            }
        });
        after(30, () -> {
            List<LivingEntity> all = enemies(player, middle, 7.5);
            for (LivingEntity on : all) {
                move(on, new Vec3(0, Deck.tough(on) ? -0.4 : -1.8, 0));
                hit(player, on, armoured(on) ? 16 : 12, false);
                on.resetFallDistance();
            }
            hum(level, ground, ModSounds.GUEST_SLAM.get(), 1.4F, 1);
            Burst.spawn(level, Burst.Kind.HACK_BLAST, Tier.IRON, ground.add(0, 0.2, 0), 0, 0);
            grow(player, Math.min(6, all.size()));
        });
        return (int) enemies(player, middle, 7.5).stream().limit(4).count();
    }

    /** Metal is what she holds on to. */
    private static boolean armoured(LivingEntity who) {
        if (who instanceof SecurityDrone || who instanceof IronGolem) return true;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) if (!who.getItemBySlot(slot).isEmpty()) return true;
        return false;
    }

    /** Six lumps of hot scrap, one after the other, at whoever is in front of you. */
    private int volley(ServerPlayer player) {
        List<LivingEntity> all = ahead(player, 26, 0.6).stream().limit(6).toList();
        if (all.isEmpty()) {
            refuse(player, "nobody");
            return -1;
        }
        for (int i = 0; i < 6; i++) {
            LivingEntity on = all.get(i % all.size());
            int side = i % 2 == 0 ? 1 : -1;
            after(1 + i * 4, () -> {
                if (!on.isAlive() || on.level() != player.level()) return;
                ServerLevel level = player.level();
                Vec3 right = Vec3.directionFromRotation(0, player.getYRot() + 90), from = player.getEyePosition().add(right.scale(side * 1.3)).add(0, 0.7, 0), way = SmartAim.middle(on).subtract(from);
                double far = way.length();
                Burst.spawn(level, Burst.Kind.SCRAP, Tier.IRON, from, (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG), (float) (-Math.asin(Math.clamp(way.y / far, -1, 1)) * Mth.RAD_TO_DEG), (float) far);
                hum(player, ModSounds.GUEST_THROW.get(), 0.9F, 0.9F + 0.05F * (on.getId() % 5));
                after(FLIGHT, () -> {
                    if (!on.isAlive()) return;
                    hit(player, on, 7, false);
                    Vec3 push = way.multiply(1, 0, 1).normalize();
                    move(on, on.getDeltaMovement().add(push.scale(Deck.tough(on) ? 0.1 : 0.45)).add(0, 0.12, 0));
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA, on.getX(), on.getY(0.6), on.getZ(), 5, 0.2, 0.2, 0.2, 0);
                    hum(level, on.position(), ModSounds.GUEST_CLANG.get(), 0.9F, 0.9F + 0.04F * (level.getRandom().nextInt(6)));
                });
            });
        }
        return Math.min(3, all.size());
    }
    /** How long a lump of scrap is in the air, in ticks. */
    public static final int FLIGHT = 6;

    /** Carries you through three enemies faster than they can turn around, and puts you back where you were. */
    private int threefold(ServerPlayer player) {
        List<LivingEntity> all = ahead(player, 20, 0.35).stream().limit(3).toList();
        if (all.isEmpty()) {
            refuse(player, "nobody");
            return -1;
        }
        Vec3 home = player.position();
        dancing = true;
        for (int i = 0; i < 3; i++) {
            LivingEntity on = all.get(i % all.size());
            after(2 + i * 6, () -> {
                if (!on.isAlive() || on.level() != player.level()) return;
                step(player, on);
                float blade = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
                hit(player, on, 9 + Math.min(12, blade) * 0.6F, true);
                player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                Burst.spawn(player.level(), Burst.Kind.ARMS, Tier.COPPER, SmartAim.middle(on), player.getYRot(), 0);
                hum(player, ModSounds.GUEST_CUT.get(), 1, 0.9F + 0.1F * player.getRandom().nextFloat());
            });
        }
        after(22, () -> {
            go(player, home);
            dancing = false;
        });
        return all.size();
    }

    /** Beside someone, wherever there is room to stand. */
    private void step(ServerPlayer player, LivingEntity on) {
        Vec3 from = player.position();
        double away = on.getBbWidth() / 2 + 0.9, first = Mth.atan2(from.z - on.getZ(), from.x - on.getX());
        for (int i = 0; i < 8; i++) {
            double angle = first + Math.PI + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 4;
            Vec3 at = on.position().add(Math.cos(angle) * away, 0.05, Math.sin(angle) * away);
            if (!player.level().noCollision(player, player.getBoundingBox().move(at.subtract(from)))) continue;
            go(player, at);
            return;
        }
    }

    private static void go(ServerPlayer player, Vec3 to) {
        if (!player.isAlive()) return;
        Vec3 from = player.position();
        streak(player.level(), from.add(0, 1, 0), to.add(0, 1, 0));
        player.teleportTo(to.x, to.y, to.z);
        player.resetFallDistance();
    }

    private static void streak(ServerLevel level, Vec3 from, Vec3 to) {
        var dust = new net.minecraft.core.particles.DustParticleOptions(0xFFB04A, 0.6F);
        int steps = (int) Math.min(50, from.distanceTo(to) * 3);
        for (int i = 5; i < steps; i++) { // not right in front of your eyes
            Vec3 at = from.lerp(to, i / (double) steps);
            level.sendParticles(i % 5 == 0 ? net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK : dust, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
        }
    }

    /** One beat of her fighting for you: she goes for whoever is closest. */
    private void drive(ServerPlayer player) {
        int beat = left[Power.TAKEOVER.ordinal()];
        List<LivingEntity> all = enemies(player, player.position().add(0, 1, 0), 12);
        if (all.isEmpty()) return;
        LivingEntity on = all.stream().filter(player::hasLineOfSight).findFirst().orElse(all.getFirst());
        Vec3 way = on.position().subtract(player.position());
        double far = way.horizontalDistance() - on.getBbWidth() / 2;
        if (far > 1.8) {
            Vec3 speed = way.multiply(1, 0, 1).normalize().scale(Math.min(1.1, 0.3 + far * 0.14));
            double up = player.onGround() ? way.y > 0.9 ? 0.48 : 0 : Math.clamp(player.getKnownMovement().y * 0.98 - 0.08, -1.5, 0.42); // the server doesn't know how fast a player falls, only how far they moved
            move(player, new Vec3(speed.x, up, speed.z));
        }
        if (beat % 8 != 0 || far > 3.4) return;
        float blade = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        hit(player, on, 6 + Math.min(12, blade) * 0.5F, true);
        player.swing(beat % 16 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        Burst.spawn(player.level(), Burst.Kind.SLASH, Tier.COPPER, SmartAim.middle(on), (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG), 0);
        hum(player, ModSounds.GUEST_CUT.get(), 0.8F, 0.95F + 0.15F * player.getRandom().nextFloat());
    }

    // ---- The Lampguard -----------------------------------------------------------------------------------------------

    /** Counts the metal around you, and in your bag. The bag pays with up to 12 iron ingots, the world keeps everything. */
    private int lampguard(ServerPlayer player) {
        AABB big = player.getBoundingBox();
        big = new AABB(player.getX() - 0.47, player.getY() + 0.02, player.getZ() - 0.47, player.getX() + 0.47, player.getY() + 2.75, player.getZ() + 0.47);
        if (!player.level().noCollision(player, big)) {
            refuse(player, "low");
            return -1;
        }
        int found = 0;
        for (BlockPos at : BlockPos.betweenClosed(player.blockPosition().offset(-9, -4, -9), player.blockPosition().offset(9, 5, 9))) {
            var block = player.level().getBlockState(at);
            if (!block.isAir() && METAL.matcher(BuiltInRegistries.BLOCK.getKey(block.getBlock()).getPath()).find() && ++found >= 24) break;
        }
        for (int i = 0; i < player.getInventory().getContainerSize() && found < 24; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(Items.IRON_INGOT)) continue;
            int take = Math.min(stack.getCount(), (24 - found + 1) / 2);
            found += take * 2;
            if (!player.hasInfiniteMaterials()) stack.shrink(take);
        }
        metal = Math.min(1, 0.25F + found / 32F);
        shape(player, true);
        player.stopRiding();
        hum(player, ModSounds.GUEST_BUILD.get(), 1.3F, 1);
        Burst.spawn(player.level(), Burst.Kind.PULL, Tier.IRON, player.position().add(0, 1.4, 0), 0, 0, 4);
        Cyberware.giveGoal(player, "lampguard", "built");
        return 3;
    }
    private static final java.util.regex.Pattern METAL = java.util.regex.Pattern.compile("iron|steel|copper|anvil|rail|cauldron|hopper|chain|gold|lantern|vent|girder|scrap|piston|blast_furnace|stonecutter|netherite|machine|tech_bench|ripperdoc");

    private void shape(ServerPlayer player, boolean on) {
        set(player, Attributes.SCALE, on ? 0.5 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(player, Attributes.STEP_HEIGHT, on ? 0.6 : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.KNOCKBACK_RESISTANCE, on ? 1 : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ENTITY_INTERACTION_RANGE, on ? 1.2 : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.BLOCK_INTERACTION_RANGE, on ? 1.2 : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.ATTACK_DAMAGE, on ? 5 + 6 * metal : 0, AttributeModifier.Operation.ADD_VALUE);
    }
    private static void set(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> what, double amount, AttributeModifier.Operation how) {
        var attribute = player.getAttribute(what);
        if (attribute == null) return;
        attribute.removeModifier(BODY);
        if (amount != 0) attribute.addTransientModifier(new AttributeModifier(BODY, amount, how));
    }

    /** It falls apart around you, and whoever stands close gets some of it. */
    private void apart(ServerPlayer player) {
        left[Power.LAMPGUARD.ordinal()] = 0;
        shape(player, false);
        hum(player, ModSounds.GUEST_SLAM.get(), 1, 1.2F);
        Burst.spawn(player.level(), Burst.Kind.HACK_BLAST, Tier.IRON, player.position().add(0, 0.8, 0), 0, 0);
        for (LivingEntity on : enemies(player, player.position().add(0, 1, 0), 5)) shove(player, on, 8 * metal + 2, 1.1);
        body.changed = true;
    }

    private void shove(ServerPlayer player, LivingEntity on, float damage, double strong) {
        hit(player, on, damage, false);
        Vec3 way = on.position().subtract(player.position()).multiply(1, 0, 1);
        move(on, (way.lengthSqr() < 0.01 ? player.getLookAngle().multiply(1, 0, 1) : way).normalize().scale(strong * (Deck.tough(on) ? 0.25 : 1)).add(0, 0.38, 0));
    }

    private void walk(ServerPlayer player) {
        if (player.onGround()) {
            if (fell > 1.6) { // it comes down like a dropped safe
                hum(player, ModSounds.GUEST_SLAM.get(), 1.2F, 0.9F);
                Burst.spawn(player.level(), Burst.Kind.SLAM, Tier.COPPER, player.position().add(0, 0.1, 0), 0, 0);
                for (LivingEntity on : enemies(player, player.position().add(0, 0.5, 0), 5)) shove(player, on, 6 + 6 * metal, 0.8);
            }
            fell = 0;
        } else fell = Math.max(fell, player.fallDistance);
    }

    // ---- Every tick --------------------------------------------------------------------------------------------------

    void tick(ServerPlayer player) {
        age++;
        boolean big = left[Power.LAMPGUARD.ordinal()] > 0, fast = left[Power.OVERDRIVE.ordinal()] > 0, driving = left[Power.TAKEOVER.ordinal()] > 0;
        count();
        if (!later.isEmpty()) for (Later one : List.copyOf(later)) if (one.at <= age) {
            later.remove(one);
            if (player.isAlive()) one.what.run();
        }
        if (!carried) return;
        if (body.psychosis && big) apart(player);
        else if (big && left[Power.LAMPGUARD.ordinal()] == 0) apart(player);
        else if (big) {
            if (!player.getAttribute(Attributes.SCALE).hasModifier(BODY)) shape(player, true); // you came back into the game
            walk(player);
        }
        if (driving) {
            if (body.psychosis) left[Power.TAKEOVER.ordinal()] = 0;
            else drive(player);
        }
        if ((fast || driving) && age % 3 == 0) player.level().sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(0.6), player.getZ(), 1, 0.35, 0.6, 0.35, 0.02);
        if (left[Power.OVERDRIVE.ordinal()] > 0 != fast || left[Power.TAKEOVER.ordinal()] > 0 != driving) body.changed = true;
        if (age % 20 != 0) return;
        if (seen == null || seen.isRemoved() || seen.level() != player.level()) {
            if (seen != null) seen.discard();
            seen = Ashwing.beside(player);
        }
        if (player.getHealth() < player.getMaxHealth() * 0.3F && age - lowAt > 1800) {
            lowAt = age;
            say(player, "low");
        }
        if (age - saidAt > 6000 && player.getRandom().nextInt(60) == 0) say(player, player.level().getMaxLocalRawBrightness(player.blockPosition()) < 4 ? "dark" : "quiet");
    }

    void gone() {
        if (seen != null) seen.discard();
        seen = null;
    }

    // ---- Asked by the rest of the mod --------------------------------------------------------------------------------

    /** Nobody else gets into a head she already lives in. Says whether she stopped it. */
    boolean guards(ServerPlayer player) {
        if (!carried || iceRest > 0 || body.psychosis) return false;
        iceRest = ICE_REST;
        body.changed = true;
        Cyberware.play(player, ModSounds.ICE.get(), 0.8F);
        say(player, "ice");
        LivingEntity by = player.getLastHurtByMob();
        if (by != null && by.isAlive() && by.distanceTo(player) < 24 && Quiet.mayHurt(player, by)) {
            streak(player.level(), player.getEyePosition(), SmartAim.middle(by));
            hit(player, by, 6, false);
        }
        return true;
    }

    /** She talks a machine into giving you something. Says whether it did. */
    public boolean snack(ServerPlayer player) {
        if (!carried || body.psychosis) return false;
        if (snackRest > 0) return false;
        snackRest = SNACK_REST;
        body.changed = true;
        say(player, "snack");
        grow(player, 2);
        return true;
    }

    private float dealt(ServerPlayer player, LivingEntity on, DamageSource source, float amount) {
        if (!own && left(Power.LAMPGUARD) > 0 && source.getDirectEntity() == player) { // a fist the size of a door
            for (LivingEntity near : enemies(player, SmartAim.middle(on), 2.6)) if (near != on) shove(player, near, amount * 0.55F / power(), 0.7);
            Vec3 way = on.position().subtract(player.position()).multiply(1, 0, 1).normalize();
            after(1, () -> move(on, way.scale(Deck.tough(on) ? 0.3 : 1.3).add(0, 0.4, 0)));
            Burst.spawn(player.level(), Burst.Kind.PUNCH, Tier.COPPER, SmartAim.middle(on), player.getYRot(), player.getXRot());
            hum(player, ModSounds.GUEST_CLANG.get(), 1, 0.7F);
        }
        return left(Power.OVERDRIVE) > 0 ? amount * DAMAGE : amount;
    }

    private float taken(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        if (dancing) return 0;
        if (left(Power.LAMPGUARD) > 0) {
            if (source.is(DamageTypeTags.IS_FALL)) return 0;
            amount *= Mth.lerp(metal, THIN, PLATED);
        }
        return left(Power.TAKEOVER) > 0 ? amount * TAKEOVER_LEFT : amount;
    }

    static void listen() {
        LivingHurtEvent.BUS.addListener((LivingHurtEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && Cyberware.of(player).guest.carried) event.setAmount(Cyberware.of(player).guest.taken(event.getSource(), event.getAmount()));
            if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity() && event.getAmount() > 0) {
                Guest guest = Cyberware.of(player).guest;
                if (guest.carried) event.setAmount(guest.dealt(player, event.getEntity(), event.getSource(), event.getAmount()));
            }
        });
        LivingDeathEvent.BUS.addListener((LivingDeathEvent event) -> {
            if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player || !SmartAim.isEnemy(event.getEntity())) return;
            Guest guest = Cyberware.of(player).guest;
            if (!guest.carried) return;
            boolean boss = Quiet.boss(event.getEntity());
            guest.grow(player, boss ? 20 : 1);
            if (boss) guest.after(30, () -> guest.say(player, "boss"));
        });
    }
}
