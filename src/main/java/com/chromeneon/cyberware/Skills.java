package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import com.chromeneon.mob.*;
import com.chromeneon.network.DamageCounter;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Bullet;
import com.chromeneon.weapon.Gun;
import com.chromeneon.weapon.KatanaItem;
import com.chromeneon.weapon.Rocket;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What you have learned. Skills go up by using them, and Street Cred by winning fights and finishing jobs.
 * Every level of Street Cred is a point for a perk. It is part of your body's data, so your own game knows it too, and you keep it when you die.
 */
public final class Skills {
    /** The highest Street Cred, and the levels it takes to start over. */
    public static final int MOST_CRED = 25, FORGET_PRICE = 10;
    private static final Identifier PERKS = ChromeNeon.id("perks");
    private static final int WIND_REST = 60, BLOOD_TIME = 200, BLOOD_MOST = 5, RHYTHM_AT = 6;

    // How strong the perks are
    public static final float THICK = 0.06F, STUBBORN = 0.25F, STUBBORN_BELOW = 1 / 3F, WIND = 2, KNUCKLES = 0.12F, SHELLS = 0.15F, WEIGHT = 6, FEET = 0.06F, LANDING = 0.5F, SIDESTEP = 0.12F, RECOVERY = 0.8F,
            SALVAGE = 0.2F, BENCH = 0.5F, CHROME = 12, BUS = 1.2F, LOOK_REST = 0.6F, ROOTS = 1.25F, ACCESS = 1.2F, STEPS = 0.5F, BREATH = 0.8F, HEAD = 0.12F, BLOOD = 0.04F, FINISH = 0.2F, FINISH_BELOW = 0.3F, FIRST = 0.4F;
    public static final int MEMORY = 2, CODE = 2, LOOK_RANGE = 8;

    private final int[] levels = new int[Skill.values().length];
    private final float[] progress = new float[levels.length];
    private int cred;
    private float credProgress;
    private final Set<Perk> perks = EnumSet.noneOf(Perk.class);

    /** Only the tests set this: nobody learns anything, so their numbers stay the same. */
    static boolean paused;

    // Only while you play
    private boolean news;
    private int windRest, bloodLeft, blood, streak;
    private ServerPlayer shaped;

    // ---- Reading -----------------------------------------------------------------------------------------------------

    public int level(Skill skill) { return levels[skill.ordinal()]; }
    /** How far you are to the next level, from 0 to 1. */
    public float part(Skill skill) { return level(skill) >= Skill.MOST ? 1 : progress[skill.ordinal()] / Skill.price(level(skill)); }
    public int cred() { return cred; }
    public float credPart() { return cred >= MOST_CRED ? 1 : credProgress / credPrice(cred); }
    public static int credPrice(int level) { return 30 + 12 * level; }
    public boolean has(Perk perk) { return perks.contains(perk); }
    /** Points you haven't spent yet. */
    public int points() { return cred - perks.stream().mapToInt(Perk::price).sum(); }
    public boolean can(Perk perk) { return !has(perk) && level(perk.skill) >= perk.from && points() >= perk.price(); }
    public boolean any() { return cred > 0 || credProgress > 0 || java.util.Arrays.stream(levels).sum() > 0; }
    public int spent() { return perks.size(); }
    private float with(Perk perk, float factor) { return has(perk) ? factor : 1; }

    float restPart() { return with(Perk.QUICK_RECOVERY, RECOVERY); }
    float recoil() { return with(Perk.STEADY_BREATH, BREATH); }
    float refill() { return with(Perk.FAST_BUS, BUS); }
    float scanRest() { return with(Perk.LONG_LOOK, LOOK_REST); }
    /** Extra blocks for your eyes, RAM for your deck, and Humanity. */
    int outlines() { return has(Perk.LONG_LOOK) ? LOOK_RANGE : 0; }
    int ram() { return has(Perk.SPARE_MEMORY) ? MEMORY : 0; }
    int humanity() { return has(Perk.BUILT_FOR_CHROME) ? (int) CHROME : 0; }
    /** How much stronger your quickhacks are, and how much longer they last. */
    float hackPower() { return (1 + level(Skill.INTELLIGENCE) * Skill.EACH) * with(Perk.ROOT_ACCESS, ACCESS); }
    float hackTime() { return with(Perk.DEEP_ROOTS, ROOTS); }

    // ---- Saving ------------------------------------------------------------------------------------------------------

    CompoundTag write() {
        var tag = new CompoundTag();
        for (Skill skill : Skill.values()) {
            tag.putInt(skill.id(), level(skill));
            tag.putFloat(skill.id() + "_part", progress[skill.ordinal()]);
        }
        tag.putInt("cred", cred);
        tag.putFloat("cred_part", credProgress);
        for (Perk perk : perks) tag.putBoolean("perk_" + perk.id(), true);
        return tag;
    }

    void read(CompoundTag tag) {
        for (Skill skill : Skill.values()) {
            levels[skill.ordinal()] = Math.clamp(tag.getIntOr(skill.id(), 0), 0, Skill.MOST);
            progress[skill.ordinal()] = tag.getFloatOr(skill.id() + "_part", 0);
        }
        cred = Math.clamp(tag.getIntOr("cred", 0), 0, MOST_CRED);
        credProgress = tag.getFloatOr("cred_part", 0);
        perks.clear();
        for (Perk perk : Perk.values()) if (tag.getBooleanOr("perk_" + perk.id(), false)) perks.add(perk);
    }

    // ---- Learning ----------------------------------------------------------------------------------------------------

    /** Practice with a skill. */
    public void learn(ServerPlayer player, Skill skill, float amount) {
        int i = skill.ordinal();
        if (paused || amount <= 0 || levels[i] >= Skill.MOST || player.isCreative() || player.isSpectator()) return;
        progress[i] += amount;
        news = true;
        int before = levels[i];
        while (levels[i] < Skill.MOST && progress[i] >= Skill.price(levels[i])) progress[i] -= Skill.price(levels[i]++);
        if (levels[i] == before) return;
        if (levels[i] >= Skill.MOST) {
            progress[i] = 0;
            Cyberware.giveGoal(player, "mastered", "learned");
        }
        boolean opens = Perk.of(skill).stream().anyMatch(perk -> perk.from > before && perk.from <= levels[i]);
        tell(player, Component.translatable(opens ? "hud.chromeneon.skill.opens" : "hud.chromeneon.skill", skill.title(), levels[i]), skill.colour, ModSounds.SKILL_UP.get());
    }

    /** People talk about what you did. */
    public void earn(ServerPlayer player, float amount) {
        if (paused || amount <= 0 || cred >= MOST_CRED || player.isCreative() || player.isSpectator()) return;
        credProgress += amount;
        news = true;
        int before = cred;
        while (cred < MOST_CRED && credProgress >= credPrice(cred)) credProgress -= credPrice(cred++);
        if (cred == before) return;
        if (cred >= 5) Cyberware.giveGoal(player, "cred", "earned");
        if (cred >= MOST_CRED) {
            credProgress = 0;
            Cyberware.giveGoal(player, "legend", "earned");
        }
        tell(player, Component.translatable("hud.chromeneon.cred", cred, points(), Component.keybind("key.chromeneon.skills")), 0xFCE83A, ModSounds.CRED_UP.get());
    }

    private void tell(ServerPlayer player, Component text, int colour, SoundEvent sound) {
        player.sendOverlayMessage(text.copy().withColor(colour));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.7F, 1);
        Cyberware.of(player).changed = true;
    }

    /** Spends points on a perk. */
    public boolean take(ServerPlayer player, Perk perk) {
        if (!can(perk)) return false;
        perks.add(perk);
        changed(player);
        Cyberware.play(player, ModSounds.PERK.get(), 0.8F);
        Cyberware.giveGoal(player, "perk", "learned");
        return true;
    }

    /** Gives all points back for some experience levels. */
    public boolean forget(ServerPlayer player) {
        if (perks.isEmpty() || !player.hasInfiniteMaterials() && player.experienceLevel < FORGET_PRICE) return false;
        if (!player.hasInfiniteMaterials()) player.giveExperienceLevels(-FORGET_PRICE);
        perks.clear();
        changed(player);
        Cyberware.play(player, ModSounds.HACK_OUT.get(), 0.8F);
        return true;
    }

    /** For the test command. */
    void set(ServerPlayer player, int level, int cred) {
        java.util.Arrays.fill(levels, Math.clamp(level, 0, Skill.MOST));
        java.util.Arrays.fill(progress, 0);
        this.cred = Math.clamp(cred, 0, MOST_CRED);
        credProgress = 0;
        if (points() < 0) perks.clear();
        perks.removeIf(perk -> level(perk.skill) < perk.from);
        changed(player);
    }

    private void changed(ServerPlayer player) {
        shaped = null;
        shape(player);
        Cyberware body = Cyberware.of(player);
        body.humanity = Math.min(body.humanity, body.limit());
        body.changed = true;
    }

    // ---- Every tick --------------------------------------------------------------------------------------------------

    void tick(ServerPlayer player, int age) {
        if (windRest > 0) windRest--;
        if (bloodLeft > 0 && --bloodLeft == 0) blood = 0;
        if (shaped != player) shape(player);
        if (news && age % 20 == 0) {
            news = false;
            Cyberware.of(player).changed = true;
        }
    }

    /** Perks that change the body itself. */
    private void shape(ServerPlayer player) {
        shaped = player;
        set(player, Attributes.MAX_HEALTH, has(Perk.HEAVYWEIGHT) ? WEIGHT : 0, AttributeModifier.Operation.ADD_VALUE);
        set(player, Attributes.MOVEMENT_SPEED, has(Perk.LIGHT_FEET) ? FEET : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, double extra, AttributeModifier.Operation how) {
        var value = player.getAttribute(attribute);
        if (value == null) return;
        if (extra == 0) value.removeModifier(PERKS);
        else value.addOrUpdateTransientModifier(new AttributeModifier(PERKS, extra, how));
    }

    // ---- In a fight --------------------------------------------------------------------------------------------------

    /** Which skill a hit belongs to, or null. */
    public static Skill of(ServerPlayer player, DamageSource source) {
        var with = source.getDirectEntity();
        if (with instanceof Bullet bullet) return switch (bullet.gun()) {
            case SHOTGUN -> Skill.BODY;
            case SMG -> Skill.REFLEXES;
            case SMART_RIFLE -> Skill.INTELLIGENCE;
            case PISTOL, REVOLVER, SNIPER -> Skill.COOL;
        };
        if (with instanceof Rocket || with instanceof com.chromeneon.weapon.Grenade) return Skill.TECH;
        if (source.is(DamageTypes.LIGHTNING_BOLT)) return Skill.INTELLIGENCE; // quickhacks
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return Skill.COOL;
        if (with != player || !source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MACE_SMASH)) return null;
        ItemStack held = player.getMainHandItem();
        Cyberware body = Cyberware.of(player);
        if (held.getItem() instanceof KatanaItem || held.is(ItemTags.SWORDS) || held.is(ItemTags.SPEARS)) return Skill.REFLEXES;
        if (held.isEmpty() && (body.tier(ImplantType.MANTIS_BLADES) != null && body.bladesOut || body.tier(ImplantType.MONOWIRE) != null)) return Skill.REFLEXES;
        return Skill.BODY;
    }

    private static boolean blade(ServerPlayer player, DamageSource source) { return source.getDirectEntity() == player && of(player, source) == Skill.REFLEXES; }

    /** A hit on you, after your implants. */
    float soften(ServerPlayer player, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL)) return amount * with(Perk.CAT_LANDING, LANDING);
        amount *= with(Perk.THICK_SKIN, 1 - THICK);
        if (has(Perk.STUBBORN) && player.getHealth() < player.getMaxHealth() * STUBBORN_BELOW) amount *= 1 - STUBBORN;
        if (blood > 0) amount *= 1 - BLOOD * blood;
        return amount;
    }

    /** Whether you step out of the way. */
    boolean avoids(ServerPlayer player, DamageSource source) { return has(Perk.SIDESTEP) && source.is(DamageTypeTags.IS_PROJECTILE) && player.getRandom().nextFloat() < SIDESTEP; }

    /** A hit of yours, after your implants. */
    float strengthen(ServerPlayer player, LivingEntity victim, DamageSource source, float amount) {
        if (player.hasEffect(com.chromeneon.registry.ModEffects.RED_HAZE.getHolder().orElseThrow())) amount *= 1 + com.chromeneon.item.SupplyItem.HAZE_POWER;
        Skill skill = of(player, source);
        if (skill == null) return amount;
        if (!source.is(DamageTypes.LIGHTNING_BOLT)) amount *= 1 + level(skill) * Skill.EACH; // a quickhack has it already
        if (source.getDirectEntity() instanceof Bullet bullet) {
            if (bullet.gun() == Gun.SHOTGUN) amount *= with(Perk.BUCKSHOT, 1 + SHELLS);
            if (DamageCounter.strong) amount *= with(Perk.HEADHUNTER, 1 + HEAD);
            if (has(Perk.RHYTHM) && bullet.gun().automatic && ++streak >= RHYTHM_AT) {
                streak = 0;
                amount *= 2;
                DamageCounter.lucky(player, victim);
            }
        } else if (skill == Skill.BODY) amount *= with(Perk.HARD_KNUCKLES, 1 + KNUCKLES);
        if (has(Perk.FINISHER) && victim.getHealth() < victim.getMaxHealth() * FINISH_BELOW) amount *= 1 + FINISH;
        if (has(Perk.FIRST_STRIKE) && victim instanceof Mob mob && mob.getTarget() != player && mob.getLastHurtByMob() != player) amount *= 1 + FIRST;
        return amount;
    }

    /** After a hit really did something. */
    void practise(ServerPlayer player, LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof Enemy)) return;
        Skill skill = of(player, source);
        if (skill == null) return;
        amount = Math.min(amount, victim.getHealth());
        learn(player, skill, amount);
        if (DamageCounter.strong && skill != Skill.COOL) learn(player, Skill.COOL, amount * 0.5F);
        if (skill == Skill.INTELLIGENCE && source.getDirectEntity() instanceof Bullet) learn(player, Skill.REFLEXES, amount * 0.35F);
    }

    /** You learn from getting hit, too. */
    void suffered(ServerPlayer player, float amount) { learn(player, Skill.BODY, Math.min(amount, player.getHealth()) * 1.5F); }

    void killed(ServerPlayer player, LivingEntity victim, DamageSource source) {
        earn(player, worth(victim));
        if (!(victim instanceof Enemy)) return;
        if (player.isCrouching()) learn(player, Skill.COOL, 8);
        if (has(Perk.SECOND_WIND) && windRest == 0 && player.getHealth() < player.getMaxHealth()) {
            windRest = WIND_REST;
            player.heal(WIND);
            Cyberware.play(player, ModSounds.KILL_HEAL.get(), 0.4F);
        }
        if (has(Perk.MOMENTUM) && blade(player, source)) player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1, false, false, true));
        if (has(Perk.COLD_BLOOD)) {
            blood = Math.min(BLOOD_MOST, blood + 1);
            bloodLeft = BLOOD_TIME;
        }
        if (has(Perk.SALVAGED_CODE) && Deck.hacked(player, victim)) {
            Cyberware body = Cyberware.of(player);
            body.ram = Math.min(body.ramLimit(), body.ram + CODE);
            body.changed = true;
        }
        if (has(Perk.SCAVENGER) && player.getRandom().nextFloat() < SALVAGE) victim.spawnAtLocation(player.level(), scrap(player));
    }

    /** What is left in the pockets, or the wreck. */
    private static ItemStack scrap(ServerPlayer player) {
        Item[] kinds = {Items.IRON_INGOT, Items.COPPER_INGOT, Items.REDSTONE, Items.GOLD_NUGGET, Items.GUNPOWDER, Items.QUARTZ};
        int which = player.getRandom().nextInt(kinds.length);
        return new ItemStack(kinds[which], which == 0 ? 1 : 1 + player.getRandom().nextInt(3));
    }

    /** How much people talk about beating someone. */
    public static float worth(LivingEntity victim) {
        return switch (victim) {
            case Rook rook -> 300;
            case Kiln kiln -> 300;
            case Keeper keeper -> 120;
            case Cyberpsycho psycho -> 90;
            case Ganger ganger -> ganger.corporate() ? 10 : 6;
            case SecurityDrone drone -> 5;
            case LivingEntity other -> other instanceof Enemy ? Math.min(60, other.getMaxHealth() / 25) : 0;
        };
    }

    // ---- At the Tech Bench -------------------------------------------------------------------------------------------

    /** What the bench gives back at once, in place of half the price. */
    public static boolean lucky(ServerPlayer player) { return Cyberware.of(player).skills.has(Perk.LUCKY_SALVAGE) && player.getRandom().nextFloat() < SALVAGE; }
    public static boolean isAmmo(ItemStack stack) { for (Gun gun : Gun.values()) if (stack.is(gun.ammo())) return true; return false; }
    /** Making something teaches you more the longer it takes. */
    public static void made(ServerPlayer player, int ticks) { Cyberware.of(player).skills.learn(player, Skill.TECH, 6 + ticks / 4F); }

    /** Someone sneaking with soft steps is noticed from half as far. */
    float seen(ServerPlayer player) { return has(Perk.SOFT_STEPS) && player.isCrouching() ? STEPS : 1; }

}
