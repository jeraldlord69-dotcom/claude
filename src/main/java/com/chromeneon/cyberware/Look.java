package com.chromeneon.cyberware;

/** What everyone else can see of a player's implants. Tiers run from 1 to 5, 0 means not fitted. */
public record Look(int spine, int legs, int gorilla, int mantis, boolean bladesOut) {
    public static final Look NONE = new Look(0, 0, 0, 0, false);

    public static Look of(Cyberware body) {
        return new Look(number(body, ImplantType.SANDEVISTAN), number(body, ImplantType.REINFORCED_TENDONS), number(body, ImplantType.GORILLA_ARMS),
                number(body, ImplantType.MANTIS_BLADES), body.bladesOut);
    }

    private static int number(Cyberware body, ImplantType type) {
        Tier tier = body.tier(type);
        return tier == null ? 0 : tier.number();
    }
}
