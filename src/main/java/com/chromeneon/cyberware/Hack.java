package com.chromeneon.cyberware;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** What a Cyberdeck can do to someone you look at. The first two come with every deck, the others with better ones. */
public enum Hack {
    OVERHEAT(1, 3), SHORT_CIRCUIT(1, 4), REBOOT_OPTICS(2, 3), CONTAGION(3, 5), CYBERPSYCHOSIS(5, 8);

    /** The tier of the deck it needs, and how much RAM it costs. */
    public final int from, ram;

    Hack(int from, int ram) {
        this.from = from;
        this.ram = ram;
    }

    public Component title() { return Component.translatable("hack.chromeneon." + name().toLowerCase(Locale.ROOT)); }
    public static Hack of(int number, Tier deck) { return deck == null || number < 0 || number >= values().length || values()[number].from > deck.number() ? OVERHEAT : values()[number]; }

    /** The next one this deck can do. */
    public static int next(int number, Tier deck) {
        for (int i = 1; i <= values().length; i++) {
            int other = (number + i) % values().length;
            if (values()[other].from <= deck.number()) return other;
        }
        return 0;
    }
}
