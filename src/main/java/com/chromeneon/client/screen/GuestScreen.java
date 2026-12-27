package com.chromeneon.client.screen;

import com.chromeneon.client.GuestHud;
import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Guest;
import com.chromeneon.cyberware.Guest.Power;
import com.chromeneon.network.Network;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** Ashwing's menu: her on the left with how well she knows you, everything she can do on the right. A click uses it, a right click puts it on the quick key. */
public class GuestScreen extends Screen {
    private static final int WIDE = 312, TALL = 206, SIDE = 92, ROW = 19, LIST_Y = 25, NOTE_Y = 163;
    private int left, top;
    private Power pointed;

    public GuestScreen() { super(Component.translatable("gui.chromeneon.guest.title")); }

    private static Guest guest() { return Cyberware.shown.guest; }

    @Override
    protected void init() {
        left = (width - WIDE) / 2;
        top = (height - TALL) / 2;
        for (Power power : Power.values()) addRenderableWidget(new Row(power));
        addRenderableWidget(new Out());
    }

    @Override public void tick() { if (!guest().carried) onClose(); }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Guest guest = guest();
        Neon.frame(g, Frame.PANEL, left, top, WIDE, TALL, Neon.GLASS, 0xFF55452E, 0x40FFB04A);
        Neon.box(g, left + 9, top + 8, 1.5F, 9, GuestHud.AMBER);
        Neon.text(g, Type.TITLE, title, left + 14, top + 9, Neon.TEXT);
        Component facts = Component.translatable("gui.chromeneon.guest.facts", Guest.STRAIN);
        Neon.text(g, Type.SMALL, facts, left + WIDE - 12 - Neon.width(Type.SMALL, facts), top + 10, Neon.DIM);
        Neon.fadeRight(g, left + 9, top + 20.5F, WIDE - 18, 0.5F, GuestHud.AMBER);
        // Her
        float middle = left + 9 + SIDE / 2F, y = top + 66, sway = Mth.sin(Neon.seconds() * 1.3F) * 2;
        Neon.light(g, middle, y, 46, 0x48FFB04A);
        Neon.light(g, middle, y, 22, 0x40FFE0A0);
        Neon.shape(g, Shape.ICON_GUEST, middle - 34, y - 34 + sway, 68, 68, 0xFFFFD28A);
        int level = guest.level();
        Component known = Component.translatable("gui.chromeneon.guest.level." + level);
        Neon.centred(g, Type.BODY, known, middle, top + 111, GuestHud.AMBER);
        for (int i = 0; i < Guest.MOST; i++) {
            float x = middle - 35 + i * 14.5F, part = i + 1 < level ? 1 : i + 1 == level && level < Guest.MOST ? guest.part() : level == Guest.MOST ? 1 : 0;
            Neon.box(g, x, top + 124, 12, 2.5F, 0xFF241E18);
            Neon.box(g, x, top + 124, 12 * part, 2.5F, GuestHud.AMBER);
        }
        Neon.box(g, left + 9 + SIDE + 6, top + LIST_Y + 2, 0.5F, NOTE_Y - LIST_Y - 10, 0xFF2E281F);
        Neon.box(g, left + 1, top + NOTE_Y - 3, WIDE - 2, 0.5F, 0xFF3A3122);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        pointed = null;
        super.extractRenderState(g);
        Power power = pointed == null ? guest().chosen() : pointed;
        int x = left + 12, y = top + NOTE_Y + 4;
        Neon.text(g, Type.TITLE, power.title(), x, y, GuestHud.AMBER);
        Component facts = Component.translatable("gui.chromeneon.guest.price", power.price, power.rest / 20);
        Neon.text(g, Type.SMALL, facts, left + WIDE - 12 - Neon.width(Type.SMALL, facts), y + 1.5F, Neon.DIM);
        var lines = Neon.split(Type.SMALL, power.about(), WIDE - 26);
        for (int i = 0; i < Math.min(3, lines.size()); i++) Neon.text(g, lines.get(i), x, y + 11.5F + i * 8, Neon.TEXT);
    }

    private void call(Power power) {
        Network.guest(Network.CALL, power.ordinal());
        guest().chosen = power.ordinal();
        if (guest().ready(power)) onClose();
    }

    /** One thing she can do. */
    private class Row extends Neon.Button {
        private final Power power;
        private long refusedAt = -1000;

        Row(Power power) {
            super(left + 9 + SIDE + 12, top + LIST_Y + power.ordinal() * ROW, WIDE - SIDE - 30, ROW - 2, power.title());
            this.power = power;
        }

        @Override
        void pressed() {
            if (!guest().ready(power)) refusedAt = Util.getMillis();
            call(power);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            if (isHovered()) pointed = power;
            Guest guest = guest();
            boolean knows = guest.knows(power), running = guest.left(power) > 0, chosen = guest.chosen() == power;
            float x = getX(), y = getY(), rest = guest.rest(power) / (float) (power.rest + power.time);
            int colour = !knows ? 0xFF5A5346 : running ? 0xFFFFF0C8 : rest > 0 ? 0xFFA8895A : GuestHud.AMBER;
            Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.mix(0xFF100E10, 0xFF4A3414, (chosen ? 0.4F : 0) + 0.5F * lit), Util.getMillis() - refusedAt < 400 ? Neon.RED : Neon.fade(colour, chosen ? 1 : 0.4F + 0.5F * lit), chosen ? 0x38FFB04A : 0);
            if (knows && rest > 0) Neon.box(g, x + 2, y + height - 1.75F, (width - 4) * (1 - rest), 0.75F, colour);
            Neon.shape(g, knows ? GuestHud.sign(power) : Shape.ICON_LOCK, x + 5, y + 2, 13, 13, colour);
            Neon.text(g, Type.BODY, power.title(), x + 23, y + 4.5F, knows ? Neon.TEXT : Neon.FAINT);
            Component end = !knows ? Component.translatable("gui.chromeneon.guest.locked", Component.translatable("gui.chromeneon.guest.level." + power.from)) : running ? Component.translatable("gui.chromeneon.guest.left", (guest.left(power) + 19) / 20)
                    : rest > 0 ? Component.translatable("gui.chromeneon.guest.rest", (guest.rest(power) + 19) / 20) : Component.literal(String.valueOf(power.ordinal() + 1));
            Neon.text(g, Type.SMALL, end, x + width - 6 - Neon.width(Type.SMALL, end), y + 5.5F, knows && rest == 0 && !running ? Neon.DIM : colour);
        }
    }

    /** Takes the shard out again. */
    private class Out extends Neon.Button {
        Out() { super(left + 9 + SIDE / 2 - 38, top + 138, 76, 15, Component.translatable("gui.chromeneon.guest.out")); }

        @Override
        void pressed() {
            Network.guest(Network.UNPLUG, 0);
            onClose();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            Neon.frame(g, Frame.CHIP, getX(), getY(), width, height, Neon.mix(0xFF1B2438, 0xFF4A1826, lit), Neon.mix(0xFF4A5B7C, Neon.RED, lit), Neon.fade(0x60FF4D5E, lit));
            Neon.centred(g, Type.SMALL, getMessage(), getX() + width / 2F, getY() + 4, Neon.TEXT);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
        if (click.button() == InputConstants.MOUSE_BUTTON_RIGHT) for (var part : children()) if (part instanceof Row row && row.isMouseOver(click.x(), click.y())) {
            guest().chosen = row.power.ordinal();
            Network.guest(Network.CHOOSE, row.power.ordinal());
            return true;
        }
        return super.mouseClicked(click, twice);
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        int number = key.key() - InputConstants.KEY_1;
        if (number >= 0 && number < Power.values().length) {
            call(Power.values()[number]);
            return true;
        }
        if (GuestHud.MENU.matches(key) || minecraft.options.keyInventory.matches(key)) {
            onClose();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override public boolean isPauseScreen() { return false; }
}
