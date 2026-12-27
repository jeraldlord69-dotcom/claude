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
    BALLISTIC_COPROCESSOR(BodySystem.HANDS), SMART_LINK(BodySystem.HANDS), MONOWIRE(BodySystem.ARMS), FORTIFIED_ANKLES(BodySystem.LEGS),
    CYBERDECK(BodySystem.OPERATING_SYSTEM), PROJECTILE_LAUNCHER(BodySystem.ARMS), SELF_ICE(BodySystem.CORTEX), EX_DISK(BodySystem.CORTEX),
    BIOMONITOR(BodySystem.HEART), MICROROTORS(BodySystem.HEART), PAIN_EDITOR(BodySystem.IMMUNE), REFLEX_TUNER(BodySystem.NERVES), NEOFIBER(BodySystem.NERVES),
    NANO_PLATING(BodySystem.SKIN), SCAR_COALESCER(BodySystem.SKELETON), SHOCK_ABSORBER(BodySystem.HANDS), LYNX_PAWS(BodySystem.LEGS),
    LIMBIC_SYSTEM(BodySystem.CORTEX), MECHATRONIC_CORE(BodySystem.CORTEX), SYNTHETIC_LUNGS(BodySystem.HEART), CATARESIST(BodySystem.IMMUNE), PAINDUCER(BodySystem.IMMUNE),
    TYROSINE_INJECTOR(BodySystem.NERVES), RANGEGUARD(BodySystem.SKIN), PROXISHIELD(BodySystem.SKIN), SPRING_JOINTS(BodySystem.SKELETON), MICROGENERATOR(BodySystem.HANDS), LIGAMENT_SYSTEM(BodySystem.LEGS),
    /** Parts of the Kiln Frame. There is only one version of each, and only its owner drops them. */
    KILN_HEART(BodySystem.OPERATING_SYSTEM), KILN_FISTS(BodySystem.ARMS), KILN_STRIDERS(BodySystem.LEGS),
    /** The second pair of arms on Sable Rook's back. */
    ROOK_ARMS(BodySystem.SKELETON);

    public final BodySystem system;

    ImplantType(BodySystem system) {
        this.system = system;
    }

    /** One of a kind: no tiers and no recipe. */
    public boolean unique() { return ordinal() >= KILN_HEART.ordinal(); }
    public String id() { return name().toLowerCase(Locale.ROOT); }
}
