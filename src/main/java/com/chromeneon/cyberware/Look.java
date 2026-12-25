package com.chromeneon.cyberware;

/** What everyone else can see of a player's implants. Tiers run from 1 to 5, 0 means not fitted. */
public record Look(int spine, int legs, int gorilla, int mantis, int ankles, int wire, boolean bladesOut, boolean hidden, boolean raging) {
    public static final Look NONE = new Look(0, 0, 0, 0, 0, 0, false, false, false);

    public static Look of(Cyberware body) {
        return new Look(number(body, ImplantType.SANDEVISTAN), number(body, ImplantType.REINFORCED_TENDONS), number(body, ImplantType.GORILLA_ARMS),
                number(body, ImplantType.MANTIS_BLADES), number(body, ImplantType.FORTIFIED_ANKLES), number(body, ImplantType.MONOWIRE),
                body.bladesOut, body.left(ImplantType.OPTICAL_CAMO) > 0, body.rageLeft > 0);
    }

    private static int number(Cyberware body, ImplantType type) {
        Tier tier = body.tier(type);
        return tier == null ? 0 : tier.number();
    }
}
