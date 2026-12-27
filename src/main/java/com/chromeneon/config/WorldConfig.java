package com.chromeneon.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Settings that belong to a world and count for everyone in it, in its serverconfig/chromeneon-server.toml. */
public final class WorldConfig {
    /** How strong the enemies of this mod are. */
    public enum Enemies {
        EASY(1.4F, 0.7F), NORMAL(1, 1), HARD(0.75F, 1.3F);

        /** What damage to them, and by them, is multiplied by. */
        public final float taken, dealt;

        Enemies(float taken, float dealt) {
            this.taken = taken;
            this.dealt = dealt;
        }
    }

    /** How many gangers and drones the night brings. Those in buildings are always there. */
    public enum Nights {
        OFF(0), FEW(0.4F), NORMAL(1);

        public final float chance;

        Nights(float chance) { this.chance = chance; }
    }

    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.EnumValue<Enemies> ENEMIES = B
            .comment("How strong gangers, drones, cyberpsychos and the bosses are.")
            .defineEnum("enemies", Enemies.NORMAL);
    private static final ForgeConfigSpec.EnumValue<Nights> NIGHTS = B
            .comment("How many gangers and drones appear outside at night.")
            .defineEnum("nights", Nights.NORMAL);
    private static final ForgeConfigSpec.BooleanValue PSYCHOSIS_HURTS = B
            .comment("Cyberpsychosis costs health. When off, it only shows on the screen and blocks your Sandevistan.")
            .define("psychosisHurts", true);

    public static final ForgeConfigSpec SPEC = B.build();

    private WorldConfig() {}

    /** The settings only exist while a world is open. */
    public static boolean ready() { return SPEC.isLoaded(); }
    public static Enemies enemies() { return ready() ? ENEMIES.get() : Enemies.NORMAL; }
    public static Nights nights() { return ready() ? NIGHTS.get() : Nights.NORMAL; }
    public static boolean psychosisHurts() { return !ready() || PSYCHOSIS_HURTS.get(); }

    public static void set(Enemies enemies) { save(() -> ENEMIES.set(enemies)); }
    public static void set(Nights nights) { save(() -> NIGHTS.set(nights)); }
    public static void setPsychosisHurts(boolean hurts) { save(() -> PSYCHOSIS_HURTS.set(hurts)); }

    private static void save(Runnable change) {
        if (!ready()) return;
        change.run();
        SPEC.save();
    }
}
