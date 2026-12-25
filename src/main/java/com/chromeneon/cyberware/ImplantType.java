package com.chromeneon.cyberware;

import java.util.Locale;

/** Each kind of implant, and the part of the body it goes into. */
public enum ImplantType {
    KIROSHI(BodySystem.EYES), SANDEVISTAN(BodySystem.OPERATING_SYSTEM);

    public final BodySystem system;

    ImplantType(BodySystem system) {
        this.system = system;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
}
