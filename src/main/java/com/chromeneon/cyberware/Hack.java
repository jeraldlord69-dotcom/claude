package com.chromeneon.cyberware;

import com.chromeneon.item.ImplantItem;
import com.chromeneon.registry.ModData;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * The quickhacks for a Cyberdeck. Each one is an item you make and slot into your deck. What they do is in Deck.
 * The numbers: the tier of the deck it needs, its RAM, and how long it lasts in ticks (0 for at once).
 */
public enum Hack implements StringRepresentable {
    // Combat: they hurt
    OVERHEAT(Group.COMBAT, 1, 3, 100), SHORT_CIRCUIT(Group.COMBAT, 1, 4, 0), CRYO_FLUSH(Group.COMBAT, 2, 4, 120), BRAIN_WORM(Group.COMBAT, 2, 4, 240), FEEDBACK_LOOP(Group.COMBAT, 2, 4, 200),
    CONTAGION(Group.COMBAT, 3, 5, 100), DEADFALL(Group.COMBAT, 3, 5, 34), LEECH(Group.COMBAT, 3, 5, 100), SYNAPSE_BURNOUT(Group.COMBAT, 3, 6, 0), CHAIN_LIGHTNING(Group.COMBAT, 3, 6, 0), DETONATE_GRENADE(Group.COMBAT, 4, 7, 30),
    // Control: they stop someone from doing things
    CRIPPLE_MOVEMENT(Group.CONTROL, 1, 3, 160), WEAPON_GLITCH(Group.CONTROL, 1, 3, 120), REPULSE(Group.CONTROL, 1, 3, 0), SONIC_SHOCK(Group.CONTROL, 1, 4, 40), REBOOT_OPTICS(Group.CONTROL, 2, 3, 100),
    MAGNET(Group.CONTROL, 2, 3, 0), LAG_SPIKE(Group.CONTROL, 2, 4, 160), SOFT_TARGET(Group.CONTROL, 2, 4, 200), CYBERWARE_MALFUNCTION(Group.CONTROL, 3, 5, 200), SHUTDOWN(Group.CONTROL, 4, 6, 160),
    // Covert: nobody needs to know you are there
    PING(Group.COVERT, 1, 2, 300), WHISTLE(Group.COVERT, 1, 2, 120), DISTRACT_ENEMIES(Group.COVERT, 1, 3, 120), MEMORY_WIPE(Group.COVERT, 2, 4, 300), DATAMINE(Group.COVERT, 2, 3, 300),
    MEMORY_TAP(Group.COVERT, 3, 2, 200), REQUEST_BACKUP(Group.COVERT, 3, 4, 160), WHITE_FLAG(Group.COVERT, 3, 5, 240),
    // Ultimate: only for the best decks
    OVERCLOCK(Group.ULTIMATE, 4, 3, 200), SYSTEM_COLLAPSE(Group.ULTIMATE, 4, 9, 100), MELTDOWN(Group.ULTIMATE, 4, 9, 80), CYBERPSYCHOSIS(Group.ULTIMATE, 5, 8, 240), TAKE_CONTROL(Group.ULTIMATE, 5, 9, 400),
    BLACKOUT(Group.ULTIMATE, 5, 10, 80), BLACKWALL_GATEWAY(Group.ULTIMATE, 5, 12, 120);

    public enum Group {
        COMBAT(0xFF4D5E), CONTROL(0xFFC23A), COVERT(0x3FE0D4), ULTIMATE(0xC86BFF);

        public final int colour;

        Group(int colour) { this.colour = colour; }

        public String id() { return name().toLowerCase(Locale.ROOT); }
        public Component title() { return Component.translatable("hack.chromeneon.group." + id()); }
    }

    // The numbers. Damage is for a deck of tier 1, better decks multiply it (Stats.deckPower). You have 20 health
    public static final float BURN = 1.4F, SHORT = 6, COLD = 3, COLD_AFTER = 0.6F, WORM = 0.8F, FEEDBACK = 0.5F, PLAGUE = 1.2F, FALL = 7, DRAIN = 1.1F, DRAIN_HEAL = 0.5F, BURNOUT = 5, BURNOUT_MISSING = 0.3F, BURNOUT_MOST = 12,
            CHAIN = 5, CHAIN_NEXT = 0.8F, GRENADE = 9, PUSH = 2, SONIC = 2, MELT = 1.2F, MELT_BLAST = 12, WALL = 1.6F;
    public static final float SOFT = 1.25F, SHUT_FIRST = 1.5F, LAG_LEFT = 0.5F, TOUGH_TIME = 0.4F; // the last: what is left of the time on a boss
    public static final int GRENADE_REACH = 4, SONIC_REACH = 3, SOFT_REACH = 5, DISTRACT_REACH = 10, BACKUP_REACH = 20, BLACKOUT_REACH = 8, MELT_REACH = 5, WALL_REACH = 7, PING_REACH = 40, CHAIN_REACH = 6, CHAIN_MOST = 5;
    public static final int TAP_RAM = 5, OVERCLOCK_PRICE = 1, WALL_PRICE = 4; // RAM back, health for each missing RAM, health for the Blackwall
    public static final float COLLAPSE_BELOW = 0.4F;

    /** What a deck comes with. */
    private static final List<Hack> STARTER = List.of(OVERHEAT, SHORT_CIRCUIT);
    private static final int[] SLOTS = {2, 3, 4, 6, 8};
    public static final int MOST_SLOTS = 8;

    public static final Codec<Hack> CODEC = StringRepresentable.fromEnum(Hack::values);
    public static final StreamCodec<ByteBuf, Hack> STREAM = ByteBufCodecs.idMapper(i -> values()[Math.clamp(i, 0, values().length - 1)], Hack::ordinal);

    public final Group group;
    public final int from, ram, time;

    Hack(Group group, int from, int ram, int time) {
        this.group = group;
        this.from = from;
        this.ram = ram;
        this.time = time;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    @Override public String getSerializedName() { return id(); }
    public Component title() { return Component.translatable("hack.chromeneon." + id()); }
    public Component about() { return Component.translatable("hack.chromeneon." + id() + ".about"); }
    /** These two work without anyone in front of you. */
    public boolean alone() { return this == PING || this == OVERCLOCK; }

    // ---- Inside a deck -----------------------------------------------------------------------------------------------

    public static int slots(Tier deck) { return deck == null ? 0 : SLOTS[deck.ordinal()]; }
    public static boolean isDeck(ItemStack stack) { return stack.getItem() instanceof ImplantItem implant && implant.type == ImplantType.CYBERDECK; }

    /** Everything that is slotted into a deck. A new one comes with two. */
    public static List<Hack> in(ItemStack deck) { return isDeck(deck) ? deck.getOrDefault(ModData.HACKS.get(), STARTER) : List.of(); }
    public static void put(ItemStack deck, List<Hack> hacks) { deck.set(ModData.HACKS.get(), List.copyOf(hacks)); }

    /** An upgraded deck keeps its quickhacks. */
    public static void keep(List<ItemStack> used, ItemStack made) {
        if (!isDeck(made)) return;
        for (ItemStack stack : used) if (isDeck(stack) && stack.has(ModData.HACKS.get())) {
            put(made, in(stack));
            return;
        }
    }
}
