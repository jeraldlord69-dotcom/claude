package com.chromeneon.cyberware;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The parts of the body that can take implants, and how many slots each one has. */
public enum BodySystem {
    CORTEX(3), EYES(1), HEART(3), IMMUNE(2), NERVES(2), SKIN(3),
    OPERATING_SYSTEM(1), SKELETON(2), HANDS(1), ARMS(1), LEGS(1);

    public final int slots;

    BodySystem(int slots) {
        this.slots = slots;
    }

    private String key() { return "cyberware.chromeneon." + name().toLowerCase(Locale.ROOT); }
    public Component title() { return Component.translatable(key()); }
    public Component about() { return Component.translatable(key() + ".about"); }
}
