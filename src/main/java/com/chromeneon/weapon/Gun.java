package com.chromeneon.weapon;

import com.chromeneon.registry.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * How strong every gun is. This is the file to edit for balance.
 * Times are in ticks (20 a second), distances in blocks, spread in degrees.
 * For comparison: a full bow shot does 6 to 10 damage about once a second.
 */
public enum Gun {
    /** Reliable: one shot for each click, small recoil. */
    PISTOL(5, 1, 12, 6, 30, 4.2F, 1.5F, 0.2F, false, 30, 80, 600),
    /** Terrible up close and harmless far away. Shells go in one at a time, so you can stop loading and shoot. */
    SHOTGUN(2.5F, 7, 5, 18, 0, 3.4F, 4.4F, 3.2F, false, 8, 22, 450),
    /** Hold to keep shooting. Slow rounds that steer to whoever you point near. */
    SMART_RIFLE(3, 1, 24, 4, 46, 1.9F, 2.6F, 0.9F, true, 50, 90, 1300);

    public static final float HEADSHOT = 1.5F;                          // pistol only
    public static final int SMART_RANGE = 40;
    public static final float SMART_CONE = 11, SMART_CONE_AIMED = 16;   // how far from your crosshair a target may be, in degrees
    public static final float SMART_TURN = 13;                          // how sharply a round can turn, in degrees for each tick
    /** Loading a shotgun: getting ready, each shell, and working the pump afterwards. */
    public static final int SHELL_START = 7, SHELL_EACH = 9, SHELL_END = 8;
    /** A new magazine counts once it clicks in, this far through the reload. */
    public static final float LOADED_AT = 0.7F;

    public final float damage, speed, spread, aimedSpread;
    public final int pellets, magazine, wait, reload, full, weakest, durability;
    public final boolean automatic;

    Gun(float damage, int pellets, int magazine, int wait, int reload, float speed, float spread, float aimedSpread, boolean automatic, int full, int weakest, int durability) {
        this.damage = damage;
        this.pellets = pellets;
        this.magazine = magazine;
        this.wait = wait;
        this.reload = reload;
        this.speed = speed;
        this.spread = spread;
        this.aimedSpread = aimedSpread;
        this.automatic = automatic;
        this.full = full;
        this.weakest = weakest;
        this.durability = durability;
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    /** Full damage up close, down to a quarter far away. */
    public float damageAt(double distance) {
        float far = (float) Math.clamp((distance - full) / (weakest - full), 0, 1);
        return damage * (1 - 0.75F * far);
    }

    public int reloadTime(int missing) { return this == SHOTGUN ? SHELL_START + SHELL_EACH * missing + SHELL_END : reload; }

    public Item ammo() {
        return switch (this) {
            case PISTOL -> ModItems.PISTOL_ROUNDS.get();
            case SHOTGUN -> ModItems.SHOTGUN_SHELLS.get();
            case SMART_RIFLE -> ModItems.SMART_ROUNDS.get();
        };
    }

    /** The gun in this stack, or null. */
    public static Gun of(ItemStack stack) { return stack.getItem() instanceof GunItem item ? item.gun : null; }
}
