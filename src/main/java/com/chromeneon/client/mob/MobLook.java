package com.chromeneon.client.mob;

import com.chromeneon.mob.Fighter;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Everything a character's model needs to know for one picture. */
public class MobLook extends LivingEntityRenderState {
    public Fighter.Move move = Fighter.Move.NONE;
    /** Ticks since the move began, and since the character appeared. */
    public float time, sinceMove;
    public boolean angry, gunner, calm, simple;
    public int kit, tier = 1, face;
    public boolean raging;
    public int gang, phase = 1, doing, seed;
    public float lean, roll;
    /** Sable Rook: worn out, and the line he aims along, counted from his feet. */
    public boolean open;
    public net.minecraft.world.phys.Vec3 tip, aim;

    /** Whether a cyberpsycho has this implant. */
    public boolean has(com.chromeneon.cyberware.ImplantType type) { return (kit & 1 << type.ordinal()) != 0; }

    /** A copy at another moment, for the light a blade leaves behind. */
    MobLook at(float time) {
        MobLook then = new MobLook();
        then.move = move;
        then.time = time;
        then.sinceMove = sinceMove;
        then.angry = angry;
        then.gunner = gunner;
        then.calm = calm;
        then.gang = gang;
        then.kit = kit;
        then.tier = tier;
        then.face = face;
        then.raging = raging;
        then.phase = phase;
        then.seed = seed;
        then.yRot = yRot;
        then.xRot = xRot;
        then.ageInTicks = ageInTicks;
        then.walkAnimationPos = walkAnimationPos;
        then.walkAnimationSpeed = walkAnimationSpeed;
        then.deathTime = deathTime;
        return then;
    }
}
