package com.chromeneon.client.screen;

import com.chromeneon.client.CyberHud;
import com.chromeneon.client.HackMarks;
import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Hack;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.item.QuickhackItem;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Your Cyberdeck from the inside: its slots on top, every quickhack there is below. Click one you carry to slot it in. */
public class QuickhackScreen extends Screen {
    private static final int WIDE = 308, TALL = 214, SLOT = 26, CHIP = 20, STEP = 22, SLOTS_Y = 27, LIST_X = 58, LIST_Y = 66, ROW = 24, NOTE_Y = 164;
    private int left, top;
    private Hack shown; // the one described at the bottom
    private Hack pointed; // the one under the mouse this frame
    private long opened, refusedAt;
    private Hack refused;
    private Neon.Button out;

    public QuickhackScreen() { super(Component.translatable("gui.chromeneon.hacks.title")); }

    private static Cyberware body() { return Cyberware.shown; }
    private static List<Hack> inside() { return Hack.in(body().fitted(ImplantType.CYBERDECK)); }
    private static Tier deck() { return body().tier(ImplantType.CYBERDECK); }
    private static int tint(Hack hack) { return 0xFF000000 | hack.group.colour; }

    /** Where in your bag it is, or -1. */
    private int carried(Hack hack) {
        var bag = minecraft.player.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).getItem() instanceof QuickhackItem item && item.hack == hack) return i;
        return -1;
    }

    private int count(Hack hack) {
        var bag = minecraft.player.getInventory();
        int found = 0;
        for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).getItem() instanceof QuickhackItem item && item.hack == hack) found += bag.getItem(i).getCount();
        return found;
    }

    @Override
    protected void init() {
        left = (width - WIDE) / 2;
        top = (height - TALL) / 2;
        if (opened == 0) opened = Util.getMillis();
        for (int i = 0; i < Hack.MOST_SLOTS; i++) addRenderableWidget(new Slot(i));
        int[] places = new int[Hack.Group.values().length];
        for (Hack hack : Hack.values()) addRenderableWidget(new Chip(hack, places[hack.group.ordinal()]++));
        out = addRenderableWidget(new Out());
        if (shown == null) shown = body().chosen() == null ? Hack.OVERHEAT : body().chosen();
    }

    @Override
    public void tick() {
        if (deck() == null) onClose(); // someone took your deck out
        out.setVisible(body().chosen() != null);
    }

    private void refuse(Hack hack) {
        refused = hack;
        refusedAt = Util.getMillis();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HACK_FAIL.getHolder().orElseThrow(), 1, 0.35F));
    }

    private boolean refusing(Hack hack) { return refused == hack && Util.getMillis() - refusedAt < 400; }

    // ---- Drawing -----------------------------------------------------------------------------------------------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Tier deck = deck();
        if (deck == null) return;
        int own = 0xFF000000 | deck.colour;
        Neon.frame(g, Frame.PANEL, left, top, WIDE, TALL, Neon.GLASS, 0xFF2B3B55, 0x402EE6DA);
        Neon.box(g, left + 9, top + 8, 1.5F, 9, Neon.CYAN);
        Neon.light(g, left + 9.75F, top + 12.5F, 11, 0x502EE6DA);
        Neon.text(g, Type.TITLE, title, left + 14, top + 9, Neon.TEXT);
        Component facts = Component.translatable("gui.chromeneon.hacks.head", deck.numeral, inside().size(), Hack.slots(deck), body().ramLimit());
        Neon.text(g, Type.SMALL, facts, left + WIDE - 12 - Neon.width(Type.SMALL, facts), top + 10, own);
        Neon.fadeRight(g, left + 9, top + 20.5F, WIDE - 18, 0.5F, Neon.CYAN);
        // The lane the slots sit in, with a thin line that runs through all of them
        float x = left + slotX(0), wide = Hack.MOST_SLOTS * (SLOT + 4) - 4;
        Neon.box(g, x - 8, top + SLOTS_Y + SLOT / 2F - 0.25F, wide + 16, 0.5F, 0xFF24405A);
        Neon.box(g, left + 9, top + LIST_Y - 7, WIDE - 18, 0.5F, 0xFF1C2639);
        for (Hack.Group group : Hack.Group.values()) {
            int y = top + LIST_Y + group.ordinal() * ROW, colour = 0xFF000000 | group.colour;
            Neon.box(g, left + 9, y + 3, 1.25F, CHIP - 6, colour);
            Neon.text(g, Type.SMALL, group.title(), left + 13.5F, y + 6.5F, colour);
        }
        Neon.box(g, left + 1, top + NOTE_Y - 3, WIDE - 2, 0.5F, 0xFF24314A);
    }

    private static int slotX(int slot) { return (WIDE - (Hack.MOST_SLOTS * (SLOT + 4) - 4)) / 2 + slot * (SLOT + 4); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        pointed = null;
        super.extractRenderState(g);
        if (deck() != null) note(g, pointed == null ? shown : pointed);
    }

    /** What the quickhack under the mouse does, and what you can do with it. */
    private void note(GuiGraphicsExtractor g, Hack hack) {
        int x = left + 10, y = top + NOTE_Y + 3, colour = tint(hack);
        Neon.frame(g, Frame.CHIP, x, y + 1, 36, 36, 0xFF0E1420, Neon.fade(colour, 0.8F), Neon.fade(colour, 0.35F));
        Neon.shape(g, HackMarks.sign(hack), x + 5, y + 6, 26, 26, colour);
        Neon.text(g, Type.TITLE, hack.title(), x + 43, y, colour);
        Component facts = QuickhackItem.facts(hack);
        Neon.text(g, Type.SMALL, facts, left + WIDE - 12 - Neon.width(Type.SMALL, facts), y + 1.5F, Neon.DIM);
        var lines = Neon.split(Type.SMALL, hack.about(), WIDE - 66);
        for (int i = 0; i < Math.min(2, lines.size()); i++) Neon.text(g, lines.get(i), x + 43, y + 12.5F + i * 8, Neon.TEXT);
        boolean strong = hack.from <= deck().number(), slotted = inside().contains(hack);
        int have = count(hack);
        String what = slotted ? body().chosen() == hack ? "active" : "slotted" : !strong ? "deck" : have > 0 ? body().hacks().size() < Hack.slots(deck()) ? "slot" : "swap" : "make";
        Component line = Component.translatable("gui.chromeneon.hacks." + what, Tier.values()[hack.from - 1].numeral);
        Neon.text(g, Type.SMALL, line, x + 43, y + 31, slotted ? Neon.CYAN : !strong ? Neon.RED : have > 0 ? Neon.YELLOW : Neon.DIM);
    }

    // ---- Parts -------------------------------------------------------------------------------------------------------

    /** A place in your deck. Click to use what is in it, right click to take it out. */
    private class Slot extends Neon.Button {
        private final int place;

        Slot(int place) {
            super(left + slotX(place), top + SLOTS_Y, SLOT, SLOT, Component.empty());
            this.place = place;
        }

        private Hack hack() { return place < inside().size() ? inside().get(place) : null; }

        @Override
        void pressed() {
            Hack hack = hack();
            if (hack == null) return;
            shown = hack;
            int row = body().hacks().indexOf(hack);
            if (row < 0) refuse(hack);
            else {
                body().hack = row; // shown at once, the server hears about it too
                Network.deck(Network.PICK, row, 0);
            }
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            Hack hack = hack();
            int x = getX(), y = getY();
            boolean open = deck() != null && place < Hack.slots(deck()), on = hack != null && body().chosen() == hack;
            setMessage(hack == null ? Component.translatable(open ? "gui.chromeneon.hacks.empty" : "gui.chromeneon.hacks.closed") : hack.title());
            if (isHovered() && hack != null) pointed = hack;
            if (hack == null) {
                Neon.frame(g, Frame.CHIP, x, y, SLOT, SLOT, open ? 0xFF10182A : 0xFF0B0F19, open ? Neon.mix(0xFF2F4463, Neon.CYAN, lit * 0.6F) : 0xFF1B2436, 0);
                if (open) {
                    Neon.box(g, x + SLOT / 2F - 3.5F, y + SLOT / 2F - 0.4F, 7, 0.8F, 0xFF3C5273);
                    Neon.box(g, x + SLOT / 2F - 0.4F, y + SLOT / 2F - 3.5F, 0.8F, 7, 0xFF3C5273);
                } else {
                    Neon.shape(g, Shape.ICON_LOCK, x + 7.5F, y + 3.5F, 11, 11, 0xFF35425C);
                    for (Tier tier : Tier.values()) if (Hack.slots(tier) > place) {
                        Neon.centred(g, Type.SMALL, Component.literal(tier.numeral), x + SLOT / 2F, y + 15.5F, 0xFF46526A);
                        break;
                    }
                }
                if (isHighlighted()) Neon.tip(g, getMessage());
                return;
            }
            int colour = open ? tint(hack) : Neon.FAINT;
            boolean no = refusing(hack);
            Neon.frame(g, Frame.CHIP, x, y, SLOT, SLOT, on ? Neon.mix(0xFF10182A, colour, 0.28F) : Neon.mix(0xFF10182A, colour, 0.08F + 0.12F * lit), no ? Neon.RED : on ? colour : Neon.fade(colour, 0.45F + 0.4F * lit), on ? Neon.fade(colour, 0.6F * Neon.pulse(0.6F)) : 0);
            Neon.shape(g, HackMarks.sign(hack), x + 4, y + 3, 18, 18, on ? Neon.mix(colour, 0xFFFFFFFF, 0.35F) : colour);
            for (int i = 0; i < Math.min(12, hack.ram); i++) Neon.box(g, x + SLOT / 2F - hack.ram + i * 2 + 0.25F, y + SLOT - 3.5F, 1.4F, 1.4F, colour); // its price in RAM
        }
    }

    /** One quickhack in the list of all of them. */
    private class Chip extends Neon.Button {
        private final Hack hack;

        Chip(Hack hack, int place) {
            super(left + LIST_X + place * STEP, top + LIST_Y + hack.group.ordinal() * ROW, CHIP, CHIP, hack.title());
            this.hack = hack;
        }

        @Override
        void pressed() {
            shown = hack;
            int slotted = body().hacks().indexOf(hack), bag = carried(hack);
            if (slotted >= 0) {
                body().hack = slotted;
                Network.deck(Network.PICK, slotted, 0);
            } else if (bag < 0 || hack.from > deck().number() || inside().contains(hack)) refuse(hack);
            else { // into the first free place, or in place of the active one
                int free = inside().size() < Hack.slots(deck()) ? inside().size() : Math.max(0, inside().indexOf(body().chosen()));
                Network.deck(Network.SLOT_IN, bag, free);
            }
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            if (isHovered()) pointed = hack;
            int x = getX(), y = getY(), have = count(hack), colour = tint(hack);
            boolean slotted = inside().contains(hack), strong = deck() != null && hack.from <= deck().number(), mine = slotted || have > 0;
            float bright = slotted ? 1 : have > 0 ? 0.9F : strong ? 0.38F : 0.2F;
            Neon.frame(g, Frame.CHIP, x, y, CHIP, CHIP, Neon.mix(0xFF0E1420, colour, slotted ? 0.24F : (have > 0 ? 0.08F : 0) + 0.1F * lit), refusing(hack) ? Neon.RED : mine ? Neon.fade(colour, slotted ? 1 : 0.6F + 0.4F * lit) : Neon.mix(0xFF1E283C, 0xFF52637F, lit), slotted ? Neon.fade(colour, 0.22F) : 0);
            Neon.shape(g, HackMarks.sign(hack), x + 3, y + 3, 14, 14, Neon.fade(colour, Math.min(1, bright + 0.3F * lit)));
            if (!strong) Neon.shape(g, Shape.ICON_LOCK, x + CHIP - 8, y + CHIP - 8.5F, 7, 7, 0xFF8593AC);
            else if (have > 0) {
                Component number = Component.literal(String.valueOf(have));
                float wide = Neon.width(Type.SMALL, number);
                Neon.frame(g, Frame.SLOT, x + CHIP - wide - 2.5F, y + CHIP - 7.5F, wide + 3, 8, 0xF00B0F19, 0, 0);
                Neon.text(g, Type.SMALL, number, x + CHIP - wide - 1, y + CHIP - 6.5F, Neon.YELLOW);
            }
            if (shown == hack && !slotted) Neon.box(g, x + 4, y + CHIP + 1, CHIP - 8, 0.75F, Neon.fade(colour, 0.8F));
        }
    }

    /** Takes the active quickhack out of the deck. */
    private class Out extends Neon.Button {
        Out() { super(left + WIDE - 66, top + TALL - 20, 57, 14, Component.translatable("gui.chromeneon.hacks.out")); }

        @Override void pressed() { takeOut(body().chosen()); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            Neon.frame(g, Frame.CHIP, getX(), getY(), width, height, Neon.mix(0xFF1B2438, 0xFF4A1826, lit), Neon.mix(0xFF4A5B7C, Neon.RED, lit), Neon.fade(0x60FF4D5E, lit));
            Neon.centred(g, Type.SMALL, getMessage(), getX() + width / 2F, getY() + 3.5F, Neon.TEXT);
        }
    }

    private void takeOut(Hack hack) {
        int place = hack == null ? -1 : inside().indexOf(hack);
        if (place >= 0) Network.deck(Network.SLOT_OUT, place, 0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
        if (click.button() == InputConstants.MOUSE_BUTTON_RIGHT) for (var part : children()) if (part instanceof Slot slot && slot.isMouseOver(click.x(), click.y()) && slot.hack() != null) {
            takeOut(slot.hack());
            return true;
        }
        return super.mouseClicked(click, twice);
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        if (CyberHud.HACKS.matches(key) || minecraft.options.keyInventory.matches(key)) {
            onClose();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override public boolean isPauseScreen() { return false; }
}
