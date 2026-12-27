package com.chromeneon.cyberware;

import com.chromeneon.entity.Burst;
import com.chromeneon.mob.Fighter;
import com.chromeneon.mob.Fixer;
import com.chromeneon.mob.SecurityDrone;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.SmartAim;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Runs the quickhacks of a Cyberdeck, and keeps them going on whoever they were used on. Server only, apart from the aiming. */
public final class Deck {
    private static final float CONE = 7; // degrees around your crosshair
    private static final int MOST_AT_ONCE = 8; // for hacks that reach a whole crowd

    /** A hack at work on someone. */
    private static final class Running {
        final ServerPlayer by;
        final LivingEntity on;
        final Hack hack;
        final float power;
        int left, jumps;
        Vec3 place; // where it sends someone

        Running(ServerPlayer by, LivingEntity on, Hack hack, float power, int left) {
            this.by = by;
            this.on = on;
            this.hack = hack;
            this.power = power;
            this.left = left;
        }
    }
    private static final List<Running> RUNNING = new ArrayList<>();

    /** A hack on its way into someone. The ones for the same enemy wait for each other. */
    private static final class Upload {
        final ServerPlayer by;
        final LivingEntity on;
        final Hack hack;
        final float power;
        final int price;
        int left = -1;

        Upload(ServerPlayer by, LivingEntity on, Hack hack, float power, int price) {
            this.by = by;
            this.on = on;
            this.hack = hack;
            this.power = power;
            this.price = price;
        }
    }
    private static final List<Upload> UPLOADS = new ArrayList<>();
    /** Who a player has found with a Ping or a scan, and until when. */
    private static final java.util.Map<java.util.UUID, java.util.Map<Integer, Long>> FOUND = new java.util.HashMap<>();
    private static boolean echo; // a hit from Feedback Loop, which must not start another one

    private Deck() {}

    // ---- Aiming and paying -------------------------------------------------------------------------------------------

    /** Who a hack would hit. Your screen and the server use the same rule. */
    public static LivingEntity target(Player player, Tier deck) {
        LivingEntity found = SmartAim.find(player, player.getYRot(), player.getXRot(), Stats.deckReach(deck) * (far(player) ? 2 : 1), CONE);
        return found instanceof Fixer || found instanceof Player other && !player.canHarmPlayer(other) ? null : found;
    }

    /** Set by the client when the game starts: whether your own Overclock runs. */
    public static java.util.function.BooleanSupplier overclockedHere = () -> false;
    private static boolean far(Player player) {
        Skills skills = Skills.of(player);
        return skills != null && skills.rank(Skill.NETRUNNER, 60) && (player instanceof ServerPlayer ? on(player, Hack.OVERCLOCK) : overclockedHere.getAsBoolean());
    }

    /** Bosses can be hurt and slowed down, but their minds are too strong to be switched off or taken over. */
    public static boolean tough(LivingEntity who) { return who.typeHolder().is(Quiet.BOSSES); }
    private static boolean mindOnly(Hack hack) { return switch (hack) { case CYBERPSYCHOSIS, TAKE_CONTROL, MEMORY_WIPE, WHITE_FLAG -> true; default -> false; }; }

    /** These steer what a mob does, so they would do nothing to a player. */
    private static boolean forMobs(Hack hack) { return mindOnly(hack) || hack == Hack.WHISTLE || hack == Hack.DISTRACT_ENEMIES || hack == Hack.REQUEST_BACKUP; }

    private static boolean no(ServerPlayer player, String why, Hack hack) {
        Cyberware.play(player, ModSounds.HACK_FAIL.get(), 0.6F);
        player.sendOverlayMessage(Component.translatable("hud.chromeneon.hack." + why, hack == null ? Component.keybind("key.chromeneon.quickhacks") : hack.title()).withColor(0xFF4D5E));
        return false;
    }

    /** Says whether it did anything. */
    static boolean hack(ServerPlayer player, Cyberware body) {
        Tier deck = body.tier(ImplantType.CYBERDECK);
        if (deck == null || body.psychosis) return false;
        Hack hack = body.chosen();
        if (hack == null) return no(player, "none", null);
        LivingEntity target = hack.alone() ? player : target(player, deck);
        if (target == null) return no(player, "nobody", hack);
        if (tough(target) && mindOnly(hack) || target != player && target instanceof Player && forMobs(hack)) return no(player, "tough", hack);
        Perks perk = body.skills.perk;
        boolean own = hack == Hack.OVERCLOCK && perk.ownOverclock();
        if (own && perk.overclockRest > 0) return no(player, "rest", hack);
        List<Upload> before = UPLOADS.stream().filter(u -> u.by == player && u.on == target).toList();
        if (before.size() >= perk.queue()) return no(player, "busy", hack);
        int ram = perk.close(perk.price(hack, target, target != player && count(player, target) > 0, pinged(player, target), before.size(), before.stream().noneMatch(u -> u.hack.group == hack.group)), hack.alone() ? 100 : player.distanceTo(target));
        float missing = Math.max(0, ram - body.ram), blood = Hack.OVERCLOCK_PRICE * perk.bloodPrice();
        if (missing > 0 && (!on(player, Hack.OVERCLOCK) || player.getHealth() <= Math.ceil(missing) * blood)) return no(player, "ram", hack);
        body.ram = Math.max(0, body.ram - ram);
        float price = (float) Math.ceil(missing) * blood + (body.has(ImplantType.CYBERDECK, Augment.HOT_WIRE) ? Augment.HOT_PRICE : 0) + (hack == Hack.BLACKWALL_GATEWAY ? Hack.WALL_PRICE : 0);
        if (price > 0) Cyberware.pay(player, price);
        ServerLevel level = player.level();
        Cyberware.play(player, sound(hack), 0.8F);
        if (target != player) {
            Vec3 look = player.getLookAngle(), hand = player.getEyePosition().add(look.scale(1.3)).add(look.z * -0.45, -0.45, look.x * 0.45); // beside your view, not in it
            line(level, hand, SmartAim.middle(target), hack);
            if (hack.group != Hack.Group.COVERT) body.quiet.reveal(player); // covert ones don't give you away
            com.chromeneon.mob.Jobs.did(player, com.chromeneon.mob.Job.Kind.HACKS, 1);
            if (target instanceof ServerPlayer other) {
                if (Cyberware.of(other).ice(other)) return true; // stopped by their Self-ICE
                other.sendOverlayMessage(Component.translatable("hud.chromeneon.hack.you", player.getDisplayName(), hack.title()).withColor(hack.group.colour));
            }
        }
        body.skills.learn(player, Skill.NETRUNNER, hack.ram * 1.5F);
        float power = Stats.deckPower(deck) * perk.hackPower(player, target, hack, before.size());
        if (own) {
            perk.overclockRest = Perks.OVERCLOCK_REST;
            perk.overclocked(player);
        }
        if (target == player || Skills.paused) {
            if (target != player) halo(level, target, hack);
            run(player, body, target, hack, power);
            return true;
        }
        UPLOADS.add(new Upload(player, target, hack, power, ram));
        body.queued = (int) UPLOADS.stream().filter(u -> u.by == player).count() - 1;
        return true;
    }

    private static void upload() {
        for (Upload u : List.copyOf(UPLOADS)) {
            if (!UPLOADS.contains(u)) continue;
            Cyberware body = Cyberware.of(u.by);
            if (!u.on.isAlive() || u.on.isRemoved() || u.by.isRemoved() || !u.by.isAlive() || u.by.level() != u.on.level()) {
                UPLOADS.remove(u);
                if (u.by.isAlive() && !u.by.isRemoved() && body.skills.has(Perk.DATA_RECYCLER)) {
                    body.ram = Math.min(body.ramLimit(), body.ram + u.price * 0.8F);
                    body.changed = true;
                }
            } else {
                List<Upload> same = UPLOADS.stream().filter(other -> other.by == u.by && other.on == u.on).toList();
                if (same.getFirst() != u) continue; // not its turn yet
                if (u.left < 0) {
                    int place = Math.min(2, count(u.by, u.on) > 0 && same.size() == 1 ? 1 : 0);
                    u.left = Math.max(1, body.skills.perk.upload(u.hack, place, same.size()));
                    Network.hacked(u.on, u.hack, -u.left);
                }
                if (--u.left > 0) continue;
                UPLOADS.remove(u);
                halo(u.by.level(), u.on, u.hack);
                Cyberware.play(u.by, sound(u.hack), 0.4F);
                run(u.by, body, u.on, u.hack, u.power);
                if (body.skills.perk.spills(u.by)) enemies(u.by, u.on, 8).stream().findFirst().ifPresent(near -> {
                    line(u.by.level(), SmartAim.middle(u.on), SmartAim.middle(near), u.hack);
                    run(u.by, body, near, u.hack, u.power);
                });
                body.skills.perk.traced(u.by, u.on);
            }
            body.queued = Math.max(0, (int) UPLOADS.stream().filter(other -> other.by == u.by).count() - 1);
        }
    }

    // ---- Asked by the perks ------------------------------------------------------------------------------------------

    /** How many quickhacks of this player work on someone. */
    static int count(ServerPlayer by, LivingEntity on) {
        int many = 0;
        for (Running r : RUNNING) if (r.on == on && r.by == by) many++;
        return many;
    }
    /** The RAM of all of them. */
    static int cost(ServerPlayer by, LivingEntity on) {
        int all = 0;
        for (Running r : RUNNING) if (r.on == on && r.by == by) all += r.hack.ram;
        return all;
    }
    /** How many still wait to go through. */
    static int waiting(ServerPlayer by, LivingEntity on) { return (int) UPLOADS.stream().filter(u -> u.by == by && u.on == on).count(); }
    static boolean pinged(ServerPlayer by, LivingEntity on) {
        var found = FOUND.get(by.getUUID());
        return found != null && found.getOrDefault(on.getId(), 0L) > by.level().getGameTime();
    }
    /** A scan found these. */
    static void noticed(ServerPlayer player, int found) {
        if (found > 0) find(player, player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(Stats.scanRange(Cyberware.of(player).tier(ImplantType.KIROSHI))), mob -> mob.isAlive() && SmartAim.isEnemy(mob)), 200);
    }
    private static void find(ServerPlayer player, List<LivingEntity> who, int ticks) {
        var found = FOUND.computeIfAbsent(player.getUUID(), id -> new java.util.HashMap<>());
        long until = player.level().getGameTime() + ticks;
        found.values().removeIf(old -> old < until - ticks);
        for (LivingEntity one : who) found.put(one.getId(), until);
    }
    /** Something comes back to whoever tried to jam you. */
    static void answer(ServerPlayer player, LivingEntity on) {
        line(player.level(), player.getEyePosition(), SmartAim.middle(on), Hack.SHORT_CIRCUIT);
        hurt(player, on, Hack.SHORT * Stats.deckPower(Cyberware.of(player).tier(ImplantType.CYBERDECK)));
    }

    private static SoundEvent sound(Hack hack) {
        return (switch (hack.group) { case COMBAT -> ModSounds.HACK_COMBAT; case CONTROL -> ModSounds.HACK_CONTROL; case COVERT -> ModSounds.HACK_COVERT; case ULTIMATE -> ModSounds.HACK_ULTIMATE; }).get();
    }

    // ---- What each one does ------------------------------------------------------------------------------------------

    private static void run(ServerPlayer player, Cyberware body, LivingEntity target, Hack hack, float power) {
        ServerLevel level = player.level();
        switch (hack) {
            case SHORT_CIRCUIT -> {
                hurt(player, target, Hack.SHORT * power * (target instanceof SecurityDrone ? 2 : 1));
                give(player, target, MobEffects.SLOWNESS, 40, 4);
                give(player, target, MobEffects.WEAKNESS, 40, 1);
                puff(level, target, ParticleTypes.ELECTRIC_SPARK, 26, 0.5);
            }
            case CRYO_FLUSH -> {
                target.clearFire();
                hurt(player, target, Hack.COLD * power);
                give(player, target, MobEffects.SLOWNESS, start(player, target, hack, power).left, 2);
                puff(level, target, ParticleTypes.SNOWFLAKE, 30, 0.08);
            }
            case CONTAGION -> start(player, target, hack, power).jumps = 2 + Math.round(power);
            case SYNAPSE_BURNOUT -> {
                hurt(player, target, power * (Hack.BURNOUT + Math.min(Hack.BURNOUT_MOST, (target.getMaxHealth() - target.getHealth()) * Hack.BURNOUT_MISSING)));
                puff(level, target, ParticleTypes.SOUL_FIRE_FLAME, 26, 0.09);
            }
            case CHAIN_LIGHTNING -> chain(player, target, power);
            case REPULSE -> {
                push(player, target, 1);
                hurt(player, target, Hack.PUSH * power);
                around(player, target, 3, near -> push(player, near, 0.7));
                Burst.spawn(level, Burst.Kind.HACK_WAVE, group(hack), SmartAim.middle(target), player.getYRot(), 0);
            }
            case MAGNET -> {
                Vec3 way = player.position().subtract(target.position());
                double far = Math.max(0.1, way.horizontalDistance()), pull = Math.clamp(far * 0.15, 0.2, 2.2) * (tough(target) ? 0.35 : 1);
                move(target, new Vec3(way.x / far * pull, 0.32 + Math.clamp(way.y * 0.08, 0, 0.5), way.z / far * pull));
            }
            case SONIC_SHOCK -> {
                around(player, target, Hack.SONIC_REACH, near -> start(player, near, hack, power));
                start(player, target, hack, power);
                hurt(player, target, Hack.SONIC * power);
                Burst.spawn(level, Burst.Kind.HACK_WAVE, group(hack), SmartAim.middle(target), 0, 0);
            }
            case SOFT_TARGET -> {
                around(player, target, Hack.SOFT_REACH, near -> start(player, near, hack, power));
                start(player, target, hack, power);
            }
            case REBOOT_OPTICS -> {
                give(player, target, MobEffects.BLINDNESS, start(player, target, hack, power).left, 0);
                puff(level, target, ParticleTypes.GLOW_SQUID_INK, 14, 0.05);
            }
            case CRIPPLE_MOVEMENT -> give(player, target, MobEffects.SLOWNESS, start(player, target, hack, power).left, 9);
            case LAG_SPIKE -> give(player, target, MobEffects.SLOWNESS, start(player, target, hack, power).left, 3);
            case CYBERWARE_MALFUNCTION -> {
                if (target instanceof ServerPlayer other) Cyberware.of(other).jam(other);
                start(player, target, hack, power);
                puff(level, target, ParticleTypes.ELECTRIC_SPARK, 16, 0.3);
            }
            case PING -> {
                find(player, level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(Hack.PING_REACH), mob -> mob.isAlive() && SmartAim.isEnemy(mob)), hack.time);
                Network.pinged(player, level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(Hack.PING_REACH), mob -> mob.isAlive() && SmartAim.isEnemy(mob)).stream().mapToInt(LivingEntity::getId).limit(128).toArray(), hack.time);
                Burst.spawn(level, Burst.Kind.HACK_WAVE, group(hack), player.position().add(0, 0.1, 0), 0, 0);
            }
            case WHISTLE -> send(player, target, hack, power, player.position());
            case DISTRACT_ENEMIES -> {
                Vec3 way = target.position().subtract(player.position()).multiply(1, 0, 1), place = target.position().add((way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).scale(12));
                around(player, target, Hack.DISTRACT_REACH, near -> send(player, near, hack, power, place));
                send(player, target, hack, power, place);
                level.playSound(null, place.x, place.y + 1, place.z, ModSounds.HACK_BEEP.get(), SoundSource.PLAYERS, 1, 0.7F);
            }
            case REQUEST_BACKUP -> {
                Vec3 place = target.position();
                around(player, target, Hack.BACKUP_REACH, near -> send(player, near, hack, power, place));
                send(player, target, hack, power, place);
            }
            case SYSTEM_COLLAPSE -> {
                if (!tough(target) && !(target instanceof Player) && target.getHealth() <= target.getMaxHealth() * Hack.COLLAPSE_BELOW) {
                    float all = target.getHealth();
                    target.setHealth(Math.min(all, 0.5F)); // armour doesn't help
                    hurt(player, target, Math.max(20, all));
                }
                else start(player, target, hack, power);
                puff(level, target, ParticleTypes.REVERSE_PORTAL, 50, 0.3);
            }
            case BLACKOUT -> {
                around(player, target, Hack.BLACKOUT_REACH, near -> start(player, near, hack, power));
                start(player, target, hack, power);
                Burst.spawn(level, Burst.Kind.HACK_BLAST, group(hack), SmartAim.middle(target), 0, 0);
            }
            case OVERCLOCK -> start(player, player, hack, power);
            case BLACKWALL_GATEWAY -> {
                start(player, target, hack, power);
                Burst.spawn(level, Burst.Kind.HACK_BLAST, Tier.NETHERITE, SmartAim.middle(target), 0, 0);
                Cyberware.giveGoal(player, "blackwall", "opened");
            }
            default -> start(player, target, hack, power);
        }
    }

    /** Lets a hack keep working on someone. Bosses shake off everything that stops them much sooner. */
    private static Running start(ServerPlayer by, LivingEntity on, Hack hack, float power) {
        int time = hack == Hack.REBOOT_OPTICS ? Math.round(hack.time * power) : hack.time;
        if ((tough(on) || on instanceof Player && on != by) && hack.group != Hack.Group.COMBAT && hack != Hack.MELTDOWN && hack != Hack.BLACKWALL_GATEWAY && hack != Hack.SOFT_TARGET) time = Math.round(time * Hack.TOUGH_TIME);
        time = Math.round(time * Cyberware.of(by).skills.perk.hackTime(by, on, hack));
        RUNNING.removeIf(r -> r.on == on && r.hack == hack);
        Running next = new Running(by, on, hack, power, time);
        RUNNING.add(next);
        Network.hacked(on, hack, time);
        if (on instanceof Creeper creeper && still(creeper)) creeper.setSwellDir(-1);
        if (on instanceof Player && on != by && still(on)) {
            give(by, on, MobEffects.SLOWNESS, time, 9);
            if (hack == Hack.SHUTDOWN || hack == Hack.BLACKOUT) give(by, on, MobEffects.BLINDNESS, time, 0);
        }
        return next;
    }

    private static void send(ServerPlayer by, LivingEntity on, Hack hack, float power, Vec3 place) {
        Running next = start(by, on, hack, power);
        next.place = place;
        if (on instanceof Mob mob) mob.setTarget(null);
    }

    private static void stop(Running r) {
        RUNNING.remove(r);
        Network.hacked(r.on, r.hack, 0);
    }

    private static void chain(ServerPlayer by, LivingEntity first, float power) {
        List<LivingEntity> done = new ArrayList<>();
        LivingEntity at = first;
        float damage = Hack.CHAIN * power;
        while (at != null && done.size() < Hack.CHAIN_MOST) {
            hurt(by, at, damage);
            puff(by.level(), at, ParticleTypes.ELECTRIC_SPARK, 16, 0.4);
            done.add(at);
            damage *= Hack.CHAIN_NEXT;
            LivingEntity from = at, next = null;
            for (LivingEntity near : enemies(by, from, Hack.CHAIN_REACH)) if (!done.contains(near) && (next == null || near.distanceToSqr(from) < next.distanceToSqr(from))) next = near;
            if (next != null) line(by.level(), SmartAim.middle(from), SmartAim.middle(next), Hack.CHAIN_LIGHTNING);
            at = next;
        }
    }

    // ---- Every tick --------------------------------------------------------------------------------------------------

    private static void tick(Running r) {
        r.left--;
        ServerLevel level = r.by.level();
        if (still(r.on)) hold(r.on);
        switch (r.hack) {
            case OVERHEAT -> {
                r.on.igniteForTicks(10);
                if (r.left % 20 == 10) hurt(r.by, r.on, Hack.BURN * r.power);
                if (r.left % 4 == 0) puff(level, r.on, ParticleTypes.SMALL_FLAME, 3, 0.02);
            }
            case CRYO_FLUSH -> {
                r.on.setTicksFrozen(r.on.getTicksRequiredToFreeze() - 1); // looks frozen, but only the hack does the damage
                if (r.left % 20 == 10) hurt(r.by, r.on, Hack.COLD_AFTER * r.power);
                if (r.left % 4 == 0) puff(level, r.on, ParticleTypes.SNOWFLAKE, 2, 0.01);
            }
            case BRAIN_WORM -> {
                if (r.left % 20 == 10) hurt(r.by, r.on, Hack.WORM * r.power);
                if (r.left % 10 == 0) puff(level, r.on, dust(r.hack), 3, 0);
            }
            case LEECH -> {
                if (r.left % 20 != 10) return;
                float before = r.on.getHealth();
                hurt(r.by, r.on, Hack.DRAIN * r.power);
                r.by.heal(Math.max(0, before - r.on.getHealth()) * Hack.DRAIN_HEAL);
                line(level, SmartAim.middle(r.on), r.by.position().add(0, 1, 0), r.hack);
            }
            case CONTAGION -> {
                if (r.left % 20 == 10) hurt(r.by, r.on, Hack.PLAGUE * r.power);
                if (r.left % 5 == 0) puff(level, r.on, ParticleTypes.ITEM_SLIME, 3, 0.02);
                if (r.left != 80 || r.jumps <= 0) return;
                for (LivingEntity near : enemies(r.by, r.on, 6)) {
                    if (r.jumps <= 0) return;
                    if (on(near, Hack.CONTAGION)) continue;
                    line(level, SmartAim.middle(r.on), SmartAim.middle(near), r.hack);
                    start(r.by, near, Hack.CONTAGION, r.power).jumps = --r.jumps;
                }
            }
            case DEADFALL -> {
                if (r.left > 12) move(r.on, new Vec3(0, tough(r.on) ? 0.05 : 0.24, 0));
                else if (r.left == 12) move(r.on, new Vec3(0, -1.9, 0));
                r.on.resetFallDistance();
                if (r.left != 6) return;
                hurt(r.by, r.on, Hack.FALL * r.power);
                Burst.spawn(level, Burst.Kind.HACK_WAVE, group(r.hack), r.on.position().add(0, 0.2, 0), 0, 0);
                level.playSound(null, r.on.getX(), r.on.getY(), r.on.getZ(), ModSounds.HACK_BLAST.get(), SoundSource.PLAYERS, 0.6F, 1.3F);
            }
            case DETONATE_GRENADE -> {
                if (r.left % 8 == 0 && r.left > 0) level.playSound(null, r.on.getX(), r.on.getY(), r.on.getZ(), ModSounds.HACK_BEEP.get(), SoundSource.PLAYERS, 1, 1.6F - r.left * 0.02F);
                if (r.left == 0) blast(r, Hack.GRENADE, Hack.GRENADE_REACH);
            }
            case MELTDOWN -> {
                if (r.left % 20 == 10) hurt(r.by, r.on, Hack.MELT * r.power);
                puff(level, r.on, r.left % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, 2, 0.04);
                if (r.left == 0) blast(r, Hack.MELT_BLAST, Hack.MELT_REACH);
            }
            case REBOOT_OPTICS -> {
                if (r.on instanceof Mob mob && mob.getTarget() != null) mob.setTarget(null);
                if (r.left % 5 == 0) puff(level, r.on, ParticleTypes.GLOW, 2, 0.02);
            }
            case CRIPPLE_MOVEMENT -> hold(r.on);
            case MEMORY_WIPE, WHITE_FLAG -> { if (r.on instanceof Mob mob && mob.getTarget() instanceof Player) mob.setTarget(null); }
            case WHISTLE, DISTRACT_ENEMIES, REQUEST_BACKUP -> {
                if (!(r.on instanceof Mob mob) || r.left % 5 != 0) return;
                if (mob.getTarget() instanceof Player) mob.setTarget(null);
                if (mob instanceof SecurityDrone drone) drone.flyTo(r.place.add(0, 2, 0));
                else if (mob.distanceToSqr(r.place) > 4) mob.getNavigation().moveTo(r.place.x, r.place.y, r.place.z, 1.15);
            }
            case CYBERPSYCHOSIS, TAKE_CONTROL -> {
                if (r.left % 6 == 0) puff(level, r.on, r.hack == Hack.TAKE_CONTROL ? dust(r.hack) : ParticleTypes.CRIMSON_SPORE, 2, 0.02);
                if (r.left % 10 == 0 && r.on instanceof Mob mob) turn(r, mob);
            }
            case BLACKWALL_GATEWAY -> {
                if (r.left % 3 == 0) puff(level, r.on, new DustParticleOptions(0xFF1030, 1.4F), 6, 0);
                if (r.left % 10 != 5) return;
                hurt(r.by, r.on, Hack.WALL * r.power);
                if (r.left != 105 || r.jumps != 0) return; // it breaks through to everyone around the first one
                for (LivingEntity near : enemies(r.by, r.on, Hack.WALL_REACH)) if (!on(near, r.hack)) {
                    line(level, SmartAim.middle(r.on), SmartAim.middle(near), r.hack);
                    start(r.by, near, r.hack, r.power).jumps = 1;
                }
            }
            case SONIC_SHOCK, SHUTDOWN, SYSTEM_COLLAPSE, BLACKOUT -> { if (r.left % 6 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, r.on.getX(), r.on.getY(1.05), r.on.getZ(), 2, 0.2, 0.1, 0.2, 0.05); }
            default -> {}
        }
    }

    /** It fights its own side now. Under your control it also goes for whoever is after you, and stays close to you. */
    private static void turn(Running r, Mob mob) {
        LivingEntity prey = null;
        double best = Double.MAX_VALUE;
        LivingEntity middle = r.hack == Hack.TAKE_CONTROL ? r.by : mob;
        for (LivingEntity near : r.by.level().getEntitiesOfClass(LivingEntity.class, middle.getBoundingBox().inflate(14))) {
            if (near == mob || !(near instanceof Mob other) || !SmartAim.isEnemy(near) || !near.isAlive() || on(near, r.hack)) continue;
            double score = middle.distanceToSqr(near) - (r.hack == Hack.TAKE_CONTROL && other.getTarget() == r.by ? 400 : 0);
            if (score < best) {
                best = score;
                prey = near;
            }
        }
        mob.setTarget(prey);
        if (prey instanceof Mob other && other.getTarget() == null) other.setTarget(mob);
        if (prey == null && r.hack == Hack.TAKE_CONTROL && mob.distanceToSqr(r.by) > 16) mob.getNavigation().moveTo(r.by, 1.1);
    }

    /** Hurts everyone close by, less towards the edge. It never breaks blocks and never hurts you. */
    private static void blast(Running r, float damage, int reach) {
        ServerLevel level = r.by.level();
        Vec3 at = SmartAim.middle(r.on);
        Burst.spawn(level, Burst.Kind.HACK_BLAST, Tier.COPPER, at, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.5, 0.4, 0.5, 0);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 40, 0.3, 0.3, 0.3, 0.16);
        level.playSound(null, at.x, at.y, at.z, ModSounds.HACK_BLAST.get(), SoundSource.PLAYERS, 1.4F, 1);
        List<LivingEntity> all = new ArrayList<>(enemies(r.by, r.on, reach));
        for (LivingEntity near : all) {
            hurt(r.by, near, damage * r.power * (1 - 0.5F * Math.min(1, near.distanceTo(r.on) / reach)));
            Vec3 way = near.position().subtract(r.on.position()).multiply(1, 0, 1);
            if (way.lengthSqr() > 0.01) move(near, way.normalize().scale(tough(near) ? 0.2 : 0.7).add(0, 0.3, 0));
        }
        if (r.on.isAlive()) hurt(r.by, r.on, damage * r.power);
    }

    // ---- Small tools -------------------------------------------------------------------------------------------------

    /** Enemies near someone, nearest first and never too many. */
    private static List<LivingEntity> enemies(ServerPlayer by, LivingEntity at, double reach) {
        return by.level().getEntitiesOfClass(LivingEntity.class, at.getBoundingBox().inflate(reach)).stream()
                .filter(near -> near != at && Quiet.mayHurt(by, near) && SmartAim.isEnemy(near) && near.distanceTo(at) <= reach + 1)
                .sorted(java.util.Comparator.comparingDouble(near -> near.distanceToSqr(at))).limit(MOST_AT_ONCE).toList();
    }

    private static void around(ServerPlayer by, LivingEntity at, double reach, Consumer<LivingEntity> what) { enemies(by, at, reach).forEach(what); }

    private static void give(ServerPlayer by, LivingEntity on, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int time, int strength) {
        on.addEffect(new MobEffectInstance(effect, time, strength, false, false, on instanceof Player), by);
    }

    private static void hurt(ServerPlayer by, LivingEntity on, float amount) {
        on.damageCooldownTime = 0; // a hack doesn't get in the way of your other hits
        on.hurtServer(by.level(), new DamageSource(by.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.LIGHTNING_BOLT), by), amount);
        on.damageCooldownTime = 0;
    }

    private static void move(LivingEntity who, Vec3 speed) {
        who.setDeltaMovement(speed);
        who.syncVelocity = who.needsSync = true; // tells everyone, also a player's own computer
    }

    private static void push(ServerPlayer from, LivingEntity who, double strong) {
        Vec3 way = who.position().subtract(from.position()).multiply(1, 0, 1);
        move(who, (way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, from.getYRot()) : way.normalize()).scale(1.7 * strong * (tough(who) ? 0.3 : 1)).add(0, 0.42 * strong, 0));
    }

    /** Keeps someone on the spot. They can still fall. */
    private static void hold(LivingEntity who) {
        if (who instanceof Player) return; // the slowness does it for them
        Vec3 speed = who.getDeltaMovement();
        who.setDeltaMovement(0, Math.min(0, speed.y), 0);
        if (who instanceof Mob mob) mob.getNavigation().stop();
        if (who instanceof Creeper creeper) creeper.setSwellDir(-1);
    }

    private static Tier group(Hack hack) { return Tier.values()[hack.group.ordinal()]; }
    private static DustParticleOptions dust(Hack hack) { return new DustParticleOptions(hack == Hack.BLACKWALL_GATEWAY ? 0xFF1030 : hack.group.colour, 0.9F); }
    private static void halo(ServerLevel level, LivingEntity at, Hack hack) { Burst.spawn(level, Burst.Kind.HACK, hack == Hack.BLACKWALL_GATEWAY ? Tier.NETHERITE : group(hack), at.position().add(0, at.getBbHeight() * 0.5, 0), at.getId() * 37 % 360, 0); }

    private static void puff(ServerLevel level, LivingEntity at, ParticleOptions what, int count, double speed) {
        level.sendParticles(what, at.getX(), at.getY(0.55), at.getZ(), count, at.getBbWidth() * 0.35, at.getBbHeight() * 0.25, at.getBbWidth() * 0.35, speed);
    }

    private static void line(ServerLevel level, Vec3 from, Vec3 to, Hack hack) {
        int steps = (int) Math.min(60, from.distanceTo(to) * 3);
        for (int i = 2; i < steps; i++) {
            Vec3 at = from.lerp(to, i / (double) steps);
            level.sendParticles(i % 4 == 0 ? ParticleTypes.ELECTRIC_SPARK : dust(hack), at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0);
        }
    }

    // ---- Asked by the rest of the mod --------------------------------------------------------------------------------

    public static boolean on(LivingEntity who, Hack hack) {
        for (Running r : RUNNING) if (r.on == who && r.hack == hack) return true;
        return false;
    }

    /** Whether this one can't see anyone right now. */
    public static boolean blinded(LivingEntity mob) { return on(mob, Hack.REBOOT_OPTICS); }
    /** Whether this one attacks its own side right now. */
    public static boolean turned(LivingEntity mob) { return on(mob, Hack.CYBERPSYCHOSIS) || on(mob, Hack.TAKE_CONTROL); }

    /** Knocked out: it doesn't think, move or attack. */
    public static boolean still(LivingEntity mob) {
        if (RUNNING.isEmpty()) return false;
        for (Running r : RUNNING) if (r.on == mob && (r.hack == Hack.SONIC_SHOCK || r.hack == Hack.SHUTDOWN || r.hack == Hack.SYSTEM_COLLAPSE || r.hack == Hack.BLACKOUT || r.hack == Hack.DEADFALL)) return true;
        return false;
    }

    /** Knocks someone out for a moment, like a flash grenade does. Bosses shake it off much sooner. */
    public static void stun(ServerPlayer by, LivingEntity on, int ticks) { start(by, on, Hack.SONIC_SHOCK, 1).left = tough(on) ? Math.round(ticks * Hack.TOUGH_TIME) : ticks; }

    /** Puts a hack on someone without a deck. Ashwing does this. */
    static void force(ServerPlayer by, LivingEntity on, Hack hack, int ticks) {
        Running next = start(by, on, hack, 1);
        next.left = ticks;
        Network.hacked(on, hack, ticks);
        halo(by.level(), on, Hack.SOFT_TARGET);
    }

    /** Whether its weapon doesn't work. */
    public static boolean glitched(LivingEntity mob) { return !RUNNING.isEmpty() && on(mob, Hack.WEAPON_GLITCH); }
    /** Whether its implants don't work. */
    public static boolean broken(LivingEntity mob) { return !RUNNING.isEmpty() && on(mob, Hack.CYBERWARE_MALFUNCTION); }

    /** Whether a mob leaves this one alone because of a hack. */
    static boolean ignores(LivingEntity mob, LivingEntity target) {
        for (Running r : RUNNING) {
            if (r.on != mob) continue;
            switch (r.hack) {
                case REBOOT_OPTICS, SONIC_SHOCK, SHUTDOWN, SYSTEM_COLLAPSE, BLACKOUT -> { return true; }
                case CYBERPSYCHOSIS, TAKE_CONTROL, WHITE_FLAG, WHISTLE, DISTRACT_ENEMIES, REQUEST_BACKUP -> { if (target instanceof Player) return true; }
                case MEMORY_WIPE -> { if (target == r.by) return true; }
                default -> {}
            }
        }
        return false;
    }

    /** What is left of a hit after the hacks on both sides. */
    private static float changed(LivingEntity victim, LivingEntity by, float amount) {
        for (Running r : List.copyOf(RUNNING)) {
            if (r.on == by && by != victim) switch (r.hack) {
                case WEAPON_GLITCH, SONIC_SHOCK, SHUTDOWN, SYSTEM_COLLAPSE, BLACKOUT -> amount = 0;
                case LAG_SPIKE -> amount *= Hack.LAG_LEFT;
                default -> {}
            }
            if (r.on != victim) continue;
            switch (r.hack) {
                case SOFT_TARGET -> amount *= Hack.SOFT;
                case CYBERWARE_MALFUNCTION -> amount *= Hack.SOFT; // plating without power
                case SHUTDOWN -> { // the first hit wakes it up, and it never saw it coming
                    amount *= Hack.SHUT_FIRST;
                    stop(r);
                }
                case MEMORY_WIPE, WHISTLE, DISTRACT_ENEMIES -> { if (by instanceof Player && amount > 0) stop(r); }
                default -> {}
            }
        }
        return amount;
    }

    static void listen() {
        TickEvent.ServerTickEvent.Post.BUS.addListener((TickEvent.ServerTickEvent.Post event) -> {
            if (!UPLOADS.isEmpty()) upload();
            if (RUNNING.isEmpty()) return;
            for (Running r : List.copyOf(RUNNING)) {
                if (!RUNNING.contains(r)) continue;
                if (!r.on.isAlive() || r.on.isRemoved() || r.by.isRemoved() || r.by.level() != r.on.level()) stop(r);
                else {
                    tick(r);
                    if (r.left <= 0) RUNNING.remove(r); // everyone's own screen counts along
                }
            }
        });
        LivingHurtEvent.BUS.addListener((LivingHurtEvent event) -> {
            if (!RUNNING.isEmpty()) event.setAmount(changed(event.getEntity(), event.getSource().getEntity() instanceof LivingEntity by ? by : null, event.getAmount()));
        });
        LivingDamageEvent.BUS.addListener((LivingDamageEvent event) -> {
            if (RUNNING.isEmpty() || echo || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof LivingEntity by) || by == event.getEntity()) return;
            for (Running r : List.copyOf(RUNNING)) if (r.on == by && r.hack == Hack.FEEDBACK_LOOP && by.isAlive()) {
                echo = true;
                try {
                    hurt(r.by, by, event.getAmount() * Hack.FEEDBACK * r.power);
                    puff(r.by.level(), by, ParticleTypes.ELECTRIC_SPARK, 10, 0.3);
                } finally {
                    echo = false;
                }
            }
        });
        LivingDeathEvent.BUS.addListener((LivingDeathEvent event) -> {
            if (RUNNING.isEmpty()) return;
            for (Running r : List.copyOf(RUNNING)) {
                if (r.on != event.getEntity()) continue;
                if (r.hack == Hack.MEMORY_TAP && RUNNING.remove(r)) {
                    Cyberware body = Cyberware.of(r.by);
                    body.ram = Math.min(body.ramLimit(), body.ram + Hack.TAP_RAM);
                    body.changed = true;
                    line(r.by.level(), SmartAim.middle(r.on), r.by.position().add(0, 1, 0), r.hack);
                } else if ((r.hack == Hack.MELTDOWN || r.hack == Hack.DETONATE_GRENADE) && r.left > 0 && RUNNING.remove(r)) {
                    blast(r, r.hack == Hack.MELTDOWN ? Hack.MELT_BLAST : Hack.GRENADE, r.hack == Hack.MELTDOWN ? Hack.MELT_REACH : Hack.GRENADE_REACH); // it goes off anyway
                }
            }
        });
        LivingExperienceDropEvent.BUS.addListener((LivingExperienceDropEvent event) -> {
            if (!RUNNING.isEmpty() && on(event.getEntity(), Hack.DATAMINE)) event.setDroppedExperience(event.getDroppedExperience() * 2);
        });
    }
}
