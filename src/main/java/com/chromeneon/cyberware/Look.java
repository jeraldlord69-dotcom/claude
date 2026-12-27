package com.chromeneon.cyberware;

/** What everyone else can see of a player's implants. shell is 1 or 2 inside the Lampguard. Tiers run from 1 to 5, 0 means not fitted. kiln counts the parts of the Kiln Frame: 1 for the heart, 2 for the fists, 4 for the striders. 8 is for the arms of Sable Rook. */
public record Look(int spine, int legs, int gorilla, int mantis, int ankles, int wire, int launcher, int kiln, int shell, boolean bladesOut, boolean hidden, boolean raging) {
    public static final Look NONE = new Look(0, 0, 0, 0, 0, 0, 0, 0, 0, false, false, false);
    public static final int HEART = 1, FISTS = 2, STRIDERS = 4, ROOK = 8;

    /** Arms you punch with. */
    public int heavy() { return gorilla + (kiln & FISTS) + shell; }

    public static Look of(Cyberware body) {
        return new Look(number(body, ImplantType.SANDEVISTAN), number(body, ImplantType.REINFORCED_TENDONS), number(body, ImplantType.GORILLA_ARMS),
                number(body, ImplantType.MANTIS_BLADES), number(body, ImplantType.FORTIFIED_ANKLES), number(body, ImplantType.MONOWIRE), number(body, ImplantType.PROJECTILE_LAUNCHER),
                (body.tier(ImplantType.KILN_HEART) == null ? 0 : HEART) | (body.tier(ImplantType.KILN_FISTS) == null ? 0 : FISTS) | (body.tier(ImplantType.KILN_STRIDERS) == null ? 0 : STRIDERS) | (body.tier(ImplantType.ROOK_ARMS) == null ? 0 : ROOK),
                body.guest.shell(), body.bladesOut, body.left(ImplantType.OPTICAL_CAMO) > 0, body.rageLeft > 0);
    }

    private static int number(Cyberware body, ImplantType type) {
        Tier tier = body.tier(type);
        return tier == null ? 0 : tier.number();
    }
}
