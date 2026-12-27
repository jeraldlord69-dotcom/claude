package com.chromeneon.cyberware;

import com.chromeneon.mob.*;
import com.chromeneon.registry.ModSounds;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * Your level, attributes, perks, skills and Street Cred. Every level is one point for an attribute and one for a perk, like in Cyberpunk 2077.
 * It is part of your body's data, so your own game knows it too, and you keep it when you die. What the perks do is in Perks.
 */
public final class Skills {
    public static final int MOST_LEVEL = 60, MOST_CRED = 50;

    private int level = 1, cred, shards;
    private float progress, credProgress;
    private final int[] traits = new int[Trait.values().length], ranks = new int[Skill.values().length];
    private final float[] practice = new float[ranks.length];
    private final Map<Perk, Integer> perks = new EnumMap<>(Perk.class);
    private boolean traitsReset; // attributes can be placed anew only once
    public final Perks perk;

    /** Only the tests set this: nobody learns or tires, so their numbers stay the same. */
    static boolean paused;
    private boolean news;

    Skills(Cyberware body) {
        perk = new Perks(this, body);
        java.util.Arrays.fill(traits, Trait.LEAST);
    }

    /** The skills of this player, on the server or on their own screen. Null for others on your screen, because your game doesn't know theirs. */
    public static Skills of(Player player) {
        if (player instanceof ServerPlayer known) return Cyberware.of(known).skills;
        return player != null && player.isLocalPlayer() ? Cyberware.shown.skills : null;
    }
    public static boolean has(Player player, Perk perk) { return has(player, perk, 1); }
    public static boolean has(Player player, Perk perk, int level) { Skills skills = of(player); return skills != null && skills.has(perk, level); }

    // ---- Reading -----------------------------------------------------------------------------------------------------

    public int level() { return level; }
    /** How far you are to the next level, from 0 to 1. */
    public float levelPart() { return level >= MOST_LEVEL ? 1 : progress / levelPrice(level); }
    public static int levelPrice(int level) { return 50 + 14 * level; }
    public int cred() { return cred; }
    public float credPart() { return cred >= MOST_CRED ? 1 : credProgress / credPrice(cred); }
    public static int credPrice(int cred) { return 25 + 6 * cred; }
    public int trait(Trait trait) { return traits[trait.ordinal()]; }
    /** How far an attribute is above where everyone starts. */
    int above(Trait trait) { return trait(trait) - Trait.LEAST; }
    public int rank(Skill skill) { return ranks[skill.ordinal()]; }
    public boolean rank(Skill skill, int from) { return rank(skill) >= from; }
    public float part(Skill skill) { return rank(skill) >= Skill.MOST ? 1 : practice[skill.ordinal()] / Skill.price(rank(skill)); }
    public int level(Perk perk) { return perks.getOrDefault(perk, 0); }
    public boolean has(Perk perk) { return level(perk) > 0; }
    public boolean has(Perk perk, int from) { return level(perk) >= from; }

    /** Points you haven't spent yet. */
    public int perkPoints() {
        int all = level - 1 + shards;
        for (int rank : ranks) all += (rank >= Skill.POINT ? 1 : 0) + (rank >= Skill.SECOND_POINT ? 1 : 0);
        return all - spent();
    }
    public int spent() { return perks.values().stream().mapToInt(i -> i).sum(); }
    public int spent(Trait trait) { return perks.entrySet().stream().filter(e -> e.getKey().trait == trait).mapToInt(Map.Entry::getValue).sum(); }
    public int traitPoints() {
        int all = Trait.START_POINTS + level - 1;
        for (Trait trait : Trait.values()) all -= above(trait);
        return all;
    }
    public boolean canReset() { return !traitsReset && traitPoints() < Trait.START_POINTS + level - 1; }

    /** Whether its attribute is high enough and everything below it is complete. */
    public boolean open(Perk perk) { return trait(perk.trait) >= perk.from() && perk.needs().stream().allMatch(below -> level(below) >= below.levels); }
    public boolean can(Perk perk) { return level(perk) < perk.levels && open(perk) && perkPoints() > 0; }
    /** Whether you can give back a level of it: nothing above may still stand on it. */
    public boolean canReturn(Perk perk) { return has(perk) && perks.keySet().stream().noneMatch(other -> has(other) && other.needs().contains(perk)); }
    public boolean canRaise(Trait trait) { return trait(trait) < Trait.MOST && traitPoints() > 0; }

    // ---- Saving ------------------------------------------------------------------------------------------------------

    CompoundTag write() {
        var tag = new CompoundTag();
        tag.putInt("level", level);
        tag.putFloat("level_part", progress);
        tag.putInt("cred", cred);
        tag.putFloat("cred_part", credProgress);
        tag.putInt("shards", shards);
        tag.putBoolean("traits_reset", traitsReset);
        for (Trait trait : Trait.values()) tag.putInt("trait_" + trait.id(), trait(trait));
        for (Skill skill : Skill.values()) {
            tag.putInt(skill.id(), rank(skill));
            tag.putFloat(skill.id() + "_part", practice[skill.ordinal()]);
        }
        perks.forEach((perk, much) -> tag.putInt("perk_" + perk.id(), much));
        return tag;
    }

    void read(CompoundTag tag) {
        cred = Math.clamp(tag.getIntOr("cred", 0), 0, MOST_CRED);
        credProgress = tag.getFloatOr("cred_part", 0);
        perks.clear();
        if (!tag.contains("level")) { // from 0.18.0, where Street Cred gave the points and there were 20 levels to each skill
            level = 1 + cred;
            String[] before = {"cool", "intelligence", "reflexes", "body", "tech"};
            for (int i = 0; i < ranks.length; i++) ranks[i] = Math.clamp(tag.getIntOr(before[i], 0) * 3L, 0, Skill.MOST);
            return;
        }
        level = Math.clamp(tag.getIntOr("level", 1), 1, MOST_LEVEL);
        progress = tag.getFloatOr("level_part", 0);
        shards = tag.getIntOr("shards", 0);
        traitsReset = tag.getBooleanOr("traits_reset", false);
        for (Trait trait : Trait.values()) traits[trait.ordinal()] = Math.clamp(tag.getIntOr("trait_" + trait.id(), Trait.LEAST), Trait.LEAST, Trait.MOST);
        for (Skill skill : Skill.values()) {
            ranks[skill.ordinal()] = Math.clamp(tag.getIntOr(skill.id(), 0), 0, Skill.MOST);
            practice[skill.ordinal()] = tag.getFloatOr(skill.id() + "_part", 0);
        }
        for (Perk perk : Perk.values()) {
            int much = Math.clamp(tag.getIntOr("perk_" + perk.id(), 0), 0, perk.levels);
            if (much > 0) perks.put(perk, much);
        }
    }

    // ---- Learning ----------------------------------------------------------------------------------------------------

    private static boolean learns(ServerPlayer player) { return !paused && !player.isCreative() && !player.isSpectator(); }

    /** Experience towards the next level. */
    public void gain(ServerPlayer player, float amount) {
        if (!learns(player) || amount <= 0 || level >= MOST_LEVEL) return;
        progress += amount;
        news = true;
        int before = level;
        while (level < MOST_LEVEL && progress >= levelPrice(level)) progress -= levelPrice(level++);
        if (level == before) return;
        if (level >= MOST_LEVEL) {
            progress = 0;
            Cyberware.giveGoal(player, "legend", "earned");
        }
        tell(player, Component.translatable("hud.chromeneon.level", level, Component.keybind("key.chromeneon.skills")), 0xFCE83A, ModSounds.CRED_UP.get());
        com.chromeneon.network.Network.rose(player, level);
    }

    /** Practice with a skill. */
    public void learn(ServerPlayer player, Skill skill, float amount) {
        int i = skill.ordinal();
        if (!learns(player) || amount <= 0 || ranks[i] >= Skill.MOST) return;
        practice[i] += amount;
        news = true;
        int before = ranks[i];
        while (ranks[i] < Skill.MOST && practice[i] >= Skill.price(ranks[i])) practice[i] -= Skill.price(ranks[i]++);
        if (ranks[i] == before) return;
        if (ranks[i] >= Skill.MOST) {
            practice[i] = 0;
            Cyberware.giveGoal(player, "mastered", "learned");
        }
        int gift = ranks[i] / Skill.STEP * Skill.STEP;
        if (gift <= before) { // nothing new, so only a quiet note
            Cyberware.of(player).changed = true;
            return;
        }
        changed(player);
        tell(player, Component.translatable("hud.chromeneon.skill", skill.title(), gift, skill.gift(gift)), skill.trait.colour, ModSounds.SKILL_UP.get());
    }

    /** People talk about what you did. */
    public void earn(ServerPlayer player, float amount) {
        if (!learns(player) || amount <= 0 || cred >= MOST_CRED) return;
        credProgress += amount;
        news = true;
        int before = cred;
        while (cred < MOST_CRED && credProgress >= credPrice(cred)) credProgress -= credPrice(cred++);
        if (cred == before) return;
        if (cred >= 5) Cyberware.giveGoal(player, "cred", "earned");
        if (cred >= MOST_CRED) credProgress = 0;
        tell(player, Component.translatable("hud.chromeneon.cred", cred), 0x7FD8FF, ModSounds.SKILL_UP.get());
    }

    /** A Perk Shard. */
    public void shard(ServerPlayer player) {
        shards++;
        changed(player);
        Cyberware.play(player, ModSounds.PERK.get(), 0.8F);
    }

    private void tell(ServerPlayer player, Component text, int colour, SoundEvent sound) {
        player.sendOverlayMessage(text.copy().withColor(colour));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 0.7F, 1);
        Cyberware.of(player).changed = true;
    }

    // ---- Spending ----------------------------------------------------------------------------------------------------

    /** Spends a point on a level of a perk. */
    public boolean take(ServerPlayer player, Perk perk) {
        if (!can(perk)) return false;
        perks.merge(perk, 1, Integer::sum);
        changed(player);
        Cyberware.play(player, ModSounds.PERK.get(), 0.8F);
        Cyberware.giveGoal(player, "perk", "learned");
        if (perk.row == 3) Cyberware.giveGoal(player, "last_row", "learned");
        return true;
    }

    /** Gives a level of a perk back for its point. Free, and at any time. */
    public boolean giveBack(ServerPlayer player, Perk perk) {
        if (!canReturn(perk)) return false;
        if (level(perk) > 1) perks.put(perk, level(perk) - 1);
        else perks.remove(perk);
        changed(player);
        Cyberware.play(player, ModSounds.HACK_OUT.get(), 0.7F);
        return true;
    }

    /** Gives back everything in one tree. */
    public boolean clear(ServerPlayer player, Trait trait) {
        if (spent(trait) == 0) return false;
        perks.keySet().removeIf(perk -> perk.trait == trait);
        changed(player);
        Cyberware.play(player, ModSounds.HACK_OUT.get(), 0.8F);
        return true;
    }

    public boolean raise(ServerPlayer player, Trait trait) {
        if (!canRaise(trait)) return false;
        traits[trait.ordinal()]++;
        changed(player);
        Cyberware.play(player, ModSounds.FIT_PART.get(), 0.7F);
        return true;
    }

    /** All attributes back to the start, and with them the perks. Only once. */
    public boolean reset(ServerPlayer player) {
        if (!canReset()) return false;
        java.util.Arrays.fill(traits, Trait.LEAST);
        perks.clear();
        traitsReset = true;
        changed(player);
        Cyberware.play(player, ModSounds.HACK_OUT.get(), 1);
        return true;
    }

    /** For the test command: this level, all skills at this rank, and everything to spend again. */
    void set(ServerPlayer player, int level, int rank) {
        this.level = Math.clamp(level, 1, MOST_LEVEL);
        progress = 0;
        shards = 0;
        traitsReset = false;
        perks.clear();
        java.util.Arrays.fill(traits, Trait.LEAST);
        java.util.Arrays.fill(ranks, Math.clamp(rank, 0, Skill.MOST));
        java.util.Arrays.fill(practice, 0);
        changed(player);
    }

    private void changed(ServerPlayer player) {
        Cyberware body = Cyberware.of(player);
        body.settle(player);
        perk.shape(player);
        body.humanity = Math.min(body.humanity, body.limit());
        body.changed = true;
    }

    void tick(ServerPlayer player, int age) {
        perk.tick(player);
        if (news && age % 20 == 0) {
            news = false;
            Cyberware.of(player).changed = true;
        }
    }

    // ---- What things are worth ---------------------------------------------------------------------------------------

    void beat(ServerPlayer player, LivingEntity victim) {
        float worth = worth(victim);
        earn(player, worth);
        if (victim instanceof Enemy) gain(player, victim.getMaxHealth() * 0.5F + worth * 3);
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

    /** Making something teaches you more the longer it takes. */
    public static void made(ServerPlayer player, int ticks) {
        Skills skills = Cyberware.of(player).skills;
        skills.learn(player, Skill.ENGINEER, 6 + ticks / 4F);
        skills.gain(player, 4 + ticks / 12F);
    }
}
