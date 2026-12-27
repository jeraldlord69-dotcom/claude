package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.Bike;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.TimeField;
import com.chromeneon.mob.SecurityDrone;
import com.chromeneon.network.DamageCounter;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModEffects;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Build;
import com.chromeneon.weapon.Bullet;
import com.chromeneon.weapon.Grenade;
import com.chromeneon.weapon.Gun;
import com.chromeneon.weapon.Gunner;
import com.chromeneon.weapon.KatanaItem;
import com.chromeneon.weapon.Rocket;
import com.chromeneon.weapon.SmartAim;
import com.chromeneon.weapon.ThrownKnife;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;

/**
 * What perks, attributes and skill ranks do, and your stamina. The numbers are those of Cyberpunk 2077, brought down to Minecraft's size:
 * a fifth of the health (you have 20 here, about 100 there) and a tenth of the armour. Runs on the server; your own game only knows what Hands tells it.
 */
public final class Perks {
    /** The ways to hurt someone, and the skill each of them trains. */
    public enum Way {
        BLUNT(Skill.SOLO), BLADE(Skill.SHINOBI), SHOTGUN(Skill.SOLO), PRECISE(Skill.HEADHUNTER), RAPID(Skill.SHINOBI), SMART(Skill.NETRUNNER), THROWN(Skill.HEADHUNTER), BOW(Skill.ENGINEER), BLAST(Skill.ENGINEER), HACK(Skill.NETRUNNER);

        public final Skill skill;

        Way(Skill skill) { this.skill = skill; }

        boolean close() { return this == BLUNT || this == BLADE; }
        /** Submachine guns and rifles. */
        boolean automatic() { return this == RAPID || this == SMART; }
    }

    /**
     * What your own game has to know at once: stamina, how much faster you reload, shoot and draw a bow, what is left of spread and recoil,
     * how much of Focus is left, stacks to show, whether you are furious, and who you could finish (or -1).
     */
    public record Hands(float stamina, float reload, float rate, float draw, float spread, float recoil, float focus, int stacks, boolean fury, int finish) {
        public static final Hands PLAIN = new Hands(100, 1, 1, 1, 1, 1, 0, 0, false, -1);
    }

    public static final int DASH_COST = 25, SLIDE_REST = 24, OVERCLOCK_TIME = 280, OVERCLOCK_REST = 600, QUAKE_REST = 200, FOCUS_TIME = 50;
    /** After a bow is fully drawn, this many ticks are the moment for a Bolt. */
    private static final int BOLT_WINDOW = 7, BOLT_LONG = 14;
    private static final Identifier BODY = ChromeNeon.id("perks"), CUT = ChromeNeon.id("perk_cut");

    private final Skills s;
    private final Cyberware body;
    public Hands hands = Hands.PLAIN;

    public float stamina = 100;
    private boolean tired;
    private int staminaRest, meleeStamp;
    // How long things still last, in ticks
    int overclockRest, quakeRest, dashed = 100, dorph, kinetic, countered, clapRest, bloodRush, tearMelee, tearShell, flash, getaway, creeping, noon, rinse, swapped, fury, ticking, focus, sharpLeft, pyroLeft, terminalLeft, sleightLeft, seenLate, stunt, stormLeft, payback, bashRest;
    private int getawayStacks, rinseStacks, sharp, pyro, terminal, sleight, storm;
    private float focusPrice, adrenaline;
    private int adrenalineRest;
    private boolean slamming, finishing, unseen, tornNow, wasSmg, medicineSpare = true, rocketSpare = true;
    private int rocketRest;
    private double fell;
    private LivingEntity salted;
    private int saltHits, tearTick = -1, rideFast, tick, lastItem;
    private float saltSum;
    private ItemStack lastSupply = ItemStack.EMPTY;
    private Hands sent;
    private ServerPlayer shaped;
    private final Map<Integer, Integer> rammed = new HashMap<>();

    private record Cut(LivingEntity on, int until) {}
    private static final class Dot { final LivingEntity on; int left; Dot(LivingEntity on, int left) { this.on = on; this.left = left; } }
    private final List<Cut> cuts = new ArrayList<>();
    private final List<Dot> poisoned = new ArrayList<>();

    Perks(Skills skills, Cyberware body) {
        s = skills;
        this.body = body;
    }

    private boolean has(Perk perk) { return s.level(perk) > 0; }
    private boolean has(Perk perk, int level) { return s.level(perk) >= level; }
    private boolean rank(Skill skill, int from) { return s.rank(skill) >= from; }
    private float with(Perk perk, float much) { return has(perk) ? much : 0; }
    private float with(Perk perk, int level, float much) { return has(perk, level) ? much : 0; }
    private float with(Skill skill, int from, float much) { return rank(skill, from) ? much : 0; }
    private static boolean off() { return Skills.paused; }

    // ---- Asked by the body: implants, RAM and Humanity ---------------------------------------------------------------

    /** What is left of the waiting time of an implant. */
    float restPart() { return (has(Perk.CYBORG) && body.everySystem() ? 0.85F : 1) * (has(Perk.DRIVER_UPDATE) ? 0.92F : 1); }
    /** How much longer implants keep going. */
    float lasting() { return has(Perk.EXTENDED_WARRANTY) ? 1.15F : 1; }
    /** How much stronger the numbers of an implant are. */
    public float power(ImplantType type) {
        return 1 + with(Perk.ALL_THINGS_CYBER, 0.1F) + with(Perk.LICENSE_TO_CHROME, 0.1F) + with(Skill.ENGINEER, 50, 0.1F)
                + (type.system == BodySystem.SKELETON ? with(Perk.LICENSE_TO_CHROME, 3, 0.2F) : type.system == BodySystem.SKIN ? with(Perk.BUILT_DIFFERENT, 0.2F) : 0);
    }
    /** What is left of the strain of an implant. */
    float strain(BodySystem system) { return has(Perk.ALL_THINGS_CYBER, 2) && (system == BodySystem.SKIN || system == BodySystem.SKELETON) ? 0.8F : 1; }
    /** Humanity that implants may take for free. */
    int humanity() {
        int extra = Math.round(with(Skill.ENGINEER, 10, 5) + with(Skill.ENGINEER, 30, 10));
        if (has(Perk.RENAISSANCE_PUNK)) for (Trait trait : Trait.values()) if (s.trait(trait) >= 9) extra += 4;
        return extra;
    }
    /** How far below the lowest limit you may go as an Edgerunner. */
    int beyond() { return has(Perk.EDGERUNNER) ? 50 : 0; }
    /** Extra slots. */
    int room(BodySystem system) { return system == BodySystem.SKELETON && has(Perk.LICENSE_TO_CHROME, 2) || system == BodySystem.HANDS && has(Perk.AMBIDEXTROUS) ? 1 : 0; }
    int ram() { return (int) (s.trait(Trait.INTELLIGENCE) * Trait.RAM) + (has(Perk.HACK_QUEUE) ? 1 : 0) + (has(Perk.QUEUE_ACCELERATION) ? 1 : 0) + (rank(Skill.NETRUNNER, 10) ? 1 : 0) + (rank(Skill.NETRUNNER, 30) ? 1 : 0); }
    float refill(int queued) { return 1 + with(Perk.OPTIMIZATION, 0.35F) + with(Perk.EMBEDDED_EXPLOIT, 0.1F) + with(Perk.OVERCLOCK, 0.1F) + with(Skill.NETRUNNER, 5, 0.05F) + with(Skill.NETRUNNER, 25, 0.05F) + with(Perk.FEEDBACK_LOOP, 0.25F * queued); }
    float recoil() { return hands.recoil; }
    public float spread() { return hands.spread; }
    boolean ownOverclock() { return has(Perk.OVERCLOCK, 3); }

    // ---- Quickhacks --------------------------------------------------------------------------------------------------

    /** How many quickhacks can wait their turn on one enemy. */
    int queue() { return 1 + (int) (with(Perk.HACK_QUEUE, 2, 1) + with(Perk.QUEUE_ACCELERATION, 3, 1) + with(Perk.QUEUE_MASTERY, 1)); }

    private Hack lastHack;
    private int lastHackAt = -1000;

    /** The RAM a quickhack costs you right now. Your own screen asks this too. */
    public int price(Hack hack, LivingEntity target, boolean affected, boolean pinged, int queued, boolean otherGroup) {
        if (hack == Hack.OVERCLOCK && ownOverclock()) return 0;
        float ram = hack.ram;
        if (hack.group == Hack.Group.COMBAT && affected && has(Perk.ICEPICK)) ram--;
        if (pinged && (hack.group == Hack.Group.CONTROL || hack.group == Hack.Group.COVERT) && has(Perk.EYE_IN_THE_SKY)) ram--;
        if (target instanceof SecurityDrone) ram -= with(Perk.QUEUE_ACCELERATION, 2, 1) + with(Skill.NETRUNNER, 40, 1);
        if (queued > 0 && otherGroup && has(Perk.QUEUE_HACK_ROOT)) ram--;
        if (hack == lastHack && tick - lastHackAt < 160 && has(Perk.COPY_PASTE)) ram--;
        if (queued > 0 && queued == queue() - 1 && has(Perk.QUEUE_MASTERY)) ram *= 0.5F;
        return Math.max(1, Math.round(ram));
    }
    /** RAM back for being close. */
    int close(int price, double far) { return has(Perk.PROXIMATE_PROPAGATION) ? Math.max(1, Math.round(price * (1 - 0.35F * (float) Math.clamp(1 - (far - 3) / 15, 0, 1)))) : price; }

    /** Ticks until a quickhack is through. */
    int upload(Hack hack, int place, int waiting) {
        float speed = 1 + (place == 1 ? with(Perk.HACK_QUEUE, 2, 0.3F) : 0) + (place > 0 ? with(Perk.QUEUE_ACCELERATION, 3, 0.3F) : 0) + (place == 0 && waiting > 1 ? with(Perk.QUEUE_PRIORITIZATION, 0.5F) : 0);
        return off() ? 0 : Math.round((8 + hack.ram * 2) / speed);
    }

    float hackPower(ServerPlayer player, LivingEntity target, Hack hack, int queued) {
        if (off()) return 1;
        lastHack = hack;
        lastHackAt = tick;
        int others = Deck.count(player, target), effects = others + (int) target.getActiveEffects().stream().filter(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).count();
        boolean over = Deck.on(player, Hack.OVERCLOCK), explodes = hack == Hack.DETONATE_GRENADE || hack == Hack.MELTDOWN;
        return 1 + with(Perk.OVERCLOCK, 2, 0.1F) + (hack.group == Hack.Group.COMBAT ? with(Skill.NETRUNNER, 45, 0.05F) : 0) + (others > 0 ? with(Perk.EMBEDDED_EXPLOIT, 2, 0.6F) : 0) + with(Perk.SYSTEM_OVERWHELM, 0.07F * effects)
                + (over ? with(Perk.RACE_AGAINST_MIND, 0.5F * (1 - player.getHealth() / player.getMaxHealth())) : 0) + (queued >= queue() - 1 && queued > 0 ? with(Perk.QUEUE_MASTERY, 0.15F) : 0) + (explodes ? with(Perk.WARNING, others > 0 ? 0.8F : 0.4F) : 0);
    }

    /** How much longer a quickhack works. */
    float hackTime(ServerPlayer player, LivingEntity on, Hack hack) {
        if (hack == Hack.OVERCLOCK) return (ownOverclock() ? OVERCLOCK_TIME / (float) hack.time : 1) * (1 + with(Skill.NETRUNNER, 50, 0.5F));
        boolean control = hack.group == Hack.Group.CONTROL;
        return 1 + (control ? with(Skill.NETRUNNER, 45, 0.15F) : 0) + (control && on.getHealth() >= on.getMaxHealth() ? with(Perk.SUBORDINATION, 1) : 0) + ((control || hack.group == Hack.Group.COVERT) && Deck.pinged(player, on) ? with(Perk.EYE_IN_THE_SKY, 0.5F) : 0);
    }

    /** What is left of the health that a quickhack costs in Overclock. */
    float bloodPrice() { return (1 - with(Skill.NETRUNNER, 55, 0.1F)) * (has(Perk.SUBLIMATION) ? 0.5F : 1); }

    void overclocked(ServerPlayer player) {
        if (has(Perk.POWER_SURGE)) player.heal(body.ramLimit());
        used(player);
    }

    /** Sometimes nobody knows where a hack came from. */
    void traced(ServerPlayer player, LivingEntity on) {
        if (!has(Perk.ENCRYPTION) || !(on instanceof Mob mob) || mob.getTarget() == player || player.getRandom().nextFloat() >= 0.3F) return;
        mob.setLastHurtByMob(null);
        mob.setTarget(null);
    }

    /** Whether it also works on someone else. */
    boolean spills(ServerPlayer player) { return has(Perk.SPILLOVER) && Deck.on(player, Hack.OVERCLOCK) && player.getRandom().nextFloat() < 0.5F; }

    /** Someone tried to jam your implants. */
    void jammed(ServerPlayer player, LivingEntity by) {
        if (!has(Perk.COUNTER_A_HACK) || body.tier(ImplantType.CYBERDECK) == null) return;
        body.ram = Math.min(body.ramLimit(), body.ram + 3);
        if (by != null && by.isAlive()) Deck.answer(player, by);
    }

    // ---- Smart weapons, asked by both sides --------------------------------------------------------------------------

    public float lockCone() { return 1 + with(Perk.ACQUISITION_SPECIALIST, 0.15F) + with(Perk.TARGET_LOCK_TRANSFER, 0.15F); }
    public float lockRange() { return 1 + with(Perk.ACQUISITION_SPECIALIST, 2, 0.2F) + with(Skill.NETRUNNER, 20, 0.2F) + with(Perk.TARGET_LOCK_TRANSFER, 3, 0.15F); }
    public float lockTurn() { return 1 + with(Perk.NO_ESCAPE, 0.5F); }
    public boolean secondTarget() { return has(Perk.TARGETING_PRISM); }

    // ---- Every tick --------------------------------------------------------------------------------------------------

    void tick(ServerPlayer player) {
        tick++;
        if (shaped != player) shape(player);
        if (off()) {
            hands = Hands.PLAIN;
            stamina = 100;
            return;
        }
        countDown();
        if (staminaRest > 0) staminaRest--;
        else if (stamina < 100) stamina = Math.min(100, stamina + 1.5F * (1 + (sharpLeft > 0 ? with(Perk.SHARPSHOOTER, 3, 0.07F * sharp) : 0)));
        if (tired && stamina >= 30) tired = false;
        adrenaline(player);
        heal(player);
        poison(player);
        cuts.removeIf(cut -> {
            if (cut.on.isAlive() && cut.until > tick) return false;
            var armor = cut.on.getAttribute(Attributes.ARMOR);
            if (armor != null) armor.removeModifier(CUT);
            return true;
        });
        if (slamming || !player.onGround()) fell = Math.max(fell, player.fallDistance);
        if (slamming && (player.onGround() || player.isInWater())) {
            slamming = false;
            slam(player, fell);
        }
        if (player.onGround()) fell = 0;
        if (has(Perk.WRECKING_BALL, 2)) ram(player);
        ride(player);
        if (ticking > 0 && ticking % 10 == 0) player.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(0.6), player.getZ(), 6, 0.3, 0.5, 0.3, 0.1);
        if (ticking == 1) emp(player);
        if (has(Perk.UNSTOPPABLE_FORCE) && adrenaline > 0) for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) {
            var kind = effect.getEffect();
            if (kind.is(MobEffects.SLOWNESS) || kind.is(MobEffects.WEAKNESS) || kind.is(MobEffects.BLINDNESS) || kind.is(MobEffects.MINING_FATIGUE) || kind.is(MobEffects.NAUSEA) || kind.is(MobEffects.DARKNESS) || kind.is(MobEffects.LEVITATION)) player.removeEffect(kind);
        }
        move(player);
        show(player);
    }

    private void countDown() {
        overclockRest = Math.max(0, overclockRest - 1); quakeRest = Math.max(0, quakeRest - 1); dashed = Math.min(1000, dashed + 1); dorph = Math.max(0, dorph - 1); kinetic = Math.max(0, kinetic - 1); countered = Math.max(0, countered - 1);
        clapRest = Math.max(0, clapRest - 1); bloodRush = Math.max(0, bloodRush - 1); tearMelee = Math.max(0, tearMelee - 1); tearShell = Math.max(0, tearShell - 1); flash = Math.max(0, flash - 1); creeping = Math.max(0, creeping - 1);
        noon = Math.max(0, noon - 1); swapped = Math.max(0, swapped - 1); fury = Math.max(0, fury - 1); ticking = Math.max(0, ticking - 1); seenLate = Math.max(0, seenLate - 1); stunt = Math.max(0, stunt - 1); payback = Math.max(0, payback - 1); bashRest = Math.max(0, bashRest - 1);
        if (getaway > 0 && --getaway == 0) getawayStacks = 0;
        if (rinse > 0 && --rinse == 0) rinseStacks = 0;
        if (sharpLeft > 0 && --sharpLeft == 0) sharp = 0;
        if (pyroLeft > 0 && --pyroLeft == 0) pyro = 0;
        if (terminalLeft > 0 && --terminalLeft == 0) terminal = 0;
        if (sleightLeft > 0 && --sleightLeft == 0) sleight = 0;
        if (stormLeft > 0 && --stormLeft == 0) storm = 0;
        if (!rocketSpare && --rocketRest <= 0) rocketSpare = true;
        if (focus > 0 && --focus == 0) {
            stamina = Math.max(0, stamina - focusPrice);
            staminaRest = 15;
        }
        rammed.values().removeIf(until -> until <= tick);
    }

    private static final Item[] NONE = {};
    private Object moving;

    /** Speed and the like, which change from moment to moment. */
    private void move(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (held.getItem().hashCode() != lastItem) {
            lastItem = held.getItem().hashCode();
            swapped = 80;
            if (Gun.of(held) == Gun.SMG && has(Perk.SUBMACHINE_FUN)) Gunner.of(player).refill(player);
            if (Gun.of(held) != null && has(Perk.QUICK_DRAW) && fighting()) stamina = Math.min(100, stamina + 30);
        }
        Way way = holding(player);
        boolean rush = adrenaline > 0, aims = Gunner.of(player).aiming();
        float speed = with(Skill.SHINOBI, 5, 0.05F) + (rush ? with(Perk.JUGGERNAUT, 0.2F) : 0) + (way == Way.SHOTGUN ? with(Perk.LIKE_A_FEATHER, 0.1F) : 0) + (aims ? with(Perk.GUNDANCER, 0.15F) : 0) + (flash > 0 ? 0.25F : 0)
                + (getaway > 0 ? 0.1F * getawayStacks : 0) + (creeping > 0 ? 0.1F : 0) + 0.05F * pyro + 0.05F * terminal;
        float sneak = 0.3F * (with(Perk.FELINE_FOOTWORK, 0.15F) + with(Perk.NINJUTSU, 0.15F) + with(Skill.HEADHUNTER, 50, 0.3F)) + with(Perk.NINJUTSU, 3, 0.35F);
        boolean fists = way == Way.BLUNT && held.isEmpty();
        float quick = (way == Way.BLUNT ? with(Perk.QUAKE, 2, 0.2F) : way == Way.BLADE ? with(Perk.BLADERUNNER, 2, 0.2F) : 0) + (fists ? with(Skill.SOLO, 20, 0.2F) : 0) + (flash > 0 ? 0.25F : 0);
        float step = has(Perk.PARKOUR) && player.isSprinting() ? 0.5F : 0, dig = with(Skill.SOLO, 5, 0.1F) + with(Skill.SOLO, 25, 0.15F);
        Object now = List.of(Math.round(speed * 1000), Math.round(sneak * 1000), Math.round(quick * 1000), step, dig, rush && has(Perk.UNSTOPPABLE_FORCE), player.getId());
        if (now.equals(moving)) return;
        moving = now;
        set(player, Attributes.MOVEMENT_SPEED, speed, Operation.ADD_MULTIPLIED_BASE);
        set(player, Attributes.SNEAKING_SPEED, sneak, Operation.ADD_VALUE);
        set(player, Attributes.ATTACK_SPEED, quick, Operation.ADD_MULTIPLIED_TOTAL);
        set(player, Attributes.STEP_HEIGHT, step, Operation.ADD_VALUE);
        set(player, Attributes.BLOCK_BREAK_SPEED, dig, Operation.ADD_MULTIPLIED_BASE);
        set(player, Attributes.KNOCKBACK_RESISTANCE, rush && has(Perk.UNSTOPPABLE_FORCE) ? 1 : 0, Operation.ADD_VALUE);
    }

    /** What attributes, ranks and a few perks add to the body itself. */
    void shape(ServerPlayer player) {
        shaped = player;
        moving = null;
        float health = s.above(Trait.BODY) * Trait.HEALTH + with(Perk.ADRENALINE_RUSH, 7) + with(Skill.SOLO, 10, 2) + with(Skill.SOLO, 30, 3), armor = s.above(Trait.TECH) * Trait.ARMOR + with(Perk.LICENSE_TO_CHROME, 2, 4) + with(Skill.ENGINEER, 5, 1.5F) + with(Skill.ENGINEER, 25, 2.5F);
        if (off()) health = armor = 0;
        var most = player.getAttribute(Attributes.MAX_HEALTH);
        if (most != null) { // kept with the player, or the game would cut your health down when it loads you
            if (health > 0) most.addOrReplacePermanentModifier(new AttributeModifier(BODY, health, Operation.ADD_VALUE));
            else most.removeModifier(BODY);
            int over = body.over();
            if (over > 0) most.addOrReplacePermanentModifier(new AttributeModifier(CUT, -0.005 * over, Operation.ADD_MULTIPLIED_TOTAL));
            else most.removeModifier(CUT);
        }
        set(player, Attributes.ARMOR, armor, Operation.ADD_VALUE);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, double extra, Operation how) {
        var value = player.getAttribute(attribute);
        if (value == null) return;
        if (extra == 0) value.removeModifier(BODY);
        else value.addOrUpdateTransientModifier(new AttributeModifier(BODY, extra, how));
    }

    boolean fighting() { return body.quiet.fighting(); }

    // ---- Health ------------------------------------------------------------------------------------------------------

    /** Painkiller: a little health back all the time while you fight. */
    private void heal(ServerPlayer player) {
        if (tick % 10 != 0 || !has(Perk.PAINKILLER) || !fighting() || player.getHealth() >= player.getMaxHealth()) return;
        float missing = 1 - player.getHealth() / player.getMaxHealth();
        float more = 1 + with(Perk.COMEBACK_KID, missing) + (player.isSprinting() ? with(Perk.SPEED_JUNKIE, 0.6F) : 0) + with(Perk.ADRENALINE_RUSH, 2, 0.2F);
        if (has(Perk.ARMY_OF_ONE)) more += 0.1F * Math.min(10, enemies(player, 8).size());
        player.heal(0.15F * more);
    }

    /** Health that Adrenaline Rush lends you. It shows as golden hearts and runs out again. */
    private void lend(ServerPlayer player, float much) {
        float most = player.getMaxHealth() * 0.5F, more = Math.min(much, most - adrenaline);
        if (more <= 0) return;
        boolean first = adrenaline <= 0;
        adrenaline += more;
        adrenalineRest = has(Perk.CALM_MIND) ? 120 : 60;
        var room = player.getAttribute(Attributes.MAX_ABSORPTION);
        if (room != null) room.addOrUpdateTransientModifier(new AttributeModifier(BODY, most, Operation.ADD_VALUE));
        player.setAbsorptionAmount(player.getAbsorptionAmount() + more);
        if (first) Cyberware.play(player, ModSounds.ADRENALINE.get(), 0.8F);
    }

    private void adrenaline(ServerPlayer player) {
        if (adrenaline <= 0) return;
        adrenaline = Math.min(adrenaline, player.getAbsorptionAmount()); // hits take from it first
        if (adrenalineRest > 0) adrenalineRest--;
        else {
            float lost = Math.min(adrenaline, player.getMaxHealth() * 0.05F / 20 * (rank(Skill.SOLO, 55) ? 0.5F : 1));
            adrenaline -= lost;
            player.setAbsorptionAmount(Math.max(0, player.getAbsorptionAmount() - lost));
        }
        if (adrenaline > 0.01F && player.isAlive()) return;
        adrenaline = 0;
        var room = player.getAttribute(Attributes.MAX_ABSORPTION);
        if (room != null) room.removeModifier(BODY);
    }

    /** You used medicine or a Blood Pump. */
    public void medicated(ServerPlayer player) {
        if (has(Perk.DORPH_HEAD)) dorph = 40;
        if (has(Perk.ADRENALINE_RUSH, 3)) lend(player, player.getMaxHealth() * 0.3F);
    }
    /** How much more medicine heals. The last one in your hand is the best one. */
    public float medicine(int left) { return 1 + with(Skill.ENGINEER, 45, 0.15F) + (left == 1 ? with(Perk.TRANSFUSION, 0.3F) : 0); }
    /** What is left of the wait before the next one. A Health Freak can take a second one at once. */
    public float medicineRest(boolean spare) {
        if (spare && has(Perk.HEALTH_FREAK, 2) && medicineSpare) {
            medicineSpare = false;
            return 0.1F;
        }
        if (spare) medicineSpare = true;
        return 1 / (1 + with(Perk.HEALTH_FREAK, 0.08F) + with(Perk.PYROMANIA, 0.08F) + with(Perk.FIRST_AID, 0.15F) + (fighting() ? 0 : with(Perk.HEALTH_FREAK, 2, 1.5F)));
    }
    public float medicineSpeed() { return has(Perk.FIELD_MEDIC) ? 0.85F : 1; }
    /** Remembers what you used last, so a kill can bring it back. */
    public void supplied(ItemStack stack) { lastSupply = stack.copyWithCount(1); }

    /** Whether a grenade stays in your hand after the throw. */
    public boolean keepsGrenade(ServerPlayer player, Grenade.Kind kind, int left) {
        boolean soft = kind == Grenade.Kind.FLASH || kind == Grenade.Kind.SMOKE;
        return !off() && player.getRandom().nextFloat() < Math.min(0.75F, with(Perk.HEALTH_FREAK, 0.08F) + with(Perk.PYROMANIA, 0.08F) + (left == 1 ? with(Perk.COMING_IN_HOT, 0.5F) : 0) + (soft ? with(Perk.FLASH_SALE, 0.5F) : 0));
    }
    public float blastReach() { return 1 + with(Perk.PYROMANIA, 2, 0.1F) + with(Skill.ENGINEER, 20, 0.1F); }
    public float stunTime() { return 1 + with(Skill.ENGINEER, 40, 0.25F); }
    /** Whether the launcher has a second rocket ready. */
    boolean spareRocket(int rest) {
        if (!has(Perk.DOOMLAUNCHER) || !rocketSpare) return false;
        rocketSpare = false;
        rocketRest = Math.round(rest * 1.6F);
        return true;
    }

    // ---- Stamina and what your hands can do --------------------------------------------------------------------------

    private void spend(float much) {
        if (off() || much <= 0) return;
        stamina = Math.max(0, stamina - much);
        staminaRest = Math.max(staminaRest, 15);
        if (stamina <= 0) tired = true;
    }

    /** What you would fight with right now. */
    Way holding(Player player) {
        ItemStack held = player.getMainHandItem();
        Gun gun = Gun.of(held);
        if (gun != null) return way(gun);
        return blade(held) || held.isEmpty() && (body.tier(ImplantType.MANTIS_BLADES) != null && body.bladesOut || body.tier(ImplantType.MONOWIRE) != null) ? Way.BLADE : Way.BLUNT;
    }
    private static boolean blade(ItemStack held) { return held.getItem() instanceof KatanaItem || held.getItem() instanceof com.chromeneon.item.KnifeItem || held.is(ItemTags.SWORDS) || held.is(ItemTags.SPEARS); }
    private static Way way(Gun gun) { return switch (gun) { case SHOTGUN -> Way.SHOTGUN; case SMG -> Way.RAPID; case SMART_RIFLE -> Way.SMART; case PISTOL, REVOLVER, SNIPER -> Way.PRECISE; }; }

    /** Which way a hit of yours came, or null. */
    public static Way of(ServerPlayer player, DamageSource source) {
        var with = source.getDirectEntity();
        if (with instanceof Bullet bullet) return way(bullet.gun());
        if (with instanceof ThrownKnife || with instanceof ThrownTrident) return Way.THROWN;
        if (with instanceof Rocket || with instanceof Grenade) return Way.BLAST;
        if (source.is(DamageTypes.LIGHTNING_BOLT)) return Way.HACK;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return Way.BOW;
        if (with != player || !source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MACE_SMASH)) return null;
        Way way = Cyberware.of(player).skills.perk.holding(player);
        return way.close() ? way : Way.BLUNT; // the butt of a gun
    }

    /** You swing at someone. */
    void swings(ServerPlayer player, float strength) {
        if (off()) return;
        Way way = holding(player);
        if (!way.close() || body.rageLeft > 0 && rank(Skill.SOLO, 60)) return;
        float cost = (way == Way.BLADE ? 7 * (1 - with(Perk.LEAD_AND_STEEL, 0.15F) - with(Perk.BLADERUNNER, 0.15F)) : (player.getMainHandItem().isEmpty() ? 7 : 10) * (1 - with(Perk.WRECKING_BALL, 0.15F) - with(Perk.QUAKE, 0.15F)));
        spend(cost * Math.max(0.4F, strength));
    }

    /** You fire a gun. */
    public void shoots(ServerPlayer player, Gun gun, boolean aiming) {
        if (off() || focus > 0) return;
        float cost = switch (gun) { case PISTOL -> 5; case SHOTGUN -> 12; case SMART_RIFLE -> 2.2F; case SMG -> 1.7F; case REVOLVER -> 10; case SNIPER -> 18; };
        Way way = way(gun);
        cost *= 1 - (way.automatic() ? with(Perk.READY_RESTED_RELOADED, 0.1F) + with(Perk.SHOOT_TO_CHILL, 0.07F * sharp) + (aiming ? 0 : with(Perk.SPRAY_AND_PRAY, 0.1F)) : way == Way.PRECISE ? with(Perk.DEADEYE, 2, 0.25F) : 0);
        spend(cost);
    }

    private boolean deadeye(Way way, boolean aiming) { return has(Perk.DEADEYE, 3) && way == Way.PRECISE && (stamina > 85 || focus > 0) && (aiming || has(Perk.RUN_N_GUN)); }

    /** You start to aim. */
    public void aims(ServerPlayer player) {
        if (off() || !has(Perk.FOCUS, 2) || focus > 0 || stamina < 99 || holding(player) != Way.PRECISE) return;
        focus = FOCUS_TIME;
        focusPrice = 40;
        Cyberware.play(player, ModSounds.DODGE.get(), 0.5F);
        if (has(Perk.DEEP_BREATH) && body.slowLeft == 0) TimeField.keep(player, Tier.COPPER, FOCUS_TIME, TimeField.FOCUS);
    }

    private Hands work(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        Gun gun = Gun.of(held);
        float reload = 1, rate = 1, spread = 1, recoil = 1, empty = tired ? 1 : Math.clamp(1 - stamina / 33, 0, 1);
        if (gun != null) {
            Way way = way(gun);
            boolean aiming = Gunner.of(player).aiming(), auto = way.automatic(), air = !player.onGround(), shotgun = way == Way.SHOTGUN, clear = deadeye(way, aiming), low = stamina < 33;
            if (player.level().getGameTime() % 1 == 0 && rank(Skill.SHINOBI, 55) && (air || body.slowLeft > 0)) empty = 0;
            reload += (auto && stamina > 50 ? with(Perk.READY_RESTED_RELOADED, 2, 0.3F) : 0) + (bloodRush > 0 ? 0.2F : 0) + 0.1F * rinseStacks + (noon > 0 ? 0.35F : 0) + (player.isSprinting() ? with(Perk.MUSCLE_MEMORY, 0.15F) : 0) + (dashed < 60 ? with(Skill.SHINOBI, 50, 0.2F) : 0);
            rate += (shotgun ? with(Perk.DIE_DIE_DIE, 2, 0.25F * (1 - stamina / 100)) : 0) + (gun == Gun.SMG && swapped > 0 ? with(Perk.SUBMACHINE_FUN, 0.22F) : 0);
            spread *= 1 + 0.4F * empty;
            recoil *= 1 + 0.35F * empty;
            if (shotgun && low) { recoil *= 1 - with(Perk.DIE_DIE_DIE, 0.15F) - with(Perk.SPONTANEOUS_OBLITERATION, 0.15F); }
            if (player.getKnownMovement().horizontalDistance() > 0.08 && shotgun) spread *= 1 - with(Perk.BULLET_BALLET, 0.25F);
            if (auto) {
                spread *= (1 - with(Perk.TUNNEL_VISION, 0.2F)) * (aiming ? 1 - with(Perk.SHARPSHOOTER, 0.15F) : 1 - with(Perk.SPRAY_AND_PRAY, 0.15F));
                recoil *= (aiming ? 1 - with(Perk.MIND_OVER_MATTER, 0.25F) : 1) * (1 - with(Perk.SHARPSHOOTER, 2, 0.15F));
                if (swapped > 40) spread *= 1 - with(Perk.SPICE_OF_LIFE, 0.3F);
            }
            if (dashed < 40) spread *= (1 - with(Perk.STEADY_GRIP, 0.5F)) * (1 - with(Skill.SHINOBI, 20, 0.15F) - with(Skill.SHINOBI, 25, 0.15F));
            if (stunt > 0) spread *= 0.4F;
            if (player.isCrouching()) spread *= 1 - with(Skill.HEADHUNTER, 20, 0.3F);
            if (gun == Gun.SMART_RIFLE && has(Perk.PRECISION_SUBROUTINES)) spread *= Math.max(0.4F, 1 - 0.02F * body.ramLimit());
            if (focus > 0) { spread *= has(Perk.PULL) ? 0.1F : 0.5F; recoil *= 0.6F; }
            if (clear) { spread *= 0.4F; recoil *= 0.7F; }
            if (!aiming && way == Way.PRECISE && has(Perk.RUN_N_GUN) && (focus > 0 || clear)) spread *= 0.25F;
        }
        float draw = 1 + with(Perk.BOLT, 0.2F) + 0.1F * storm;
        int stacks = Math.max(Math.max(sharp, pyro), Math.max(terminal, sleight));
        LivingEntity end = tick % 4 == 0 || hands.finish < 0 ? finishable(player) : player.level().getEntity(hands.finish) instanceof LivingEntity same && same.isAlive() ? same : null;
        return new Hands(stamina, reload, rate, draw, spread, recoil, focus / (float) FOCUS_TIME, stacks, fury > 0, end == null ? -1 : end.getId());
    }

    private void show(ServerPlayer player) {
        hands = work(player);
        if (sent != null && (tick & 1) == 1 && sent.finish == hands.finish) return;
        if (sent != null && Math.abs(sent.stamina - hands.stamina) < 1.5F && Math.abs(sent.reload - hands.reload) < 0.01F && Math.abs(sent.rate - hands.rate) < 0.02F && Math.abs(sent.draw - hands.draw) < 0.01F && Math.abs(sent.spread - hands.spread) < 0.03F
                && Math.abs(sent.recoil - hands.recoil) < 0.03F && Math.abs(sent.focus - hands.focus) < 0.05F && sent.stacks == hands.stacks && sent.fury == hands.fury && sent.finish == hands.finish && !(hands.stamina >= 100 && sent.stamina < 100)) return;
        sent = hands;
        Network.hands(player, hands);
    }

    /** Tells your own game the newest numbers at once, before a reload. */
    public float reloading(ServerPlayer player) {
        if (!off()) {
            hands = work(player);
            Network.hands(player, sent = hands);
        }
        return hands.reload;
    }

    // ---- Dashing, sliding and riding ---------------------------------------------------------------------------------

    /** The stamina of a dash. Your own game asks this too. */
    public float dashCost(Player player) {
        float cost = DASH_COST * (1 - with(Perk.DASH, 0.2F) - with(Perk.AIR_DASH, 0.2F) - with(Skill.SHINOBI, 10, 0.05F) - with(Skill.SHINOBI, 30, 0.1F));
        return player.isCrouching() && has(Perk.SHINOBI_SPRINT) ? cost * 0.25F : cost;
    }
    /** Whether you can dash without an implant. */
    public boolean dashes(Player player) { return has(Perk.DASH, 2) && (hands.stamina >= dashCost(player) || player.hasInfiniteMaterials()) && (player.onGround() || has(Perk.AIR_DASH, 3)); }

    /** You dashed. Says whether that was allowed. */
    boolean dash(ServerPlayer player) {
        if (off() || !has(Perk.DASH, 2)) return false;
        float cost = dashCost(player);
        if (stamina < cost - 4 && !player.hasInfiniteMaterials()) return false;
        spend(cost);
        if (!player.onGround() && has(Perk.TAILWIND)) stamina = Math.min(100, stamina + 25);
        dashed = 0;
        s.learn(player, Skill.SHINOBI, 1.5F);
        player.level().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.2), player.getZ(), 6, 0.2, 0.1, 0.2, 0.03);
        return true;
    }

    void airJumped() { if (has(Perk.TAILWIND)) stamina = Math.min(100, stamina + 25); }
    float dodgeTime(ServerPlayer player) { return !player.onGround() && has(Perk.AIR_KERENZIKOV) ? 1.5F : 1; }

    void slide(ServerPlayer player) {
        if (!has(Perk.POWER_SLIDE)) return;
        dashed = Math.min(dashed, 4);
        player.causeFoodExhaustion(0.15F);
        player.level().sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY(), player.getZ(), 2, 0.2, 0, 0.2, 0.01);
        Cyberware.play(player, ModSounds.SLIDE.get(), 0.6F);
    }

    /** With a hammer, an axe or bare fists you run straight through people. */
    private void ram(ServerPlayer player) {
        if (!player.isSprinting() || stamina < 12 || holding(player) != Way.BLUNT || !player.onGround() || player.getKnownMovement().horizontalDistance() < 0.15) return;
        for (LivingEntity near : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(0.45, 0, 0.45))) {
            if (!Quiet.mayHurt(player, near) || !SmartAim.isEnemy(near) || rammed.containsKey(near.getId())) continue;
            rammed.put(near.getId(), tick + 25);
            spend(12);
            Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
            near.damageCooldownTime = 0;
            near.hurtServer(player.level(), player.damageSources().playerAttack(player), 4);
            near.knockback(Quiet.boss(near) ? 0.3 : 1.1, -look.x, -look.z, player.damageSources().playerAttack(player), 4);
            Cyberware.play(player, ModSounds.BASH.get(), 0.9F);
        }
    }

    private boolean rode;
    private void ride(ServerPlayer player) {
        Entity mount = player.getVehicle();
        if (mount != null) rideFast = mount.getKnownMovement().horizontalDistance() > 0.25 ? 20 : Math.max(0, rideFast - 1);
        else if (rode && rideFast > 0 && has(Perk.STUNT_JOCK)) stunt = 60;
        rode = mount != null;
    }
    private static boolean drifts(Player player) { Entity mount = player.getVehicle(); return mount != null && (!mount.onGround() || mount instanceof Bike bike && bike.drifting()); }

    // ---- Hits you take -----------------------------------------------------------------------------------------------

    /** A hit on you, after your implants. */
    float soften(ServerPlayer player, DamageSource source, float amount) {
        if (off()) return amount;
        boolean riding = player.getVehicle() != null, shot = source.is(DamageTypeTags.IS_PROJECTILE), someone = source.getEntity() != null && source.getEntity() != player;
        if (source.is(DamageTypeTags.IS_FALL)) {
            if (stunt > 0 || slamming) return 0;
            return amount * (riding ? 1 - with(Perk.FURY_ROAD, 0.5F) : 1);
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) amount *= 1 - with(Perk.FRIENDLIER_FIRE, 0.5F);
        if (source.is(DamageTypes.FLY_INTO_WALL)) amount *= 1 - with(Perk.FURY_ROAD, 0.5F);
        if (has(Perk.CHROME_CONSTITUTION) && body.full(BodySystem.SKIN) && body.full(BodySystem.SKELETON)) amount *= 0.95F;
        if (ticking > 0) amount *= 0.5F;
        if (shot && player.isBlocking()) amount *= 1 - with(Perk.FLY_SWATTER, 0.4F);
        if (!someone) return amount;
        boolean crouched = player.isCrouching(), still = player.getKnownMovement().horizontalDistance() < 0.02, low = stamina < 33 && holding(player) == Way.SHOTGUN;
        float chance = (dorph > 0 ? 1 : 0) + (dashed < 10 ? with(Perk.CANT_TOUCH_THIS, 1) : 0) + (low ? with(Perk.DONT_STOP_ME_NOW, 0.15F) : 0) + with(Perk.HEAT_SHIELD, 0.1F * pyro);
        if (crouched) chance += with(Perk.FELINE_FOOTWORK, 0.15F) + with(Perk.NINJUTSU, 2, 0.15F) + (still ? with(Perk.SMALL_TARGET, 0.2F) : with(Perk.SERPENTINE, 0.3F)) + (Gunner.of(player).aiming() ? with(Perk.UNEXPOSED, 0.2F) : 0);
        else if (!player.onGround()) chance += with(Perk.AERODYNAMIC, 0.15F);
        float strength = 0.5F + (low ? with(Perk.DONT_STOP_ME_NOW, 0.05F) : 0) + (!player.onGround() ? with(Perk.AERODYNAMIC, 0.3F) : 0);
        if (player.getRandom().nextFloat() >= chance) return amount;
        player.level().sendParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY(0.6), player.getZ(), 5, 0.3, 0.4, 0.3, 0.1);
        return amount * (1 - Math.min(0.9F, strength));
    }

    /** Whether you are too fast to be hit. */
    boolean avoids(ServerPlayer player, DamageSource source) {
        if (off() || !source.is(DamageTypeTags.IS_PROJECTILE)) return false;
        double fast = player.getKnownMovement().horizontalDistance();
        float chance = fast < 0.2 ? 0 : with(Perk.SLIPPERY, dashed < 10 ? 0.2F : 0.1F) + with(Skill.SHINOBI, 40, 0.05F);
        return player.getRandom().nextFloat() < chance;
    }

    /** You stopped a blow with a shield or a blade. */
    void blocked(ServerPlayer player, DamageSource source) {
        if (off() || source.getEntity() == null) return;
        countered = 40;
        spend(4);
        if (!has(Perk.KINETIC_ABSORPTION) || source.is(DamageTypeTags.IS_PROJECTILE)) return;
        stamina = Math.min(100, stamina + 14);
        kinetic = 100;
    }

    /** A guarding blade sends something back. How much harder it hits then. */
    public float deflects(ServerPlayer player) {
        if (off() || !has(Perk.BULLET_DEFLECT)) return 1;
        boolean slow = body.slowLeft > 0 || TimeSlow.find(player) != null;
        if (slow && has(Perk.BULLET_TIME)) return 2.5F;
        if (stamina < 33) return 1;
        spend(6);
        return 1.5F;
    }
    public float guardFront() { return has(Perk.LEAD_AND_STEEL, 2) ? -0.35F : 0.25F; }
    public boolean aimsBack() { return has(Perk.BULLET_DEFLECT); }

    // ---- Hits you land -----------------------------------------------------------------------------------------------

    private boolean unaware(ServerPlayer player, LivingEntity victim) { return victim instanceof Mob mob && mob.getTarget() != player && mob.getLastHurtByMob() != player; }

    /** A hit of yours, after your implants. */
    float strengthen(ServerPlayer player, LivingEntity victim, DamageSource source, float amount) {
        if (player.hasEffect(ModEffects.RED_HAZE.getHolder().orElseThrow())) amount *= 1 + com.chromeneon.item.SupplyItem.HAZE_POWER;
        Way way = of(player, source);
        if (off() || way == null || finishing) return amount;
        ItemStack held = player.getMainHandItem();
        Bullet bullet = source.getDirectEntity() instanceof Bullet round ? round : null;
        boolean head = DamageCounter.strong, first = unaware(player, victim), full = body.combat.strength >= 0.9F, crouched = player.isCrouching();
        if (first && rank(Skill.HEADHUNTER, 55)) seenLate = 60;
        unseen = first || seenLate > 0;
        double far = victim.distanceTo(player);
        float more = (fury > 0 ? 0.1F : 0) + (adrenaline > 0 ? with(Perk.JUGGERNAUT, 0.1F) : 0) + (tired && way.close() && !(rank(Skill.SHINOBI, 55) && !player.onGround()) ? -0.2F : 0);
        if (player.getVehicle() != null && !way.close()) more += with(Perk.GEARHEAD, 0.25F);
        if (drifts(player)) more += with(Perk.ROAD_WARRIOR, 0.25F);
        if (head) more += with(Skill.HEADHUNTER, 10, 0.1F) + with(Skill.HEADHUNTER, 30, 0.15F) + (way == Way.PRECISE ? with(Perk.FOCUS, 0.1F) + with(Perk.DEADEYE, 0.1F) + (focus > 0 ? 0.15F : 0) : way == Way.THROWN ? with(Perk.JUGGLER, 2, 0.2F) : 0);
        if (unseen && (way == Way.THROWN || way == Way.BOW || held.is(ItemTags.AXES) || way == Way.BLADE && held.getItem() instanceof com.chromeneon.item.KnifeItem || bullet != null && bullet.silent())) more += with(Perk.KILLER_INSTINCT, 0.25F);
        switch (way) {
            case BLUNT -> {
                more += (kinetic > 0 ? 0.3F : 0) + (full ? with(Skill.SOLO, 45, 0.25F) : 0) + (held.isEmpty() ? with(Skill.SOLO, 20, 0.2F) : 0) + (body.rageLeft > 0 ? with(Skill.SOLO, 60, 0.3F) : 0);
                if (Gun.of(held) != null) more += with(Perk.SKULLCRACKER, 2 * (1 - stamina / 100));
            }
            case BLADE -> {
                if (!full) more += with(Skill.SHINOBI, 45, 0.25F);
                else if (dashed < 25 || !player.onGround()) more += with(Perk.FLASH_AND_THUNDERCLAP, dashed < 25 ? 0.5F : 0.25F);
                if (countered > 0 && has(Perk.SEEING_DOUBLE)) {
                    more += 0.5F;
                    countered = 0;
                    if (!Quiet.boss(victim)) Deck.stun(player, victim, 20);
                }
            }
            case SHOTGUN -> {
                if (far < 6) more += with(Perk.SPONTANEOUS_OBLITERATION, 2, 0.1F);
                if (tearShell > 0 || tearTick == tick) { more += 1; tearShell = 0; tearTick = tick; }
            }
            case PRECISE -> {
                if (deadeye(way, Gunner.of(player).aiming())) {
                    more += 0.1F;
                    if (has(Perk.LONG_SHOT) && bullet != null) amount *= bullet.gun().damage / Math.max(0.1F, bullet.gun().damageAt(bullet.travelled()));
                }
                if (bullet != null) more += with(Perk.NERVES_OF_TUNGSTEN_STEEL, 0.25F * (float) Math.min(1, bullet.travelled() / 40));
            }
            case SMART -> more += 0.05F * terminal + (Deck.on(player, Hack.OVERCLOCK) && Deck.count(player, victim) > 0 ? with(Perk.SMART_SYNERGY, 0.25F) : 0) + (head ? with(Perk.TARGET_LOCK_TRANSFER, 2, 0.1F) : 0);
            case BLAST -> more += 0.1F * pyro + with(Skill.ENGINEER, 20, 0.1F);
            case BOW -> {
                int power = source.getDirectEntity().getPersistentData().getIntOr("chromeneon_draw", 0);
                if (power > 0) more += with(Perk.BOLT, 2, 0.15F) + (power == 2 ? 0.3F + with(Skill.ENGINEER, 55, 0.1F) : with(Perk.IN_CHARGE, 0.1F));
                if (power == 2 && has(Perk.SHOCK_VALUE)) cut(victim, 1, 2);
            }
            default -> {}
        }
        if (way.close()) {
            if (tearMelee > 0) { more += 1; tearMelee = 0; }
            if (payback > 0) { more += 2; payback = 0; }
        }
        amount *= 1 + more;
        if (way == Way.HACK) return amount;
        // Critical hits
        float chance = 0.03F + s.above(Trait.REFLEXES) * Trait.CHANCE + (way.automatic() ? with(Perk.PRACTICE_MAKES_PERFECT, 0.07F * sharp) : 0) + (far < 5 ? with(Skill.SOLO, 40, 0.1F) : 0) + (body.slowLeft > 0 ? with(Skill.SHINOBI, 60, 0.4F) : 0) + (fury > 0 ? 0.3F : 0);
        if (has(Perk.STYLE_OVER_SUBSTANCE) && unseen && (crouched || dashed < 20)) chance = 1;
        if (way == Way.SHOTGUN) chance *= 0.5F; // it has seven chances
        if (player.getRandom().nextFloat() < chance) {
            amount *= 1.5F + s.above(Trait.COOL) * Trait.CRITICAL + (way.automatic() ? with(Perk.PRACTICE_MAKES_PERFECT, 0.07F * sharp) : 0) + (fury > 0 ? 0.5F : 0) + (way == Way.THROWN ? 0.2F * sleight : 0);
            DamageCounter.lucky(player, victim);
            player.level().sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY(0.6), victim.getZ(), 6, 0.2, 0.3, 0.2, 0.3);
            if (way == Way.THROWN && has(Perk.PARASITE)) player.heal(3);
        } else if (head && way == Way.THROWN && has(Perk.PARASITE)) player.heal(3);
        // Every seventh hit in a row on the same one
        if (way.automatic() && has(Perk.SALT_IN_THE_WOUND)) {
            if (salted != victim) { salted = victim; saltHits = 0; saltSum = 0; }
            if (++saltHits >= 7) {
                amount += Math.min(30, saltSum);
                saltHits = 0;
                saltSum = 0;
                DamageCounter.lucky(player, victim);
            } else saltSum += amount;
        }
        // Too much for a body to take
        if (way == Way.SHOTGUN && has(Perk.SPONTANEOUS_OBLITERATION, 3) && far < 7 && !Quiet.boss(victim) && !(victim instanceof Player)) {
            float hurt = 1 - victim.getHealth() / victim.getMaxHealth(), odds = 0.2F * Math.max(0.15F, hurt) + (far < 4 ? with(Perk.CLOSE_QUARTERS_CARNAGE, 0.1F) : 0);
            if (player.getRandom().nextFloat() < 1 - Math.pow(1 - odds, 0.2)) {
                tornNow = true;
                amount = Math.max(amount, victim.getHealth() * 6 + 20);
            }
        }
        return amount;
    }

    /** After a hit really did something. */
    void landed(ServerPlayer player, LivingEntity victim, DamageSource source, float amount) {
        Way way = of(player, source);
        if (way == null) return;
        if (victim instanceof Enemy) {
            float done = Math.min(amount, victim.getHealth());
            s.learn(player, way.skill, done);
            if (DamageCounter.strong && way.skill != Skill.HEADHUNTER) s.learn(player, Skill.HEADHUNTER, done * 0.5F);
        }
        if (off() || finishing) return;
        boolean full = body.combat.strength >= 0.9F, boss = Quiet.boss(victim);
        if (unseen && way != Way.HACK && has(Perk.GAG_ORDER) && !boss && victim instanceof Mob && seenLate == 0) Deck.stun(player, victim, 20);
        switch (way) {
            case BLUNT -> {
                if (full && has(Perk.BREAKTHROUGH)) cut(victim, 0.4F, 140);
                if (countered > 0 && clapRest == 0 && has(Perk.CLAPBACK) && !boss) {
                    clapRest = 200;
                    countered = 0;
                    Deck.stun(player, victim, 30);
                }
                if (has(Perk.RIP_AND_TEAR)) tearShell = 100;
            }
            case BLADE -> {
                if (has(Perk.SLAUGHTERHOUSE)) bleed(player, victim, 4);
                if (has(Perk.RIP_AND_TEAR)) tearShell = 100;
                if (body.tier(ImplantType.MONOWIRE) != null && player.getMainHandItem().isEmpty() && has(Perk.SIPHON) && meleeStamp != tick) ram(Deck.count(player, victim) > 0 ? 1 : 0.5F);
                meleeStamp = tick;
            }
            case SHOTGUN -> {
                if (has(Perk.DREAD)) cut(victim, 0.15F, 140);
                if (has(Perk.RIP_AND_TEAR)) tearMelee = 100;
            }
            case BLAST -> {
                if (!has(Perk.PYROMANIA, 3)) break;
                if (pyro < 5 && ++pyro == 5 && has(Perk.BURN_THIS_CITY)) give(player, new ItemStack(ModItems.GRENADES.get(Grenade.Kind.FRAG).get()));
                pyroLeft = 240;
            }
            case THROWN -> {
                if (has(Perk.SCORPION_STING, 2)) sting(player, victim);
                if (has(Perk.SLEIGHT_OF_HAND)) { sleight = Math.min(5, sleight + 1); sleightLeft = 160; }
            }
            case BOW -> { if (source.getDirectEntity().getPersistentData().getIntOr("chromeneon_draw", 0) == 2) bolted(player, victim); }
            default -> {}
        }
        if (way.automatic() && has(Perk.SHARPSHOOTER, 3)) { sharp = Math.min(7, sharp + 1); sharpLeft = 100; }
    }

    private void ram(float much) {
        body.ram = Math.min(body.ramLimit(), body.ram + much);
        body.changed = true;
    }

    /** Takes part of someone's armour away for a while. */
    private void cut(LivingEntity victim, float part, int ticks) {
        var armor = victim.getAttribute(Attributes.ARMOR);
        if (armor == null) return;
        var now = armor.getModifier(CUT);
        if (now != null && now.amount() < -part) return;
        armor.addOrUpdateTransientModifier(new AttributeModifier(CUT, -part, Operation.ADD_MULTIPLIED_TOTAL));
        cuts.removeIf(cut -> cut.on == victim);
        cuts.add(new Cut(victim, tick + ticks));
    }

    private static void bleed(ServerPlayer player, LivingEntity victim, int seconds) { victim.addEffect(new MobEffectInstance(ModEffects.BLEEDING.getHolder().orElseThrow(), seconds * 20 + 1, 0, false, false, true), player); }

    /** Poison from a thrown blade. */
    private void sting(ServerPlayer player, LivingEntity victim) {
        if (!has(Perk.CORROSION) && (victim instanceof SecurityDrone || victim.isInvertedHealAndHarm())) return;
        poisoned.removeIf(dot -> dot.on == victim);
        poisoned.add(new Dot(victim, 100));
        if (!has(Perk.NEUROTOXIN)) return;
        bleed(player, victim, 6);
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 1, false, false), player);
    }

    private void poison(ServerPlayer player) {
        for (Dot dot : List.copyOf(poisoned)) {
            boolean quick = has(Perk.ACCELERATED_TOXIN_ABSORPTION) && dot.on.getHealth() < dot.on.getMaxHealth() * 0.5F;
            dot.left--;
            if (dot.left % (quick ? 10 : 20) == 0 && dot.on.isAlive()) {
                dot.on.damageCooldownTime = 0;
                dot.on.hurtServer(player.level(), player.damageSources().indirectMagic(player, player), 1.4F);
                dot.on.damageCooldownTime = 0;
                player.level().sendParticles(ParticleTypes.ITEM_SLIME, dot.on.getX(), dot.on.getY(0.6), dot.on.getZ(), 5, 0.25, 0.3, 0.25, 0.02);
            }
            if (dot.left <= 0 || !dot.on.isAlive()) poisoned.remove(dot);
        }
    }

    void suffered(ServerPlayer player, float amount) { s.learn(player, Skill.SOLO, Math.min(amount, player.getHealth())); }

    void killed(ServerPlayer player, LivingEntity victim, DamageSource source) {
        s.beat(player, victim);
        if (off() || !(victim instanceof Enemy)) return;
        Way way = of(player, source);
        boolean head = DamageCounter.strong, hacked = Deck.count(player, victim) > 0, boss = Quiet.boss(victim), poison = poisoned.stream().anyMatch(dot -> dot.on == victim);
        float low = player.getHealth() / player.getMaxHealth();
        // Medicine and grenades
        if (has(Perk.GLUTTON_FOR_WAR)) {
            body.hurry(ImplantType.BLOOD_PUMP, 0.05F);
            if (!lastSupply.isEmpty() && player.getRandom().nextFloat() < 0.05F) give(player, lastSupply.copy());
        }
        if (has(Perk.BORROWED_TIME) && low < 0.25F) {
            body.hurry(ImplantType.BLOOD_PUMP, 1);
            for (var item : ModItems.SUPPLIES.values()) player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(new ItemStack(item.get())));
        }
        if (adrenaline > 0 && has(Perk.PAIN_TO_GAIN)) body.hurry(ImplantType.BLOOD_PUMP, 0.2F);
        // Things to pick up
        if (has(Perk.LUCKY_DAY) && player.getRandom().nextFloat() < 0.25F || hacked && has(Perk.FORCEKILL_CYPHER) && player.getRandom().nextFloat() < 0.25F) victim.spawnAtLocation(player.level(), scrap(player));
        if (dashed < 30 && has(Perk.MEAN_STREAK)) stamina = Math.min(100, stamina + 40);
        // Unseen
        if (unseen) {
            s.learn(player, Skill.HEADHUNTER, 6);
            if (has(Perk.QUICK_GETAWAY)) { getawayStacks = Math.min(2, getawayStacks + 1); getaway = 600; }
            if (has(Perk.CREEPING_DEATH) && player.isCrouching()) {
                player.heal(player.getMaxHealth() * 0.15F);
                stamina = Math.min(100, stamina + 15);
                creeping = 120;
            }
            if (rank(Skill.HEADHUNTER, 60)) body.hurry(ImplantType.OPTICAL_CAMO, 0.15F);
            if (has(Perk.SHADOWRUNNER)) for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24))) if (mob.getTarget() == player && mob.distanceTo(player) > 7 && !Quiet.boss(mob)) mob.setTarget(null);
        }
        if (way == Way.PRECISE) {
            if (focus > 0) {
                if (has(Perk.NO_SWEAT)) focusPrice *= 0.5F;
                if (head && has(Perk.HEAD_TO_HEAD)) focus = FOCUS_TIME;
            }
            if (head) {
                if (has(Perk.RINSE_AND_RELOAD)) { rinseStacks = Math.min(2, rinseStacks + 1); rinse = 200; }
                if (has(Perk.HIGH_NOON)) noon = 100;
                if (has(Perk.CALIFORNIA_REAPER)) stamina = Math.min(100, stamina + 30);
            }
        }
        if (way == Way.SHOTGUN && has(Perk.ONSLAUGHT)) Gunner.of(player).topUp(player, 0.2F);
        if (way == Way.SMART) {
            if (has(Perk.TERMINAL_VELOCITY)) { terminal = Math.min(3, terminal + 1); terminalLeft = 200; }
            if (has(Perk.RECIRCULATION)) ram(2 + Deck.cost(player, victim) * 0.5F);
        }
        if (hacked && has(Perk.SPECULATION)) ram(Deck.cost(player, victim) * 0.25F);
        if (Deck.on(player, Hack.OVERCLOCK) && has(Perk.BLOOD_DAEMON)) player.heal(4 * Math.max(hacked ? 1 : 0, Deck.waiting(player, victim)));
        if (has(Perk.JUGGLER, 3) && (way == Way.THROWN && head || poison)) com.chromeneon.item.KnifeItem.ready(player);
        if (hacked && victim instanceof SecurityDrone && has(Perk.CARHACKER)) explode(player, victim);
        if (tornNow || finishing || way == Way.BLAST || way == Way.SHOTGUN && victim.distanceTo(player) < 3.5F) torn(player, victim);
        tornNow = false;
        // Losing yourself in it
        int over = body.over();
        if (over > 0 && has(Perk.EDGERUNNER) && player.getRandom().nextFloat() < over * 0.005F + (boss ? 0.2F : 0)) rage(player);
    }

    /** Not much is left of someone. */
    private void torn(ServerPlayer player, LivingEntity victim) {
        player.level().sendParticles(ParticleTypes.CRIMSON_SPORE, victim.getX(), victim.getY(0.5), victim.getZ(), 40, 0.4, 0.5, 0.4, 0.2);
        if (tornNow) Cyberware.play(player, ModSounds.OBLITERATE.get(), 1);
        if (has(Perk.RUSH_OF_BLOOD)) bloodRush = 160;
        if (adrenaline > 0 && has(Perk.BLOODLUST)) lend(player, 4);
        if (has(Perk.SLAUGHTERHOUSE)) stamina = Math.min(100, stamina + 25);
        if (has(Perk.DREAD)) for (LivingEntity near : enemies(victim, player, 6)) cut(near, 0.15F, 140);
    }

    private void rage(ServerPlayer player) {
        boolean first = fury == 0;
        fury = 240;
        if (!first) return;
        Cyberware.play(player, ModSounds.RAGE_START.get(), 0.9F);
        if (rank(Skill.ENGINEER, 60)) emp(player);
    }

    private static void give(ServerPlayer player, ItemStack stack) { player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY); }

    /** What is left in the pockets, or the wreck. */
    private static ItemStack scrap(ServerPlayer player) {
        Item[] kinds = {Items.IRON_INGOT, Items.COPPER_INGOT, Items.REDSTONE, Items.GOLD_NUGGET, Items.GUNPOWDER, Items.QUARTZ};
        int which = player.getRandom().nextInt(kinds.length);
        return new ItemStack(kinds[which], which == 0 ? 1 : 1 + player.getRandom().nextInt(3));
    }

    private static List<LivingEntity> enemies(ServerPlayer player, double reach) { return enemies(player, player, reach); }
    private static List<LivingEntity> enemies(LivingEntity around, ServerPlayer player, double reach) {
        return player.level().getEntitiesOfClass(LivingEntity.class, around.getBoundingBox().inflate(reach), near -> near != around && Quiet.mayHurt(player, near) && SmartAim.isEnemy(near) && near.distanceTo(around) <= reach + near.getBbWidth() * 0.5);
    }

    private static void zap(ServerPlayer player, LivingEntity victim, float amount) {
        victim.damageCooldownTime = 0;
        victim.hurtServer(player.level(), new DamageSource(player.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.LIGHTNING_BOLT), player), amount);
        victim.damageCooldownTime = 0;
        player.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY(0.6), victim.getZ(), 14, 0.25, 0.4, 0.25, 0.4);
    }

    private void emp(ServerPlayer player) {
        Burst.spawn(player.level(), Burst.Kind.HACK_BLAST, Tier.GOLD, player.position().add(0, 1, 0), 0, 0);
        Cyberware.play(player, ModSounds.GRENADE_EMP.get(), 1);
        for (LivingEntity near : enemies(player, 6)) {
            boolean metal = near instanceof SecurityDrone || Quiet.chromed(near);
            zap(player, near, metal ? 10 : 4);
            if (metal && near.isAlive()) Deck.stun(player, near, 60);
        }
    }

    private void explode(ServerPlayer player, LivingEntity from) {
        Burst.spawn(player.level(), Burst.Kind.BLAST, Tier.COPPER, from.position().add(0, 0.5, 0), 0, 0);
        player.level().sendParticles(ParticleTypes.EXPLOSION, from.getX(), from.getY(0.5), from.getZ(), 3, 0.4, 0.4, 0.4, 0);
        Cyberware.play(player, ModSounds.ROCKET_BLAST.get(), 1);
        for (LivingEntity near : enemies(from, player, 4)) near.hurtServer(player.level(), player.damageSources().explosion(player, player), 10);
    }

    /** A big power was switched on. */
    void used(ServerPlayer player) { if (has(Perk.TICKING_TIME_BOMB) && !off()) ticking = 60; }

    float seen(ServerPlayer player) { return off() ? 1 : (player.isCrouching() ? has(Perk.BLIND_SPOT) ? 0.65F : 1 : 1) * (1 - with(Skill.HEADHUNTER, 5, 0.1F)) * (1 - with(Skill.HEADHUNTER, 25, 0.1F)); }
    float camoTime() { return 1 + with(Perk.VANISHING_ACT, 0.3F) + with(Skill.HEADHUNTER, 40, 0.2F); }
    /** With Vanishing Act the first quiet strike from camouflage doesn't give you away. */
    boolean staysHidden(ServerPlayer player) { return has(Perk.VANISHING_ACT) && player.isCrouching() && unseen; }

    // ---- Bows --------------------------------------------------------------------------------------------------------

    private int drawn; // what kind of shot leaves the bow this tick: 0 half, 1 full, 2 a Bolt
    private int drawnAt = -1;
    /** Ticks after full draw in which letting go makes a Bolt, or 0 without the perk. Your own game asks this too. */
    public int boltWindow() { return has(Perk.BOLT, 3) ? has(Perk.INTERNAL_CLOCK) ? BOLT_LONG : BOLT_WINDOW : 0; }

    void looses(ServerPlayer player, int charge) {
        drawn = charge < 20 ? 0 : charge <= 20 + boltWindow() && boltWindow() > 0 ? 2 : 1;
        drawnAt = player.tickCount;
        spend(8);
        if (drawn != 2) return;
        if (has(Perk.LIGHTNING_STORM)) { storm = Math.min(3, storm + 1); stormLeft = 200; }
        Cyberware.play(player, ModSounds.BOLT_SHOT.get(), 1);
    }

    void arrow(ServerPlayer player, AbstractArrow arrow) {
        if (arrow instanceof ThrownTrident) return;
        if (player.getMainHandItem().getItem() instanceof net.minecraft.world.item.CrossbowItem || player.getOffhandItem().getItem() instanceof net.minecraft.world.item.CrossbowItem) { // always fully drawn
            arrow.getPersistentData().putInt("chromeneon_draw", 1);
            return;
        }
        if (drawnAt != player.tickCount || drawn == 0) return;
        arrow.getPersistentData().putInt("chromeneon_draw", drawn);
        if (drawn == 1 && has(Perk.IN_CHARGE)) arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1.2));
    }

    private void bolted(ServerPlayer player, LivingEntity victim) {
        player.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY(0.6), victim.getZ(), 20, 0.3, 0.4, 0.3, 0.6);
        if (has(Perk.CHAIN_LIGHTNING)) enemies(victim, player, 6).stream().sorted(java.util.Comparator.comparingDouble(near -> near.distanceToSqr(victim))).limit(3).forEach(near -> zap(player, near, 5));
    }

    // ---- Finishers, quick strikes and the ground slam ----------------------------------------------------------------

    /** What is left of someone's health when they can be finished. */
    private float ripe(LivingEntity victim) {
        float part = Quiet.boss(victim) ? 0.06F : 0.2F;
        return has(Perk.OPPORTUNIST) && (victim.getActiveEffects().stream().anyMatch(e -> e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) || poisoned.stream().anyMatch(dot -> dot.on == victim)) ? part * 1.5F : part;
    }

    /** Someone in front of you who has had enough, or null. */
    private LivingEntity finishable(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        Way way = holding(player);
        boolean wire = held.isEmpty() && body.tier(ImplantType.MONOWIRE) != null, knife = held.getItem() instanceof com.chromeneon.item.KnifeItem;
        double reach = knife && has(Perk.ACT_OF_MERCY) ? 14 : way == Way.BLADE && has(Perk.BLADERUNNER, 3) ? has(Perk.GOING_THE_DISTANCE) ? 8 : 4 : wire && has(Perk.LIVE_WIRE) ? 3 + Stats.wireReach(body.tier(ImplantType.MONOWIRE)) : way == Way.BLUNT && has(Perk.SAVAGE_SLING) ? 4 : 0;
        if (reach == 0 || !player.isAlive() || player.isSpectator()) return null;
        LivingEntity victim = SmartAim.find(player, player.getYRot(), player.getXRot(), (int) Math.ceil(reach), 14);
        return victim != null && !(victim instanceof Player) && SmartAim.isEnemy(victim) && victim.distanceTo(player) <= reach + victim.getBbWidth() * 0.5 && victim.getHealth() <= victim.getMaxHealth() * ripe(victim) ? victim : null;
    }

    /** The quick melee key: finish someone, slam the ground, or strike with the gun in your hand. */
    void strike(ServerPlayer player) {
        if (off() || !player.isAlive() || player.isSpectator()) return;
        LivingEntity victim = finishable(player);
        Way way = holding(player);
        if (victim != null) finish(player, victim);
        else if (way == Way.BLUNT && has(Perk.QUAKE, 3)) quake(player);
        else if (Gun.of(player.getMainHandItem()) != null) bash(player);
    }

    private void finish(ServerPlayer player, LivingEntity victim) {
        ItemStack held = player.getMainHandItem();
        Way way = holding(player);
        boolean knife = held.getItem() instanceof com.chromeneon.item.KnifeItem && has(Perk.ACT_OF_MERCY), wire = held.isEmpty() && body.tier(ImplantType.MONOWIRE) != null && has(Perk.LIVE_WIRE), sling = way == Way.BLUNT;
        Vec3 to = victim.position().subtract(player.position()), middle = SmartAim.middle(victim);
        double far = to.horizontalDistance();
        if (!knife && !wire && far > 1.8) { // you are there before they notice
            Vec3 push = to.multiply(1, 0, 1).normalize().scale(Math.min(1.6, (far - 1.2) * 0.42));
            player.setDeltaMovement(push.x, 0.08, push.z);
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        Vec3 look = player.getLookAngle();
        Burst.spawn(player.level(), sling ? Burst.Kind.PUNCH : Burst.Kind.CUT, Tier.NETHERITE, middle.subtract(look.scale(victim.getBbWidth() * 0.5 + 0.3)), player.getYRot(), player.getXRot());
        Cyberware.play(player, ModSounds.FINISHER.get(), 1);
        finishing = true;
        tornNow = true;
        try {
            victim.damageCooldownTime = 0;
            victim.hurtServer(player.level(), player.damageSources().playerAttack(player), victim.getHealth() * 8 + 40);
        } finally {
            finishing = false;
            tornNow = false;
        }
        player.heal(player.getMaxHealth() * (wire && way == Way.BLADE && !knife && !has(Perk.BLADERUNNER, 3) ? 0.15F : sling ? 0.2F : 0.25F) + with(Skill.SOLO, 50, 5));
        if (wire) ram(5);
        if (way == Way.BLADE && has(Perk.FLASH_OF_STEEL)) flash = 120;
        if (knife && has(Perk.POUNCE)) { com.chromeneon.item.KnifeItem.ready(player); payback = 100; stamina = Math.min(100, stamina + 30); }
        if (sling && player.isCrouching()) for (LivingEntity near : enemies(player, 6)) { // thrown at the others
            Vec3 way2 = near.position().subtract(player.position());
            if (way2.normalize().dot(look) < 0.6) continue;
            near.hurtServer(player.level(), player.damageSources().playerAttack(player), 8);
            near.knockback(1, -look.x, -look.z, player.damageSources().playerAttack(player), 8);
        }
        Cyberware.giveGoal(player, "finisher", "finished");
    }

    private void quake(ServerPlayer player) {
        if (quakeRest > 0 || stamina < 20) return;
        quakeRest = QUAKE_REST;
        spend(20);
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        if (player.onGround()) {
            slam(player, 0);
            return;
        }
        slamming = true;
        player.setDeltaMovement(player.getDeltaMovement().x * 0.4, -1.3, player.getDeltaMovement().z * 0.4);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private void slam(ServerPlayer player, double fallen) {
        float high = has(Perk.EPICENTER) ? (float) Math.min(1.5, fallen / 8) : 0, reach = 4 + 2.5F * high, damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.8 + 3) * (1 + high);
        Cyberware.play(player, ModSounds.PSYCHO_SLAM.get(), 1);
        Burst.spawn(player.level(), Burst.Kind.SLAM, Tier.COPPER, player.position().add(0, 0.1, 0), player.getYRot(), 0, reach / 4);
        for (LivingEntity near : enemies(player, reach)) {
            if (!player.hasLineOfSight(near)) continue;
            near.damageCooldownTime = 0;
            finishing = true; // its own damage, nothing on top
            try { near.hurtServer(player.level(), player.damageSources().playerAttack(player), damage); } finally { finishing = false; }
            if (!Quiet.boss(near) && player.getRandom().nextFloat() < 0.5F) Deck.stun(player, near, 30);
            near.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, false, false), player);
            near.knockback(0.5, player.getX() - near.getX(), player.getZ() - near.getZ(), player.damageSources().playerAttack(player), damage);
            if (has(Perk.AFTERSHOCK)) stamina = Math.min(100, stamina + 30);
            if (has(Perk.RIPPLE_EFFECT)) player.heal(player.getMaxHealth() * 0.15F);
        }
    }

    /** A strike with the gun in your hand. */
    private void bash(ServerPlayer player) {
        if (bashRest > 0) return;
        bashRest = 14;
        Gunner.of(player).bash(player);
        LivingEntity victim = SmartAim.find(player, player.getYRot(), player.getXRot(), 4, 30);
        if (victim == null || victim.distanceTo(player) > 3.2 + victim.getBbWidth() * 0.5 || !Quiet.mayHurt(player, victim) || victim instanceof Player other && !player.canHarmPlayer(other)) return;
        Vec3 look = player.getLookAngle();
        body.combat.strength = 1;
        victim.damageCooldownTime = 0;
        victim.hurtServer(player.level(), player.damageSources().playerAttack(player), 4);
        victim.knockback(0.7, -look.x, -look.z, player.damageSources().playerAttack(player), 4);
        spend(12);
        Cyberware.play(player, ModSounds.BASH.get(), 0.9F);
        Burst.spawn(player.level(), Burst.Kind.PUNCH, Tier.IRON, SmartAim.middle(victim).subtract(look.scale(0.5)), player.getYRot(), player.getXRot());
    }

    /** You picked up a blade that you had thrown into someone. */
    public void retrieved() { if (has(Perk.PAY_IT_FORWARD)) payback = 200; }
    /** What is left of the time until a thrown knife is back in your hand. */
    public float recovery() { return off() ? 1 : (1 - with(Perk.SCORPION_STING, 0.15F)) * (1 - with(Perk.JUGGLER, 0.15F)) * (1 - with(Skill.HEADHUNTER, 45, 0.3F)); }
}
