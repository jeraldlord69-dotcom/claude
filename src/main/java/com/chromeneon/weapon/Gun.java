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
    PISTOL(5, 1, 12, 6, 30, 4.2F, 1.5F, 0.2F, false, 30, 80, 600, 1.5F),
    /** Terrible up close and harmless far away. Shells go in one at a time, so you can stop loading and shoot. */
    SHOTGUN(2.5F, 7, 5, 18, 0, 3.4F, 4.4F, 3.2F, false, 8, 22, 450, 1),
    /** Hold to keep shooting. Slow rounds that steer to whoever you point near. */
    SMART_RIFLE(3, 1, 24, 4, 46, 1.9F, 2.6F, 0.9F, true, 50, 90, 1300, 1),
    /** Hold for a storm of small rounds. Strong up close, hard to control, and always hungry for rounds. */
    SMG(2.2F, 1, 30, 2, 40, 3.8F, 3.4F, 1.6F, true, 16, 40, 1300, 1),
    /** Six heavy rounds. Slow, and every one counts. */
    REVOLVER(11, 1, 6, 13, 46, 5.2F, 1.9F, 0.12F, false, 36, 90, 500, 1.6F),
    /** One round every second and a half, through two enemies. Useless from the hip. */
    SNIPER(20, 1, 4, 30, 58, 9, 6.5F, 0, false, 90, 160, 400, 2);

    public static final int SMART_RANGE = 40;
    public static final float SMART_CONE = 11, SMART_CONE_AIMED = 16;   // how far from your crosshair a target may be, in degrees
    public static final float SMART_TURN = 13;                          // how sharply a round can turn, in degrees for each tick
    /** Loading a shotgun: getting ready, each shell, and working the pump afterwards. */
    public static final int SHELL_START = 7, SHELL_EACH = 9, SHELL_END = 8;
    /** A new magazine counts once it clicks in, this far through the reload. */
    public static final float LOADED_AT = 0.7F;

    /** Damage of a hit in the head, times this. */
    public final float headshot;
    public final float damage, speed, spread, aimedSpread;
    public final int pellets, magazine, wait, reload, full, weakest, durability;
    public final boolean automatic;

    Gun(float damage, int pellets, int magazine, int wait, int reload, float speed, float spread, float aimedSpread, boolean automatic, int full, int weakest, int durability, float headshot) {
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
        this.headshot = headshot;
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }

    /** Full damage up close, down to a quarter far away. */
    public float damageAt(double distance) {
        float far = (float) Math.clamp((distance - full) / (weakest - full), 0, 1);
        return damage * (1 - 0.75F * far);
    }

    /** Held in one hand, with the other one around it. */
    public boolean small() { return this == PISTOL || this == REVOLVER; }

    public Item ammo() {
        return switch (this) {
            case PISTOL, SMG -> ModItems.PISTOL_ROUNDS.get();
            case SHOTGUN -> ModItems.SHOTGUN_SHELLS.get();
            case SMART_RIFLE -> ModItems.SMART_ROUNDS.get();
            case REVOLVER, SNIPER -> ModItems.HEAVY_ROUNDS.get();
        };
    }

    /** The gun in this stack, or null. */
    public static Gun of(ItemStack stack) { return stack.getItem() instanceof GunItem item ? item.gun : null; }
}
