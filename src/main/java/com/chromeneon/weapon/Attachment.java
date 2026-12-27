package com.chromeneon.weapon;

import com.chromeneon.registry.ModData;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/** Things you can fit to a gun, one in each place. What each one changes is in Build.java. */
public enum Attachment implements StringRepresentable {
    RED_DOT(Place.SIGHT, 0xFF5A66), LONG_SCOPE(Place.SIGHT, 0x5AE6F0),
    SILENCER(Place.MUZZLE, 0x63DCD2), MUZZLE_BRAKE(Place.MUZZLE, 0xFF8A5A), LONG_BARREL(Place.MUZZLE, 0xF2C84E),
    BIG_MAGAZINE(Place.MAGAZINE, 0xFFC878), QUICK_MAGAZINE(Place.MAGAZINE, 0xFF7A5A),
    LASER_POINTER(Place.BELOW, 0xFF5A66), FOREGRIP(Place.BELOW, 0xF2C84E),
    HOT_CHAMBER(Place.CHAMBER, 0xFFA046), COLD_CHAMBER(Place.CHAMBER, 0xA8D8FF), LIVE_WIRE(Place.CHAMBER, 0x3CF0F0),
    // Nobody can make these. Each one belongs to a boss
    WRECKER(Place.CHAMBER, 0xFFB03C), JAMMER(Place.CHAMBER, 0xCE78FF), HIVE_LINK(Place.CHAMBER, 0x60D6FF);

    public enum Place {
        SIGHT, MUZZLE, MAGAZINE, BELOW, CHAMBER;

        public Component title() { return Component.translatable("gui.chromeneon.gun.place." + name().toLowerCase(Locale.ROOT)); }
    }

    public static final Codec<Attachment> CODEC = StringRepresentable.fromEnum(Attachment::values);
    public static final StreamCodec<ByteBuf, Attachment> STREAM = ByteBufCodecs.idMapper(i -> values()[Math.clamp(i, 0, values().length - 1)], Attachment::ordinal);

    public final Place place;
    public final int colour;

    Attachment(Place place, int colour) {
        this.place = place;
        this.colour = colour;
    }

    /** The smart rifle and the sniper rifle have a sight of their own, a revolver has no magazine, and a small gun has no room for a second hand in front. */
    public boolean fits(Gun gun) {
        return switch (this) {
            case RED_DOT -> gun != Gun.SMART_RIFLE && gun != Gun.SNIPER;
            case LONG_SCOPE -> gun != Gun.SMART_RIFLE && gun != Gun.SNIPER && gun != Gun.SHOTGUN;
            case SILENCER -> gun != Gun.SHOTGUN && gun != Gun.REVOLVER;
            case BIG_MAGAZINE -> gun != Gun.REVOLVER;
            case QUICK_MAGAZINE -> gun != Gun.SHOTGUN;
            case HIVE_LINK -> gun != Gun.SMART_RIFLE;
            case FOREGRIP -> gun == Gun.SMG || gun == Gun.SMART_RIFLE || gun == Gun.SNIPER;
            default -> true;
        };
    }

    /** Only a boss leaves it behind. */
    public boolean rare() { return this == WRECKER || this == JAMMER || this == HIVE_LINK; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    @Override public String getSerializedName() { return id(); }
    public Component title() { return Component.translatable("item.chromeneon." + id()); }
    public Component about() { return Component.translatable("attachment.chromeneon." + id()); }
    public Component price() { return Component.translatable("attachment.chromeneon." + id() + ".price"); }

    // ---- On a gun ----

    public static List<Attachment> in(ItemStack stack) { return stack.getOrDefault(ModData.ATTACHMENTS.get(), List.of()); }

    public static void put(ItemStack stack, List<Attachment> parts) {
        if (parts.isEmpty()) stack.remove(ModData.ATTACHMENTS.get());
        else stack.set(ModData.ATTACHMENTS.get(), List.copyOf(parts));
    }

    /** Fits this to a gun. Gives back what was in its place, or null. */
    public Attachment fit(ItemStack gun) {
        List<Attachment> parts = new ArrayList<>(in(gun));
        Attachment before = null;
        for (Attachment part : parts) if (part.place == place) before = part;
        parts.remove(before);
        parts.add(this);
        parts.sort(null);
        put(gun, parts);
        return before;
    }
}
