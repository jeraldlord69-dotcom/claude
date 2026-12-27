package com.chromeneon.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Settings each player can change for themselves, in config/chromeneon-client.toml. */
public final class ClientConfig {
    public enum Effects { FULL, REDUCED, MINIMAL }
    /** Where the implant display sits. */
    public enum Corner { BOTTOM_LEFT, TOP_LEFT, TOP_RIGHT, BOTTOM_RIGHT;
        public boolean right() { return this == TOP_RIGHT || this == BOTTOM_RIGHT; }
        public boolean top() { return this == TOP_LEFT || this == TOP_RIGHT; }
    }

    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.EnumValue<Effects> EFFECTS = B
            .comment("How much detail effects have. Use REDUCED or MINIMAL if the game feels slow.")
            .defineEnum("effects", Effects.FULL);
    public static final ForgeConfigSpec.BooleanValue REDUCE_FLASHING = B
            .comment("Removes flicker, glitch bars and zoom kicks. Turn on if flashing bothers you.")
            .define("reduceFlashing", false);
    public static final ForgeConfigSpec.BooleanValue SCREEN_EFFECTS = B
            .comment("Colour, blur and glitch effects over the whole screen, and the scanner readout. When off, scans show a short text message instead.")
            .define("screenEffects", true);

    public static final ForgeConfigSpec.BooleanValue DAMAGE_COUNTER = B
            .comment("Shows next to an enemy how much damage you did to it.")
            .define("damageCounter", true);

    public static final ForgeConfigSpec.BooleanValue HUD = B
            .comment("Shows your implants and Humanity in a corner of the screen.")
            .define("implantDisplay", true);
    public static final ForgeConfigSpec.EnumValue<Corner> HUD_CORNER = B
            .comment("Which corner the implant display is in.")
            .defineEnum("implantDisplayCorner", Corner.BOTTOM_LEFT);
    public static final ForgeConfigSpec.IntValue HUD_SIZE = B
            .comment("How big the implant display is, in percent.")
            .defineInRange("implantDisplaySize", 100, 60, 160);
    public static final ForgeConfigSpec.BooleanValue HUD_KEYS = B
            .comment("Shows the key of each implant in its box.")
            .define("implantDisplayKeys", true);

    public static final ForgeConfigSpec SPEC = B.build();

    /** True when flashing should be kept away: set here, or with the game's own "Hide Lightning Flashes" option. */
    public static boolean calm() {
        return REDUCE_FLASHING.get() || net.minecraft.client.Minecraft.getInstance().options.hideLightningFlash().get();
    }

    private ClientConfig() {}
}
