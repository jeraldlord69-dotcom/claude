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
    private static final float[] SLOW_TIME =       {5, 6.5F, 8, 10.5F, 13};        // stops by itself after this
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

    // Berserk. Uses the same key and rest as a Sandevistan, because you can only have one of the two
    private static final int[] BERSERK_STRAIN =    {36, 33, 30, 27, 24};
    private static final float[] RAGE_TIME =       {5, 6, 7, 8.5F, 10};
    private static final float[] RAGE_COOLDOWN =   {60, 55, 50, 45, 40};
    private static final float[] RAGE_GUARD =      {0.20F, 0.25F, 0.30F, 0.35F, 0.40F}; // part of all damage it stops
    private static final float[] RAGE_POWER =      {0.15F, 0.20F, 0.25F, 0.30F, 0.40F}; // extra damage up close
    private static final float[] RAGE_HEAL =       {2, 3, 4, 5, 6};           // health back for every kill
    private static final int[] RAGE_COST =         {8, 7, 6, 5, 4};           // Humanity for a full use

    // Frontal cortex: Newton Module
    private static final int[] NEWTON_STRAIN =     {10, 9, 8, 7, 6};
    private static final float[] NEWTON_SAVES =    {2, 3, 4, 5, 7};           // seconds every kill takes off all waiting times

    // Heart
    private static final int[] SECOND_HEART_STRAIN = {22, 20, 18, 16, 14};
    private static final float[] REVIVE_HEALTH =   {0.30F, 0.40F, 0.50F, 0.60F, 0.75F}; // part of your full health
    private static final float[] REVIVE_COOLDOWN = {600, 480, 360, 300, 240};
    private static final int[] BLOOD_PUMP_STRAIN = {10, 9, 8, 7, 6};
    private static final float[] PUMP_HEAL =       {6, 8, 10, 13, 16};
    private static final float[] PUMP_COOLDOWN =   {60, 54, 48, 42, 36};
    public static final int PUMP_TIME = 60; // ticks it takes to heal all of that
    private static final int[] HEAL_ON_KILL_STRAIN = {8, 7, 6, 5, 4};
    private static final float[] KILL_HEAL =       {1, 1.5F, 2, 3, 4};

    // Immune system: Detoxifier
    private static final int[] DETOXIFIER_STRAIN = {7, 6, 5, 4, 3};
    private static final float[] DETOX_LEFT =      {0.75F, 0.60F, 0.45F, 0.30F, 0.15F}; // part of a bad effect's time that is left
    public static final int NO_POISON_TIER = 3, NO_WITHER_TIER = 5;

    // Nerves
    private static final int[] KERENZIKOV_STRAIN = {16, 15, 14, 13, 12};
    private static final float[] DODGE_TIME =      {0.6F, 0.75F, 0.9F, 1.1F, 1.4F};
    private static final float[] DODGE_SPEED =     {0.6F, 0.5F, 0.45F, 0.35F, 0.25F}; // how fast the world runs meanwhile
    private static final float[] DODGE_COOLDOWN =  {8, 7, 6, 5, 4};
    public static final int DODGE_REACH = 9;
    public static final float DODGE_PUSH = 0.95F;
    private static final int[] ADRENO_STRAIN =     {8, 7, 6, 5, 4};
    private static final float[] ADRENO_SPEED =    {0.10F, 0.15F, 0.20F, 0.25F, 0.30F};
    private static final float[] ADRENO_TIME =     {3, 4, 5, 6, 8};
    public static final int CALM_AFTER = 160; // ticks without fighting before a new fight counts

    // Skin
    private static final int[] SUBDERMAL_STRAIN =  {14, 13, 12, 11, 10};
    private static final int[] SKIN_ARMOR =        {2, 3, 4, 6, 8};           // a full set of iron has 15, diamond 20
    private static final int[] SKIN_TOUGHNESS =    {0, 1, 1, 2, 3};
    private static final int[] CAMO_STRAIN =       {18, 17, 16, 15, 14};
    private static final float[] CAMO_TIME =       {5, 7, 9, 12, 15};
    private static final float[] CAMO_COOLDOWN =   {60, 55, 50, 45, 40};
    private static final int[] SHOCK_STRAIN =      {10, 9, 8, 7, 6};
    private static final float[] SHOCK_CHANCE =    {0.15F, 0.20F, 0.25F, 0.30F, 0.40F};
    private static final float[] SHOCK_DAMAGE =    {2, 3, 4, 5, 6};
    private static final float[] SHOCK_REACH =     {2.5F, 3, 3.5F, 4, 5};
    public static final int SHOCK_REST = 40; // ticks between two shocks

    // Skeleton
    private static final int[] BONES_STRAIN =      {10, 9, 8, 7, 6};
    private static final int[] BONES_HEALTH =      {2, 4, 6, 8, 10};
    private static final int[] MARROW_STRAIN =     {10, 9, 8, 7, 6};
    private static final float[] MARROW_POWER =    {0.10F, 0.14F, 0.18F, 0.24F, 0.30F}; // extra damage up close
    public static final float MARROW_HUNGER = 0.15F; // for every hit; a normal one costs 0.1

    // Hands
    private static final int[] COPROCESSOR_STRAIN = {8, 7, 6, 5, 4};
    private static final int[] BOUNCES =           {1, 1, 2, 2, 3};
    private static final int[] BOUNCE_ANGLE =      {30, 38, 46, 58, 75};      // the steepest hit that still bounces, in degrees. Without it: 20
    private static final float[] BOUNCE_POWER =    {0.20F, 0.30F, 0.40F, 0.50F, 0.60F}; // extra damage after a bounce
    public static final int BOUNCE_SEEKS = 14;     // a bounced round turns to an enemy this close
    private static final int[] SMART_LINK_STRAIN = {8, 7, 6, 5, 4};
    private static final int[] LINK_CONE =         {2, 4, 6, 8, 10};
    private static final int[] LINK_RANGE =        {4, 8, 12, 16, 20};
    private static final float[] LINK_POWER =      {0.10F, 0.15F, 0.20F, 0.25F, 0.30F};

    // Monowire, with an empty hand. It hits everything in front of you, but softer than blades
    private static final int[] MONOWIRE_STRAIN =   {26, 24, 22, 20, 18};
    private static final float[] WIRE_DAMAGE =     {4, 5, 6, 7, 8};
    private static final float[] WIRE_SPEED =      {1.1F, 1.15F, 1.2F, 1.3F, 1.4F};
    private static final float[] WIRE_REACH =      {1.5F, 2, 2.5F, 3, 3.5F};  // on top of the usual 3 blocks
    public static final float WIRE_SHARE = 0.7F, WIRE_ARC = 60;               // damage to the others, and how far to each side it cuts, in degrees

    // Fortified Ankles
    private static final int[] ANKLES_STRAIN =     {10, 9, 8, 7, 6};
    private static final float[] LEAP_POWER =      {0.68F, 0.76F, 0.84F, 0.95F, 1.08F}; // a normal jump is 0.42
    private static final int[] LEAP_LANDING =      {3, 4, 5, 6, 9};
    private static final float[] LEAP_HUNGER =     {0.8F, 0.7F, 0.6F, 0.5F, 0.4F};

    // Cyberdeck: attacks from a distance that cost RAM. Which ones you have depends on the tier, see Hack
    private static final int[] DECK_STRAIN =       {34, 31, 28, 25, 22};
    private static final int[] DECK_RAM =          {6, 7, 8, 10, 12};
    private static final float[] DECK_REFILL =     {0.25F, 0.30F, 0.36F, 0.43F, 0.52F}; // RAM a second
    private static final int[] DECK_REACH =        {14, 17, 20, 24, 28};
    private static final float[] DECK_POWER =      {1, 1.25F, 1.5F, 1.8F, 2.2F};

    // Projectile Launcher, with an empty hand and the use key. It never breaks blocks
    private static final int[] LAUNCHER_STRAIN =   {26, 24, 22, 20, 18};
    private static final float[] ROCKET_DAMAGE =   {9, 11, 13, 16, 19};
    private static final float[] ROCKET_BLAST =    {2.5F, 2.8F, 3.1F, 3.5F, 4};
    private static final float[] ROCKET_REST =     {9, 8, 7, 6, 5};

    private static final int[] ICE_STRAIN =        {9, 8, 7, 6, 5};
    private static final float[] ICE_REST =        {60, 50, 40, 30, 20};
    private static final int[] DISK_STRAIN =       {8, 7, 6, 5, 4};
    private static final float[] DISK_XP =         {0.15F, 0.25F, 0.35F, 0.50F, 0.70F};
    private static final int[] DISK_RAM =          {1, 1, 2, 2, 3};
    private static final int[] MONITOR_STRAIN =    {10, 9, 8, 7, 6};
    private static final float[] MONITOR_HEAL =    {4, 5, 7, 9, 12};
    private static final float[] MONITOR_REST =    {75, 66, 57, 48, 40};
    public static final float MONITOR_BELOW = 0.35F; // part of your health at which it steps in
    private static final int[] ROTORS_STRAIN =     {10, 9, 8, 7, 6};
    private static final float[] ROTORS_SPEED =    {0.06F, 0.09F, 0.12F, 0.16F, 0.20F};
    private static final int[] EDITOR_STRAIN =     {14, 13, 12, 11, 10};
    private static final float[] EDITOR_GUARD =    {0.04F, 0.06F, 0.08F, 0.10F, 0.13F};
    private static final int[] REFLEX_STRAIN =     {14, 13, 12, 11, 10};
    private static final float[] REFLEX_TIME =     {1.5F, 1.9F, 2.3F, 2.8F, 3.5F};
    private static final float[] REFLEX_SPEED =    {0.55F, 0.48F, 0.42F, 0.35F, 0.25F};
    private static final float[] REFLEX_REST =     {60, 54, 48, 42, 35};
    public static final float REFLEX_BELOW = 0.35F;
    private static final int[] FIBER_STRAIN =      {12, 11, 10, 9, 8};
    private static final float[] FIBER_CHANCE =    {0.04F, 0.06F, 0.08F, 0.10F, 0.14F};
    private static final int[] NANO_STRAIN =       {12, 11, 10, 9, 8};
    private static final float[] NANO_REST =       {14, 12, 10, 7.5F, 5};
    private static final int[] SCAR_STRAIN =       {12, 11, 10, 9, 8};
    private static final float[] SCAR_GUARD =      {0.12F, 0.16F, 0.20F, 0.25F, 0.32F}; // with hardly any health left
    private static final int[] ABSORBER_STRAIN =   {7, 6, 5, 4, 3};
    private static final float[] ABSORBER_LEFT =   {0.75F, 0.62F, 0.50F, 0.36F, 0.20F}; // part of the recoil and the spread that is left
    private static final int[] LYNX_STRAIN =       {9, 8, 7, 6, 5};
    private static final float[] LYNX_SEEN =       {0.70F, 0.60F, 0.50F, 0.38F, 0.25F}; // part of the usual distance at which enemies notice you
    private static final float[] LYNX_SNEAK =      {0.15F, 0.22F, 0.30F, 0.38F, 0.50F};

    // Frontal cortex
    private static final int[] LIMBIC_STRAIN =     {12, 11, 10, 9, 8};
    private static final float[] LIMBIC_CHANCE =   {0.05F, 0.07F, 0.10F, 0.13F, 0.18F};
    private static final float[] LIMBIC_POWER =    {1.5F, 1.6F, 1.7F, 1.85F, 2};
    private static final int[] CORE_STRAIN =       {9, 8, 7, 6, 5};
    private static final float[] CORE_POWER =      {0.10F, 0.15F, 0.20F, 0.27F, 0.35F}; // against anyone with chrome, and golems
    private static final int[] LUNGS_STRAIN =      {8, 7, 6, 5, 4};
    private static final int[] LUNGS_AIR =         {1, 2, 3, 5, 9};           // your breath lasts this many times longer, like Respiration
    private static final float[] LUNGS_SPRINT =    {0.20F, 0.30F, 0.40F, 0.50F, 0.65F}; // part of the hunger of sprinting it saves
    private static final int[] CATA_STRAIN =       {10, 9, 8, 7, 6};
    private static final float[] CATA_GUARD =      {0.15F, 0.22F, 0.30F, 0.40F, 0.55F}; // against fire, magic, lightning, cold and explosions
    private static final int[] PAIN_STRAIN =       {12, 11, 10, 9, 8};
    private static final float[] PAIN_LATER =      {0.15F, 0.20F, 0.25F, 0.32F, 0.40F}; // part of a hit that comes later
    public static final int PAIN_TIME = 100;       // ticks it is spread over
    private static final int[] TYROSINE_STRAIN =   {8, 7, 6, 5, 4};
    private static final float[] TYROSINE_DIG =    {0.08F, 0.12F, 0.17F, 0.23F, 0.30F};
    private static final int[] RANGE_STRAIN =      {10, 9, 8, 7, 6};
    private static final float[] RANGE_GUARD =     {0.12F, 0.16F, 0.20F, 0.26F, 0.34F};
    public static final int RANGE_FROM = 8;        // blocks away the shooter has to be
    private static final int[] PROXI_STRAIN =      {11, 10, 9, 8, 7};
    private static final float[] PROXI_GUARD =     {0.02F, 0.025F, 0.03F, 0.04F, 0.05F}; // for every enemy near you
    public static final int PROXI_REACH = 6, PROXI_MOST = 4;
    private static final int[] JOINTS_STRAIN =     {9, 8, 7, 6, 5};
    private static final float[] JOINTS_STAND =    {0.20F, 0.30F, 0.40F, 0.55F, 0.75F}; // knockback it stops
    private static final float[] JOINTS_FALL =     {0.20F, 0.30F, 0.40F, 0.50F, 0.65F}; // fall damage it stops
    private static final int[] GENERATOR_STRAIN =  {9, 8, 7, 6, 5};
    private static final float[] GENERATOR_SHOCK = {2, 3, 4, 5, 7};
    public static final float GENERATOR_REACH = 2.5F;
    private static final int[] LIGAMENT_STRAIN =   {10, 9, 8, 7, 6};
    private static final float[] LIGAMENT_SPEED =  {0.06F, 0.08F, 0.10F, 0.13F, 0.16F};
    public static final int LIGAMENT_STEP_TIER = 4; // from this tier you also run up whole blocks

    // The Kiln Frame. Very strong, and very hard on your mind
    public static final float KILN_PUNCH = 15, KILN_SPEED = 0.95F, KILN_KNOCKBACK = 3.5F, KILN_WAVE = 3.6F, KILN_REACH = 0.8F;
    public static final int KILN_BURN = 5; // seconds a full punch sets things on fire
    public static final float KILN_GUARD = 0.20F, KILN_BLAST = 14, KILN_BLAST_REACH = 6.5F;
    // The arms on Sable Rook's back: they strike by themselves
    public static final float ROOK_CUT = 9, ROOK_REACH = 3.6F;
    public static final int ROOK_REST = 50;
    public static final int KILN_REST = 600, KILN_STEP_LANDING = 14;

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
            case BERSERK -> BERSERK_STRAIN[t.ordinal()];
            case NEWTON_MODULE -> NEWTON_STRAIN[t.ordinal()];
            case SECOND_HEART -> SECOND_HEART_STRAIN[t.ordinal()];
            case BLOOD_PUMP -> BLOOD_PUMP_STRAIN[t.ordinal()];
            case HEAL_ON_KILL -> HEAL_ON_KILL_STRAIN[t.ordinal()];
            case DETOXIFIER -> DETOXIFIER_STRAIN[t.ordinal()];
            case KERENZIKOV -> KERENZIKOV_STRAIN[t.ordinal()];
            case ADRENO_TRIGGER -> ADRENO_STRAIN[t.ordinal()];
            case SUBDERMAL_ARMOR -> SUBDERMAL_STRAIN[t.ordinal()];
            case OPTICAL_CAMO -> CAMO_STRAIN[t.ordinal()];
            case SHOCK_N_AWE -> SHOCK_STRAIN[t.ordinal()];
            case TITANIUM_BONES -> BONES_STRAIN[t.ordinal()];
            case DENSE_MARROW -> MARROW_STRAIN[t.ordinal()];
            case BALLISTIC_COPROCESSOR -> COPROCESSOR_STRAIN[t.ordinal()];
            case SMART_LINK -> SMART_LINK_STRAIN[t.ordinal()];
            case MONOWIRE -> MONOWIRE_STRAIN[t.ordinal()];
            case FORTIFIED_ANKLES -> ANKLES_STRAIN[t.ordinal()];
            case CYBERDECK -> DECK_STRAIN[t.ordinal()];
            case PROJECTILE_LAUNCHER -> LAUNCHER_STRAIN[t.ordinal()];
            case SELF_ICE -> ICE_STRAIN[t.ordinal()];
            case EX_DISK -> DISK_STRAIN[t.ordinal()];
            case BIOMONITOR -> MONITOR_STRAIN[t.ordinal()];
            case MICROROTORS -> ROTORS_STRAIN[t.ordinal()];
            case PAIN_EDITOR -> EDITOR_STRAIN[t.ordinal()];
            case REFLEX_TUNER -> REFLEX_STRAIN[t.ordinal()];
            case NEOFIBER -> FIBER_STRAIN[t.ordinal()];
            case NANO_PLATING -> NANO_STRAIN[t.ordinal()];
            case SCAR_COALESCER -> SCAR_STRAIN[t.ordinal()];
            case SHOCK_ABSORBER -> ABSORBER_STRAIN[t.ordinal()];
            case LYNX_PAWS -> LYNX_STRAIN[t.ordinal()];
            case LIMBIC_SYSTEM -> LIMBIC_STRAIN[t.ordinal()];
            case MECHATRONIC_CORE -> CORE_STRAIN[t.ordinal()];
            case SYNTHETIC_LUNGS -> LUNGS_STRAIN[t.ordinal()];
            case CATARESIST -> CATA_STRAIN[t.ordinal()];
            case PAINDUCER -> PAIN_STRAIN[t.ordinal()];
            case TYROSINE_INJECTOR -> TYROSINE_STRAIN[t.ordinal()];
            case RANGEGUARD -> RANGE_STRAIN[t.ordinal()];
            case PROXISHIELD -> PROXI_STRAIN[t.ordinal()];
            case SPRING_JOINTS -> JOINTS_STRAIN[t.ordinal()];
            case MICROGENERATOR -> GENERATOR_STRAIN[t.ordinal()];
            case LIGAMENT_SYSTEM -> LIGAMENT_STRAIN[t.ordinal()];
            case KILN_HEART -> 30;
            case KILN_FISTS -> 24;
            case KILN_STRIDERS -> 12;
            case ROOK_ARMS -> 26;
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
    /** How many blocks higher the jump in mid-air takes you. */
    public static float jumpHeight(Tier t) { return height(jumpPower(t)); }

    /** Follows the game's own gravity. */
    private static float height(float power) {
        float height = 0;
        for (float speed = power; speed > 0; speed = (speed - 0.08F) * 0.98F) height += speed;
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

    public static int rageTime(Tier t) { return ticks(RAGE_TIME[t.ordinal()]); }
    public static int rageCooldown(Tier t) { return ticks(RAGE_COOLDOWN[t.ordinal()]); }
    public static float rageGuard(Tier t) { return RAGE_GUARD[t.ordinal()]; }
    public static float ragePower(Tier t) { return RAGE_POWER[t.ordinal()]; }
    public static float rageHeal(Tier t) { return RAGE_HEAL[t.ordinal()]; }
    public static int rageCost(Tier t) { return RAGE_COST[t.ordinal()]; }
    public static int newtonSaves(Tier t) { return ticks(NEWTON_SAVES[t.ordinal()]); }
    public static float reviveHealth(Tier t) { return REVIVE_HEALTH[t.ordinal()]; }
    public static float pumpHeal(Tier t) { return PUMP_HEAL[t.ordinal()]; }
    public static float killHeal(Tier t) { return KILL_HEAL[t.ordinal()]; }
    public static float detoxLeft(Tier t) { return DETOX_LEFT[t.ordinal()]; }
    public static int dodgeTime(Tier t) { return ticks(DODGE_TIME[t.ordinal()]); }
    public static float dodgeSpeed(Tier t) { return DODGE_SPEED[t.ordinal()]; }
    public static float adrenoSpeed(Tier t) { return ADRENO_SPEED[t.ordinal()]; }
    public static int adrenoTime(Tier t) { return ticks(ADRENO_TIME[t.ordinal()]); }
    public static int skinArmor(Tier t) { return SKIN_ARMOR[t.ordinal()]; }
    public static int skinToughness(Tier t) { return SKIN_TOUGHNESS[t.ordinal()]; }
    public static int camoTime(Tier t) { return ticks(CAMO_TIME[t.ordinal()]); }
    public static float shockChance(Tier t) { return SHOCK_CHANCE[t.ordinal()]; }
    public static float shockDamage(Tier t) { return SHOCK_DAMAGE[t.ordinal()]; }
    public static float shockReach(Tier t) { return SHOCK_REACH[t.ordinal()]; }
    public static int bonesHealth(Tier t) { return BONES_HEALTH[t.ordinal()]; }
    public static float marrowPower(Tier t) { return MARROW_POWER[t.ordinal()]; }
    public static int bounces(Tier t) { return BOUNCES[t.ordinal()]; }
    public static int bounceAngle(Tier t) { return BOUNCE_ANGLE[t.ordinal()]; }
    public static float bouncePower(Tier t) { return BOUNCE_POWER[t.ordinal()]; }
    public static int linkCone(Tier t) { return t == null ? 0 : LINK_CONE[t.ordinal()]; }
    public static int linkRange(Tier t) { return t == null ? 0 : LINK_RANGE[t.ordinal()]; }
    public static float linkPower(Tier t) { return t == null ? 0 : LINK_POWER[t.ordinal()]; }
    public static float wireDamage(Tier t) { return WIRE_DAMAGE[t.ordinal()]; }
    public static float wireSpeed(Tier t) { return WIRE_SPEED[t.ordinal()]; }
    public static float wireReach(Tier t) { return WIRE_REACH[t.ordinal()]; }
    public static float leapPower(Tier t) { return LEAP_POWER[t.ordinal()]; }
    public static float leapHeight(Tier t) { return height(leapPower(t)); }
    public static int leapLanding(Tier t) { return LEAP_LANDING[t.ordinal()]; }
    public static float leapHunger(Tier t) { return LEAP_HUNGER[t.ordinal()]; }

    public static int deckRam(Tier t) { return DECK_RAM[t.ordinal()]; }
    public static float deckRefill(Tier t) { return DECK_REFILL[t.ordinal()]; }
    public static int deckReach(Tier t) { return DECK_REACH[t.ordinal()]; }
    public static float deckPower(Tier t) { return DECK_POWER[t.ordinal()]; }
    public static float rocketDamage(Tier t) { return ROCKET_DAMAGE[t.ordinal()]; }
    public static float rocketBlast(Tier t) { return ROCKET_BLAST[t.ordinal()]; }
    public static float diskXp(Tier t) { return DISK_XP[t.ordinal()]; }
    public static int diskRam(Tier t) { return DISK_RAM[t.ordinal()]; }
    public static float monitorHeal(Tier t) { return MONITOR_HEAL[t.ordinal()]; }
    public static float rotorsSpeed(Tier t) { return ROTORS_SPEED[t.ordinal()]; }
    public static float editorGuard(Tier t) { return EDITOR_GUARD[t.ordinal()]; }
    public static int reflexTime(Tier t) { return ticks(REFLEX_TIME[t.ordinal()]); }
    public static float reflexSpeed(Tier t) { return REFLEX_SPEED[t.ordinal()]; }
    public static float fiberChance(Tier t) { return FIBER_CHANCE[t.ordinal()]; }
    public static float scarGuard(Tier t) { return SCAR_GUARD[t.ordinal()]; }
    public static float recoilLeft(Tier t) { return t == null ? 1 : ABSORBER_LEFT[t.ordinal()]; }
    public static float lynxSeen(Tier t) { return LYNX_SEEN[t.ordinal()]; }
    public static float lynxSneak(Tier t) { return LYNX_SNEAK[t.ordinal()]; }

    public static float limbicChance(Tier t) { return LIMBIC_CHANCE[t.ordinal()]; }
    public static float limbicPower(Tier t) { return LIMBIC_POWER[t.ordinal()]; }
    public static float corePower(Tier t) { return CORE_POWER[t.ordinal()]; }
    public static int lungsAir(Tier t) { return LUNGS_AIR[t.ordinal()]; }
    public static float lungsSprint(Tier t) { return LUNGS_SPRINT[t.ordinal()]; }
    public static float cataGuard(Tier t) { return CATA_GUARD[t.ordinal()]; }
    public static float painLater(Tier t) { return PAIN_LATER[t.ordinal()]; }
    public static float tyrosineDig(Tier t) { return TYROSINE_DIG[t.ordinal()]; }
    public static float rangeGuard(Tier t) { return RANGE_GUARD[t.ordinal()]; }
    public static float proxiGuard(Tier t) { return PROXI_GUARD[t.ordinal()]; }
    public static float jointsStand(Tier t) { return JOINTS_STAND[t.ordinal()]; }
    public static float jointsFall(Tier t) { return JOINTS_FALL[t.ordinal()]; }
    public static float generatorShock(Tier t) { return GENERATOR_SHOCK[t.ordinal()]; }
    public static float ligamentSpeed(Tier t) { return LIGAMENT_SPEED[t.ordinal()]; }

    /** How long an implant with its own key or moment has to rest after it was used. */
    public static int rest(ImplantType type, Tier t) {
        return switch (type) {
            case SECOND_HEART -> ticks(REVIVE_COOLDOWN[t.ordinal()]);
            case BLOOD_PUMP -> ticks(PUMP_COOLDOWN[t.ordinal()]);
            case KERENZIKOV -> ticks(DODGE_COOLDOWN[t.ordinal()]);
            case OPTICAL_CAMO -> ticks(CAMO_COOLDOWN[t.ordinal()]);
            case SHOCK_N_AWE -> SHOCK_REST;
            case PROJECTILE_LAUNCHER -> ticks(ROCKET_REST[t.ordinal()]);
            case SELF_ICE -> ticks(ICE_REST[t.ordinal()]);
            case BIOMONITOR -> ticks(MONITOR_REST[t.ordinal()]);
            case REFLEX_TUNER -> ticks(REFLEX_REST[t.ordinal()]);
            case NANO_PLATING -> ticks(NANO_REST[t.ordinal()]);
            case KILN_HEART -> KILN_REST;
            case ROOK_ARMS -> ROOK_REST;
            default -> 0;
        };
    }

    private static int ticks(float seconds) { return Math.round(seconds * 20); }

    private Stats() {}
}
