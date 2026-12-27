package com.chromeneon.cyberware;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Your five attributes. Each goes from 3 to 20, opens the four rows of its own tree on the way, and does a little by itself. */
public enum Trait {
    BODY(0xFF5A66), REFLEXES(0xFCE83A), TECH(0xFF9A3D), INTELLIGENCE(0x2EE6DA), COOL(0xB98BFF);

    /** Where everyone starts, how far it goes, and the points to place at the start. */
    public static final int LEAST = 3, MOST = 20, START_POINTS = 7;
    /** What an attribute has to be for each row of its tree. */
    public static final int[] ROWS = {4, 9, 15, 20};
    /** For every point above the first three: health, chance of a critical hit, armour, RAM and damage of a critical hit. */
    public static final float HEALTH = 0.4F, CHANCE = 0.005F, ARMOR = 0.2F, RAM = 0.25F, CRITICAL = 0.0125F;
    public final int colour;

    Trait(int colour) { this.colour = colour; }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    public Component title() { return Component.translatable("trait.chromeneon." + id()); }
    public Component about() { return Component.translatable("trait.chromeneon." + id() + ".about"); }
}
