package com.chromeneon.cyberware;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The five things you get better at by doing them. Which weapon belongs to which is in Perks.Way. What a rank brings is in Skills and Perks. */
public enum Skill {
    HEADHUNTER(Trait.COOL), NETRUNNER(Trait.INTELLIGENCE), SHINOBI(Trait.REFLEXES), SOLO(Trait.BODY), ENGINEER(Trait.TECH);

    /** The highest rank. There is something new every five ranks, and at these two it is a perk point. */
    public static final int MOST = 60, STEP = 5, POINT = 15, SECOND_POINT = 35;
    public final Trait trait;

    Skill(Trait trait) { this.trait = trait; }

    /** What it takes to get from this rank to the next one. About as much as the damage you would do with it. */
    public static int price(int rank) { return 15 + 3 * rank; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component title() { return Component.translatable("skill.chromeneon." + id()); }
    public Component about() { return Component.translatable("skill.chromeneon." + id() + ".about"); }
    /** What this rank brings. */
    public Component gift(int rank) { return Component.translatable(rank == POINT || rank == SECOND_POINT ? "skill.chromeneon.point" : "skill.chromeneon." + id() + "." + rank); }
}
