package com.chromeneon.cyberware;

import static com.chromeneon.cyberware.ImplantType.*;

import com.chromeneon.item.AugmentItem;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.registry.ModData;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * Small extras that slot into an implant. The strong ones have a price, the weaker ones are free.
 * What they do is spread over Cyberware, Quiet and Combat, and all their numbers are here.
 */
public enum Augment implements StringRepresentable {
    // With a price
    ENDLESS_LOOP(true, SANDEVISTAN),
    OVERCLOCK(true, KIROSHI, SANDEVISTAN, BERSERK, MANTIS_BLADES, KERENZIKOV, OPTICAL_CAMO, PROJECTILE_LAUNCHER, KILN_HEART),
    BLOOD_EDGE(true, GORILLA_ARMS, MANTIS_BLADES, MONOWIRE, KILN_FISTS, ROOK_ARMS),
    LIGHT_FRAME(true, REINFORCED_TENDONS, FORTIFIED_ANKLES, LYNX_PAWS, LIGAMENT_SYSTEM, KILN_STRIDERS),
    CRACKED_FIRMWARE(true),
    REDLINE(true, BERSERK),
    HOT_WIRE(true, CYBERDECK),
    BIG_WARHEAD(true, PROJECTILE_LAUNCHER),
    BLOOD_DEBT(true, BLOOD_PUMP, HEAL_ON_KILL, BIOMONITOR),
    HEAVY_PLATE(true, SUBDERMAL_ARMOR, NANO_PLATING, RANGEGUARD, PROXISHIELD, TITANIUM_BONES),
    // Free
    QUICK_RELAY(false, KIROSHI, SANDEVISTAN, BERSERK, MANTIS_BLADES, KERENZIKOV, OPTICAL_CAMO, PROJECTILE_LAUNCHER, KILN_HEART, SECOND_HEART, BLOOD_PUMP, BIOMONITOR, SELF_ICE, REFLEX_TUNER, NANO_PLATING, ROOK_ARMS),
    FINE_EDGE(false, GORILLA_ARMS, MANTIS_BLADES, MONOWIRE, KILN_FISTS, PROJECTILE_LAUNCHER, ROOK_ARMS),
    SOFT_LINING(false),
    LONG_COIL(false, SANDEVISTAN, BERSERK, KERENZIKOV, OPTICAL_CAMO, REFLEX_TUNER, ADRENO_TRIGGER),
    LIGHT_STEP(false, REINFORCED_TENDONS, FORTIFIED_ANKLES, LYNX_PAWS, LIGAMENT_SYSTEM, KILN_STRIDERS),
    BACKING_PLATE(false, SUBDERMAL_ARMOR, NANO_PLATING, OPTICAL_CAMO, SHOCK_N_AWE, RANGEGUARD, PROXISHIELD, TITANIUM_BONES, DENSE_MARROW, SCAR_COALESCER, SPRING_JOINTS),
    SPARE_RAM(false, CYBERDECK, EX_DISK),
    WARM_BLOOD(false, SECOND_HEART, BLOOD_PUMP, HEAL_ON_KILL, BIOMONITOR, MICROROTORS, SYNTHETIC_LUNGS),
    WIDE_LENS(false, KIROSHI),
    STEADY_GRIP(false, BALLISTIC_COPROCESSOR, SMART_LINK, SHOCK_ABSORBER, MICROGENERATOR);

    // The numbers. For comparison: you have 20 health, and a heart is 2 of it
    public static final float ENDLESS_PRICE = 1;                                  // health a second
    public static final float OVERCLOCK_REST = 0.60F, OVERCLOCK_PRICE = 2;        // part of the wait that is left, health for every use
    public static final float BLOOD_POWER = 0.30F, BLOOD_PRICE = 0.5F;            // extra damage, health for every full hit
    public static final float FRAME_SPEED = 0.14F, FRAME_HEALTH = -4;
    public static final int FIRMWARE_STRAIN = 10;
    public static final float REDLINE_TIME = 1.60F;
    public static final int REDLINE_CRASH = 120;                                  // ticks of being weak and slow afterwards
    public static final float HOT_REFILL = 2, HOT_PRICE = 1;                      // health for every hack
    public static final float WARHEAD_POWER = 1.35F, WARHEAD_BLAST = 1, WARHEAD_REST = 1.40F;
    public static final float DEBT_HEAL = 1.50F, DEBT_HEALTH = -2;
    public static final float PLATE_ARMOR = 4, PLATE_SPEED = -0.08F;
    public static final float RELAY_REST = 0.88F, FINE_POWER = 0.08F, COIL_TIME = 1.15F, STEP_SPEED = 0.04F, GRIP_LEFT = 0.90F;
    public static final int LINING_STRAIN = -3, BACKING_ARMOR = 1, RAM = 1, BLOOD_HEALTH = 2, LENS_RANGE = 5;

    public static final Codec<Augment> CODEC = StringRepresentable.fromEnum(Augment::values);
    public static final StreamCodec<ByteBuf, Augment> STREAM = ByteBufCodecs.idMapper(i -> values()[Math.clamp(i, 0, values().length - 1)], Augment::ordinal);

    public final boolean priced;
    private final Set<ImplantType> where; // empty means everywhere

    Augment(boolean priced, ImplantType... where) {
        this.priced = priced;
        this.where = where.length == 0 ? EnumSet.noneOf(ImplantType.class) : EnumSet.of(where[0], where);
    }

    /** Whether it does anything in this kind of implant. */
    public boolean fits(ImplantType type) { return where.isEmpty() ? this != CRACKED_FIRMWARE || !type.unique() : where.contains(type); }

    /** Whether it can go into this very implant: the right kind, not already in there, and no use on the best tier for the one that lifts it a tier. */
    public boolean fits(ItemStack stack) {
        return stack.getItem() instanceof ImplantItem implant && fits(implant.type) && !in(stack).contains(this) && (this != CRACKED_FIRMWARE || implant.tier != Tier.NETHERITE);
    }

    public int strain() { return this == CRACKED_FIRMWARE ? FIRMWARE_STRAIN : this == SOFT_LINING ? LINING_STRAIN : 0; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    @Override public String getSerializedName() { return id(); }
    /** Hot for the ones with a price, cool for the free ones. */
    public int colour() { return priced ? 0xFF7A66 : 0x7FE6DE; }
    public Component title() { return Component.translatable("item.chromeneon." + id()); }
    public Component buff() { return Component.translatable("augment.chromeneon." + id()); }
    public Component price() { return Component.translatable(priced ? "augment.chromeneon." + id() + ".price" : "augment.chromeneon.free"); }
    public Component where() { return Component.translatable("augment.chromeneon." + id() + ".where"); }

    // ---- Inside an implant -------------------------------------------------------------------------------------------

    /** How many an implant can hold. */
    public static int slots(ItemStack stack) { return !(stack.getItem() instanceof ImplantItem implant) ? 0 : implant.type.unique() ? 2 : slots(implant.tier); }
    public static int slots(Tier tier) { return tier.number() >= 5 ? 3 : tier.number() >= 3 ? 2 : 1; }

    public static List<Augment> in(ItemStack stack) { return stack.getOrDefault(ModData.AUGMENTS.get(), List.of()); }
    public static void put(ItemStack stack, List<Augment> augments) {
        if (augments.isEmpty()) stack.remove(ModData.AUGMENTS.get());
        else stack.set(ModData.AUGMENTS.get(), List.copyOf(augments));
    }

    /** An upgraded implant keeps what was slotted into the one below it. */
    public static void keep(List<ItemStack> used, ItemStack made) {
        if (!(made.getItem() instanceof ImplantItem next)) return;
        for (ItemStack stack : used) {
            if (!(stack.getItem() instanceof ImplantItem old) || old.type != next.type || in(stack).isEmpty()) continue;
            put(made, in(stack));
            return;
        }
    }

    /** What to give back when the upgraded implant has no use for one of them any more. */
    public static List<ItemStack> misfits(ItemStack made) {
        List<Augment> stay = new ArrayList<>();
        List<ItemStack> out = new ArrayList<>();
        for (Augment augment : in(made)) {
            if (augment == CRACKED_FIRMWARE && made.getItem() instanceof ImplantItem implant && implant.tier == Tier.NETHERITE) out.add(AugmentItem.of(augment));
            else stay.add(augment);
        }
        if (!out.isEmpty()) put(made, stay);
        return out;
    }
}
