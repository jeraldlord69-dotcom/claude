package com.chromeneon.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Settings each player can change for themselves, in config/chromeneon-client.toml. */
public final class ClientConfig {
    public enum Effects { FULL, REDUCED, MINIMAL }

    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.EnumValue<Effects> EFFECTS = B
            .comment("How much detail effects have. Use REDUCED or MINIMAL if the game feels slow.")
            .defineEnum("effects", Effects.FULL);
    public static final ForgeConfigSpec.BooleanValue REDUCE_FLASHING = B
            .comment("Removes flicker, glitch bars and zoom kicks. Turn on if flashing bothers you.")
            .define("reduceFlashing", false);
    public static final ForgeConfigSpec.BooleanValue SCREEN_EFFECTS = B
            .comment("Shows the scanner readout on screen. When off, you get a short text message instead.")
            .define("screenEffects", true);

    public static final ForgeConfigSpec SPEC = B.build();

    private ClientConfig() {}
}
