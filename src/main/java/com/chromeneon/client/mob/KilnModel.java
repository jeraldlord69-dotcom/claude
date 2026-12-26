package com.chromeneon.client.mob;

import com.chromeneon.mob.Fighter.Move;
import net.minecraft.util.Mth;

/** Magnus Kiln: a man in a furnace. Moves like a cyberpsycho with heavy fists, only slower and wider. */
public class KilnModel extends PsychoModel {
    public KilnModel() { super("kiln"); }

    @Override protected boolean fists(MobLook s) { return true; }

    @Override
    protected void dress(MobLook s) {
        turn("arm_r", 0, 0, 7);
        turn("arm_l", 0, 0, -7);
        turn("leg_r", 0, 0, 3);
        turn("leg_l", 0, 0, -3);
        turn("jaw", s.angry ? 74 : -4, 0, 0); // the visor falls shut when it starts
        float swell = s.move == Move.CHARGE ? 1 + 0.06F * Math.clamp(s.sinceMove / s.move.hit, 0, 1) : 1 + 0.012F * Mth.sin(s.ageInTicks * 0.12F);
        scale("furnace", swell);
    }
}
