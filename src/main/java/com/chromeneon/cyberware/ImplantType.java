package com.chromeneon.cyberware;

import java.util.Locale;

/** Each kind of implant, and the part of the body it goes into. */
public enum ImplantType {
    KIROSHI(BodySystem.EYES), SANDEVISTAN(BodySystem.OPERATING_SYSTEM),
    REINFORCED_TENDONS(BodySystem.LEGS), GORILLA_ARMS(BodySystem.ARMS), MANTIS_BLADES(BodySystem.ARMS),
    BERSERK(BodySystem.OPERATING_SYSTEM), NEWTON_MODULE(BodySystem.CORTEX),
    SECOND_HEART(BodySystem.HEART), BLOOD_PUMP(BodySystem.HEART), HEAL_ON_KILL(BodySystem.HEART), DETOXIFIER(BodySystem.IMMUNE),
    KERENZIKOV(BodySystem.NERVES), ADRENO_TRIGGER(BodySystem.NERVES),
    SUBDERMAL_ARMOR(BodySystem.SKIN), OPTICAL_CAMO(BodySystem.SKIN), SHOCK_N_AWE(BodySystem.SKIN),
    TITANIUM_BONES(BodySystem.SKELETON), DENSE_MARROW(BodySystem.SKELETON),
    BALLISTIC_COPROCESSOR(BodySystem.HANDS), SMART_LINK(BodySystem.HANDS), MONOWIRE(BodySystem.ARMS), FORTIFIED_ANKLES(BodySystem.LEGS);

    public final BodySystem system;

    ImplantType(BodySystem system) {
        this.system = system;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
}
