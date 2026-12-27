package com.chromeneon.cyberware;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** What you can spend perk points on: six for each skill, and each one needs its skill to be at a certain level. What they do is in Skills. */
public enum Perk {
    THICK_SKIN(Skill.BODY, 2), SECOND_WIND(Skill.BODY, 5), HARD_KNUCKLES(Skill.BODY, 8), BUCKSHOT(Skill.BODY, 12), STUBBORN(Skill.BODY, 16), HEAVYWEIGHT(Skill.BODY, 20),
    LIGHT_FEET(Skill.REFLEXES, 2), CAT_LANDING(Skill.REFLEXES, 5), MOMENTUM(Skill.REFLEXES, 8), RHYTHM(Skill.REFLEXES, 12), SIDESTEP(Skill.REFLEXES, 16), QUICK_RECOVERY(Skill.REFLEXES, 20),
    FAST_HANDS(Skill.TECH, 2), SCAVENGER(Skill.TECH, 5), SPARE_ROUNDS(Skill.TECH, 8), STEADY_SURGEON(Skill.TECH, 12), LUCKY_SALVAGE(Skill.TECH, 16), BUILT_FOR_CHROME(Skill.TECH, 20),
    SPARE_MEMORY(Skill.INTELLIGENCE, 2), FAST_BUS(Skill.INTELLIGENCE, 5), SALVAGED_CODE(Skill.INTELLIGENCE, 8), LONG_LOOK(Skill.INTELLIGENCE, 12), DEEP_ROOTS(Skill.INTELLIGENCE, 16), ROOT_ACCESS(Skill.INTELLIGENCE, 20),
    SOFT_STEPS(Skill.COOL, 2), STEADY_BREATH(Skill.COOL, 5), HEADHUNTER(Skill.COOL, 8), COLD_BLOOD(Skill.COOL, 12), FINISHER(Skill.COOL, 16), FIRST_STRIKE(Skill.COOL, 20);

    public final Skill skill;
    /** The level of its skill it needs. */
    public final int from;

    Perk(Skill skill, int from) {
        this.skill = skill;
        this.from = from;
    }

    /** The last one of each skill costs two points. */
    public int price() { return from == Skill.MOST ? 2 : 1; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component title() { return Component.translatable("perk.chromeneon." + id()); }
    public Component about() { return Component.translatable("perk.chromeneon." + id() + ".about"); }
    public static List<Perk> of(Skill skill) { return Arrays.stream(values()).filter(perk -> perk.skill == skill).toList(); }
}
