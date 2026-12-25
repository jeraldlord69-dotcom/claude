package com.chromeneon.cyberware;

/**
 * How strong every implant is. Each row lists tiers 1 to 5 from left to right, so this is the file to edit for balance.
 * Times are in seconds, distances in blocks.
 */
public final class Stats {
    // Humanity each implant takes away for as long as it is fitted. Better work strains you less.
    private static final int[] KIROSHI_STRAIN =     {12, 11, 10, 9, 8};
    private static final int[] SANDEVISTAN_STRAIN = {40, 37, 34, 31, 28};

    // Kiroshi Optics
    private static final int[] SCAN_RANGE =       {12, 16, 20, 26, 32};       // also how far enemies are outlined
    private static final float[] SCAN_COOLDOWN =  {6, 5, 4, 3.5F, 3};
    private static final float[] SCAN_TIME =      {3.2F, 4.5F, 6, 8, 10};
    private static final float[] NIGHT_VISION =   {20, 45, 90, 240, Float.POSITIVE_INFINITY};
    public static final int HEALTH_TIER = 3; // from this tier, scans also show how much health a mob has left

    // Sandevistan
    private static final float[] WORLD_SPEED =     {0.6F, 0.5F, 0.4F, 0.3F, 0.2F}; // 1 is normal speed
    private static final float[] SLOW_TIME =       {3, 4, 5, 6.5F, 8};        // a full charge
    private static final float[] SLOW_COOLDOWN =   {60, 55, 50, 45, 40};      // to recharge from empty to full
    private static final int[] SLOW_REACH =        {10, 12, 14, 17, 20};
    private static final int[] SLOW_COST =         {10, 9, 8, 7, 6}; // Humanity a full charge costs, paid bit by bit while it runs
    private static final float[] RUN_BONUS =       {0.10F, 0.15F, 0.20F, 0.25F, 0.30F};
    public static final int SLOW_START = 20; // ticks of charge you need before it switches on
    public static final float BOSS_SPEED = 0.7F; // bosses are never slowed further than this

    // Humanity and medicine
    public static final int FULL_HUMANITY = 100, LOWEST_LIMIT = 10; // you can't fit an implant that would push your limit below this
    public static final float REST_PER_SECOND = 0.05F; // comes back slowly by itself
    public static final int SLEEP = 30, MEDICINE = 40, CURED_AT = 20;
    public static final float SURGERY_DAMAGE = 4;
    public static final int GLITCH_LIGHT = 40, GLITCH_HEAVY = 20;

    public static int strain(ImplantType type, Tier t) {
        return switch (type) {
            case KIROSHI -> KIROSHI_STRAIN[t.ordinal()];
            case SANDEVISTAN -> SANDEVISTAN_STRAIN[t.ordinal()];
        };
    }

    public static int scanRange(Tier t) { return SCAN_RANGE[t.ordinal()]; }
    public static int scanCooldown(Tier t) { return ticks(SCAN_COOLDOWN[t.ordinal()]); }
    public static int scanTime(Tier t) { return ticks(SCAN_TIME[t.ordinal()]); }
    /** Seconds of night vision in a full charge. Infinite at tier 5. */
    public static float nightVision(Tier t) { return NIGHT_VISION[t.ordinal()]; }

    public static float worldSpeed(Tier t) { return WORLD_SPEED[t.ordinal()]; }
    public static int slowTime(Tier t) { return ticks(SLOW_TIME[t.ordinal()]); }
    public static int slowCooldown(Tier t) { return ticks(SLOW_COOLDOWN[t.ordinal()]); }
    /** Ticks of charge it gains every tick while it is off. */
    public static float slowRecharge(Tier t) { return slowTime(t) / (float) slowCooldown(t); }
    public static int slowReach(Tier t) { return SLOW_REACH[t.ordinal()]; }
    public static int slowCost(Tier t) { return SLOW_COST[t.ordinal()]; }
    public static float runBonus(Tier t) { return RUN_BONUS[t.ordinal()]; }

    private static int ticks(float seconds) { return Math.round(seconds * 20); }

    private Stats() {}
}
