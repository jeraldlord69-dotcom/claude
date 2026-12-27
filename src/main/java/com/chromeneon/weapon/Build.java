package com.chromeneon.weapon;

import java.util.List;
import net.minecraft.world.item.ItemStack;

/** A gun together with everything fitted to it. The server and your own game both ask this, so they always agree. The numbers for each attachment are here. */
public record Build(Gun gun, List<Attachment> parts) {
    /** The gun in this stack with its parts, or null. */
    public static Build of(ItemStack stack) {
        Gun gun = Gun.of(stack);
        return gun == null ? null : new Build(gun, Attachment.in(stack));
    }

    public boolean has(Attachment part) { return parts.contains(part); }
    private float with(Attachment part, float factor) { return parts.contains(part) ? factor : 1; }

    public int magazine() { return Math.round(gun.magazine * with(Attachment.BIG_MAGAZINE, 1.5F)); }
    public float damage() {
        boolean chamber = has(Attachment.HOT_CHAMBER) || has(Attachment.COLD_CHAMBER) || has(Attachment.LIVE_WIRE);
        return with(Attachment.WRECKER, 1.3F) * with(Attachment.HIVE_LINK, 0.8F) * with(Attachment.SILENCER, 0.9F) * with(Attachment.LONG_BARREL, 1.1F) * (chamber ? 0.85F : 1);
    }
    /** How much further rounds stay strong. */
    public float reach() { return with(Attachment.LONG_BARREL, 1.4F) * with(Attachment.LONG_SCOPE, 1.2F); }
    public float recoil() { return with(Attachment.MUZZLE_BRAKE, 0.6F) * with(Attachment.FOREGRIP, 0.75F) * with(Attachment.WRECKER, 1.6F); }
    /** How much worse your aim gets with every shot. */
    public float heat() { return (gun.small() ? 0.35F : gun == Gun.SMG ? 0.09F : gun.automatic ? 0.13F : 0.2F) * with(Attachment.FOREGRIP, 0.6F); }
    public float spread(boolean aiming) {
        float parts = with(Attachment.MUZZLE_BRAKE, 0.8F);
        return aiming ? gun.aimedSpread * parts * with(Attachment.RED_DOT, 0.6F) * with(Attachment.LONG_SCOPE, 0.3F) : gun.spread * parts * with(Attachment.LASER_POINTER, 0.55F) * with(Attachment.LONG_BARREL, 1.25F);
    }
    public float reload() { return gun.reload * with(Attachment.BIG_MAGAZINE, 1.2F) * with(Attachment.QUICK_MAGAZINE, 0.65F); }
    public float reloadTime(int missing) { return gun == Gun.SHOTGUN ? Gun.SHELL_START + Gun.SHELL_EACH * missing + Gun.SHELL_END : reload(); }
    public boolean silent() { return has(Attachment.SILENCER); }
    /** Looks through a scope when aiming. */
    public boolean scoped() { return gun == Gun.SNIPER || has(Attachment.LONG_SCOPE); }
    /** What the rounds carry, or null. */
    public Attachment chamber() {
        for (Attachment part : parts) if (part.place == Attachment.Place.CHAMBER) return part;
        return null;
    }
    /** Whether its rounds steer towards someone. */
    public boolean steers() { return gun == Gun.SMART_RIFLE || has(Attachment.HIVE_LINK); }

    /** Someone who isn't after you yet takes this much more from a silenced gun. */
    public static final float SURPRISE = 1.4F;
    public static final int BURNS = 4, COLD_TIME = 50, JAM_TIME = 80;
    /** Someone hit by a Jammer only does this part of their damage. */
    public static final float JAMMED = 0.6F;
    /** A spark from a Live Wire jumps this far to one more enemy, and does this part of the damage. */
    public static final float JUMPS = 5, JUMP_PART = 0.4F;
}
