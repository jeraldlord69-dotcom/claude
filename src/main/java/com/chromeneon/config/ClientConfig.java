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
            .comment("Colour, blur and glitch effects over the whole screen, and the scanner readout. When off, scans show a short text message instead.")
            .define("screenEffects", true);

    public static final ForgeConfigSpec.BooleanValue DAMAGE_COUNTER = B
            .comment("Shows next to an enemy how much damage you did to it.")
            .define("damageCounter", true);

    public static final ForgeConfigSpec SPEC = B.build();

    /** True when flashing should be kept away: set here, or with the game's own "Hide Lightning Flashes" option. */
    public static boolean calm() {
        return REDUCE_FLASHING.get() || net.minecraft.client.Minecraft.getInstance().options.hideLightningFlash().get();
    }

    private ClientConfig() {}
}
