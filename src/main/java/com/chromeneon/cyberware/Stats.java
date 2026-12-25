package com.chromeneon.cyberware;

/**
 * How strong every implant is. Each row lists tiers 1 to 5 from left to right, so this is the file to edit for balance.
 * Times are in seconds, distances in blocks.
 */
public final class Stats {
    // Humanity each implant takes away for as long as it is fitted. Better work strains you less.
    private static final int[] KIROSHI_STRAIN =     {12, 11, 10, 9, 8};
    private static final int[] SANDEVISTAN_STRAIN = {40, 37, 34, 31, 28};

    private static final int[] TENDONS_STRAIN =     {10, 9, 8, 7, 6};
    private static final int[] GORILLA_STRAIN =     {26, 24, 22, 20, 18};
    private static final int[] MANTIS_STRAIN =      {26, 24, 22, 20, 18};

    // Kiroshi Optics
    private static final int[] SCAN_RANGE =       {12, 16, 20, 26, 32};       // also how far enemies are outlined
    private static final float[] SCAN_COOLDOWN =  {6, 5, 4, 3.5F, 3};
    private static final float[] SCAN_TIME =      {3.2F, 4.5F, 6, 8, 10};
    private static final float[] NIGHT_VISION =   {20, 45, 90, 240, Float.POSITIVE_INFINITY};
    public static final int HEALTH_TIER = 3; // from this tier, scans also show how much health a mob has left

    // Sandevistan
    private static final float[] WORLD_SPEED =     {0.6F, 0.5F, 0.4F, 0.3F, 0.2F}; // 1 is normal speed
    private static final float[] SLOW_TIME =       {3, 4, 5, 6.5F, 8};        // stops by itself after this
    private static final float[] SLOW_COOLDOWN =   {60, 55, 50, 45, 40};      // the wait after a full use
    private static final int[] SLOW_REACH =        {10, 12, 14, 17, 20};
    private static final int[] SLOW_COST =         {10, 9, 8, 7, 6}; // Humanity for a full use, paid bit by bit while it runs
    private static final float[] RUN_BONUS =       {0.10F, 0.15F, 0.20F, 0.25F, 0.30F};
    public static final float SLOW_LEAST_WAIT = 0.4F; // switching it off early shortens the wait, but never below this part of it
    public static final float BOSS_SPEED = 0.7F; // bosses are never slowed further than this

    // Reinforced Tendons
    private static final float[] JUMP_POWER =      {0.42F, 0.46F, 0.50F, 0.55F, 0.60F}; // speed of the jump in mid-air; a normal jump is 0.42
    private static final int[] AIR_JUMPS =         {1, 1, 1, 1, 2};
    private static final int[] SOFT_LANDING =      {1, 2, 3, 4, 6};           // extra blocks you can fall without getting hurt
    private static final int[] FALL_LIMIT =        {4, 5, 6, 8, 10};          // after falling further than this you can't jump any more
    private static final float[] JUMP_HUNGER =     {0.40F, 0.35F, 0.30F, 0.25F, 0.20F}; // a sprinting jump costs 0.2

    // Gorilla Arms, with an empty hand. For comparison: a netherite axe does 10 damage, once a second
    private static final float[] PUNCH_DAMAGE =    {6, 7.5F, 9, 10.5F, 12};
    private static final float[] PUNCH_SPEED =     {1, 1.05F, 1.1F, 1.15F, 1.2F};       // punches a second
    private static final float[] PUNCH_KNOCKBACK = {1, 1.5F, 2, 2.5F, 3};
    private static final float[] WAVE_REACH =      {1.5F, 1.8F, 2.2F, 2.6F, 3}; // a full punch also hits what stands this close to the target
    public static final float WAVE_SHARE = 0.35F;  // and does this part of the damage to it

    // Mantis Blades, with an empty hand. For comparison: a netherite sword does 8 damage, 1.6 times a second
    private static final float[] BLADE_DAMAGE =    {4.5F, 5.5F, 6.5F, 7.5F, 8.5F};
    private static final float[] BLADE_SPEED =     {1.6F, 1.7F, 1.8F, 1.9F, 2};
    private static final int[] BLEED_TIME =        {2, 3, 4, 5, 6};           // half a heart every second
    private static final float[] LEAP_RANGE =      {5, 6, 7, 8.5F, 10};
    private static final float[] LEAP_COOLDOWN =   {10, 9, 8, 7, 6};
    public static final float LEAP_BONUS = 1.3F, BLADE_REACH = 0.5F;

    // Humanity and medicine
    public static final int FULL_HUMANITY = 100, LOWEST_LIMIT = 10; // you can't fit an implant that would push your limit below this
    public static final float REST_PER_SECOND = 0.05F; // comes back slowly by itself
    public static final int SLEEP = 30, MEDICINE = 40, CURED_AT = 20;
    public static final float SURGERY_DAMAGE = 4;
    public static final int GLITCH_LIGHT = 30, GLITCH_HEAVY = 15;

    public static int strain(ImplantType type, Tier t) {
        return switch (type) {
            case KIROSHI -> KIROSHI_STRAIN[t.ordinal()];
            case SANDEVISTAN -> SANDEVISTAN_STRAIN[t.ordinal()];
            case REINFORCED_TENDONS -> TENDONS_STRAIN[t.ordinal()];
            case GORILLA_ARMS -> GORILLA_STRAIN[t.ordinal()];
            case MANTIS_BLADES -> MANTIS_STRAIN[t.ordinal()];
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
    public static int slowReach(Tier t) { return SLOW_REACH[t.ordinal()]; }
    public static int slowCost(Tier t) { return SLOW_COST[t.ordinal()]; }
    public static float runBonus(Tier t) { return RUN_BONUS[t.ordinal()]; }

    public static float jumpPower(Tier t) { return JUMP_POWER[t.ordinal()]; }
    public static int airJumps(Tier t) { return AIR_JUMPS[t.ordinal()]; }
    public static int softLanding(Tier t) { return SOFT_LANDING[t.ordinal()]; }
    public static int fallLimit(Tier t) { return FALL_LIMIT[t.ordinal()]; }
    public static float jumpHunger(Tier t) { return JUMP_HUNGER[t.ordinal()]; }
    /** How many blocks higher the jump in mid-air takes you. Follows the game's own gravity. */
    public static float jumpHeight(Tier t) {
        float height = 0;
        for (float speed = jumpPower(t); speed > 0; speed = (speed - 0.08F) * 0.98F) height += speed;
        return Math.round(height * 10) / 10F;
    }

    public static float punchDamage(Tier t) { return PUNCH_DAMAGE[t.ordinal()]; }
    public static float punchSpeed(Tier t) { return PUNCH_SPEED[t.ordinal()]; }
    public static float punchKnockback(Tier t) { return PUNCH_KNOCKBACK[t.ordinal()]; }
    public static float waveReach(Tier t) { return WAVE_REACH[t.ordinal()]; }

    public static float bladeDamage(Tier t) { return BLADE_DAMAGE[t.ordinal()]; }
    public static float bladeSpeed(Tier t) { return BLADE_SPEED[t.ordinal()]; }
    public static int bleedTime(Tier t) { return ticks(BLEED_TIME[t.ordinal()]); }
    public static float leapRange(Tier t) { return LEAP_RANGE[t.ordinal()]; }
    public static int leapCooldown(Tier t) { return ticks(LEAP_COOLDOWN[t.ordinal()]); }

    private static int ticks(float seconds) { return Math.round(seconds * 20); }

    private Stats() {}
}
