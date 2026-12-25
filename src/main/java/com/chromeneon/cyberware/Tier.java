package com.chromeneon.cyberware;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The five quality levels of an implant, each named after the main material it is made with. */
public enum Tier {
    COPPER("I", 0xF0905C), IRON("II", 0xDCE6F2), GOLD("III", 0xFFD04A), DIAMOND("IV", 0x4AEDD9), NETHERITE("V", 0xD070FF);

    public final String numeral;
    public final int colour;

    Tier(String numeral, int colour) {
        this.numeral = numeral;
        this.colour = colour;
    }

    /** 1 to 5. */
    public int number() { return ordinal() + 1; }
    public Component title() { return Component.translatable("tier.chromeneon." + name().toLowerCase(Locale.ROOT)); }
}
