package com.chromeneon.cyberware;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The five things you get better at by doing them. Which weapon belongs to which is in Skills.of. */
public enum Skill {
    BODY(0xFF5A66), REFLEXES(0xFCE83A), TECH(0xFF9A3D), INTELLIGENCE(0x2EE6DA), COOL(0xB98BFF);

    /** The highest level, and how much stronger each level makes what belongs to a skill. */
    public static final int MOST = 20;
    public static final float EACH = 0.01F;
    public final int colour;

    Skill(int colour) { this.colour = colour; }

    /** What it takes to get from this level to the next one. About as much as the damage you would do with it. */
    public static int price(int level) { return 40 + 16 * level; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component title() { return Component.translatable("skill.chromeneon." + id()); }
    public Component about() { return Component.translatable("skill.chromeneon." + id() + ".about"); }
}
