package com.chromeneon.client.screen;

import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Corner;
import com.chromeneon.config.ClientConfig.Effects;
import com.chromeneon.config.WorldConfig;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;

/** The mod's settings: open it with its key, or from the Mods list. Changes are saved straight away. */
public class SettingsScreen extends Screen {
    private static final int WIDE = 268, TALL = 218, ROW = 34, ROWS = 47;
    private enum Tab { EFFECTS, DISPLAY, WORLD }

    private static Tab tab = Tab.EFFECTS;
    private final Screen back;
    private int left, top;

    public SettingsScreen(Screen back) {
        super(Component.translatable("settings.chromeneon.title"));
        this.back = back;
    }

    private static Component name(String key) { return Component.translatable("settings.chromeneon." + key); }

    /** The settings of a world can only be changed by the player it runs for. */
    private boolean mine() { return WorldConfig.ready() && minecraft.hasSingleplayerServer(); }

    @Override
    protected void init() {
        left = (width - WIDE) / 2;
        top = (height - TALL) / 2;
        for (Tab one : Tab.values()) addRenderableWidget(new Pick(left + 9 + one.ordinal() * 84, top + 25, 82, 16, name("tab." + one.name().toLowerCase(Locale.ROOT)), () -> tab == one, () -> {
            tab = one;
            rebuildWidgets();
        }));
        switch (tab) {
            case EFFECTS -> {
                addRenderableWidget(new Switch(0, "reduce_flashing", ClientConfig.REDUCE_FLASHING));
                addRenderableWidget(new Switch(1, "screen_effects", ClientConfig.SCREEN_EFFECTS));
                choices(2, "effects", Effects.values(), ClientConfig.EFFECTS::get, level -> save(() -> ClientConfig.EFFECTS.set(level)), true);
                addRenderableWidget(new Switch(3, "damage_counter", ClientConfig.DAMAGE_COUNTER));
            }
            case DISPLAY -> {
                addRenderableWidget(new Switch(0, "hud", ClientConfig.HUD));
                for (Corner corner : Corner.values()) addRenderableWidget(new Place(corner));
                Pick less = new Pick(left + WIDE - 104, rowY(2) + 8, 18, 17, Component.literal("-"), () -> false, () -> resize(-10)), more = new Pick(left + WIDE - 32, rowY(2) + 8, 18, 17, Component.literal("+"), () -> false, () -> resize(10));
                addRenderableWidget(less);
                addRenderableWidget(more);
                addRenderableWidget(new Switch(3, "hud_keys", ClientConfig.HUD_KEYS));
            }
            case WORLD -> {
                choices(0, "enemies", WorldConfig.Enemies.values(), WorldConfig::enemies, WorldConfig::set, mine());
                choices(1, "nights", WorldConfig.Nights.values(), WorldConfig::nights, WorldConfig::set, mine());
                Switch hurts = new Switch(2, "psychosis_hurts", WorldConfig::psychosisHurts, WorldConfig::setPsychosisHurts);
                hurts.active = mine();
                addRenderableWidget(hurts);
            }
        }
        addRenderableWidget(new Done());
    }

    private static void resize(int by) { save(() -> ClientConfig.HUD_SIZE.set(Math.clamp(ClientConfig.HUD_SIZE.get() + by, 60, 160))); }

    /** Three buttons side by side, one of them on. */
    private <E extends Enum<E>> void choices(int row, String key, E[] all, Supplier<E> now, Consumer<E> set, boolean allowed) {
        for (E one : all) {
            Pick pick = new Pick(left + WIDE - 134 + one.ordinal() * 41, rowY(row) + 8, 39, 17, name(key + "." + one.name().toLowerCase(Locale.ROOT)), () -> now.get() == one, () -> set.accept(one));
            pick.active = allowed;
            addRenderableWidget(pick);
        }
    }

    private int rowY(int row) { return top + ROWS + row * ROW; }

    private static void save(Runnable change) {
        change.run();
        ClientConfig.SPEC.save();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Neon.frame(g, Frame.PANEL, left, top, WIDE, TALL, Neon.GLASS, 0xFF2B3B55, 0x382EE6DA);
        Neon.box(g, left + 9, top + 8, 1.5F, 9, Neon.CYAN);
        Neon.light(g, left + 9.75F, top + 12.5F, 11, 0x502EE6DA);
        Neon.text(g, Type.TITLE, title, left + 14, top + 9, Neon.TEXT);
        Neon.fadeRight(g, left + 9, top + 20.5F, WIDE - 18, 0.5F, Neon.CYAN);
        switch (tab) {
            case EFFECTS -> about(g, 2, "effects", 112);
            case DISPLAY -> {
                about(g, 1, "hud_corner", 112);
                about(g, 2, "hud_size", 140);
                Neon.centred(g, Type.BODY, Component.literal(ClientConfig.HUD_SIZE.get() + "%"), left + WIDE - 59, rowY(2) + 12.5F, Neon.TEXT);
            }
            case WORLD -> {
                about(g, 0, "enemies", 112);
                about(g, 1, "nights", 112);
                Component whose = name(!WorldConfig.ready() ? "world.none" : mine() ? "world.mine" : "world.theirs");
                List<FormattedCharSequence> lines = Neon.split(Type.SMALL, whose, WIDE - 30);
                Neon.box(g, left + 9, rowY(3) - 0.5F, WIDE - 18, 0.5F, 0xFF1C2639);
                for (int i = 0; i < Math.min(3, lines.size()); i++) Neon.text(g, lines.get(i), left + 14, rowY(3) + 6 + i * 7.5F, mine() ? Neon.DIM : 0xFFFFA23A);
            }
        }
    }

    /** A setting's name with a short explanation under it. */
    private void about(GuiGraphicsExtractor g, int row, String key, int wide) {
        int y = rowY(row);
        Neon.text(g, Type.BODY, name(key), left + 14, y + 4, Neon.TEXT);
        List<FormattedCharSequence> lines = Neon.split(Type.SMALL, name(key + ".about"), wide);
        for (int i = 0; i < Math.min(wide < 120 ? 3 : 2, lines.size()); i++) Neon.text(g, lines.get(i), left + 14, y + 14 + i * 7.5F, Neon.DIM);
        if (row > 0) Neon.box(g, left + 9, y - 0.5F, WIDE - 18, 0.5F, 0xFF1C2639);
    }

    /** An on and off switch with a knob that slides. */
    private class Switch extends Neon.Button {
        private final int row;
        private final String key;
        private final BooleanSupplier now;
        private final Consumer<Boolean> set;
        private float slide;

        Switch(int row, String key, BooleanValue setting) { this(row, key, setting::get, on -> save(() -> setting.set(on))); }

        Switch(int row, String key, BooleanSupplier now, Consumer<Boolean> set) {
            super(left + 6, rowY(row) + 1, WIDE - 12, ROW - 3, name(key));
            this.row = row;
            this.key = key;
            this.now = now;
            this.set = set;
            slide = now.getAsBoolean() ? 1 : 0;
            describe();
        }

        private void describe() { setMessage(CommonComponents.optionStatus(name(key), now.getAsBoolean())); }

        @Override
        void pressed() {
            set.accept(!now.getAsBoolean());
            describe();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(active && isHighlighted());
            slide = Neon.ease(slide, now.getAsBoolean() ? 1 : 0, 20, 1 / 60F);
            Neon.fadeRight(g, getX(), getY(), width, height, Neon.fade(0xFF9DB4D8, 0.12F * lit));
            about(g, row, key, 180);
            float x = left + WIDE - 46, y = getY() + height / 2F - 7;
            Neon.frame(g, Frame.CHIP, x, y, 32, 14, Neon.mix(0xFF1A2234, 0xFF14585A, slide), Neon.mix(Neon.mix(0xFF3A4966, 0xFF8193B4, lit), Neon.CYAN, slide), Neon.fade(0x602EE6DA, slide));
            Neon.frame(g, Frame.CHIP, x + 2 + 16 * slide, y + 2, 12, 10, Neon.mix(0xFF7584A2, 0xFFE8FFFD, slide), 0, 0);
            if (!active) Neon.box(g, x - 1, y - 1, 34, 16, 0x900B0F19);
        }
    }

    /** A small button that can be the one that's on. */
    private class Pick extends Neon.Button {
        private final BooleanSupplier on;
        private final Runnable press;

        Pick(int x, int y, int wide, int tall, Component text, BooleanSupplier on, Runnable press) {
            super(x, y, wide, tall, text);
            this.on = on;
            this.press = press;
        }

        @Override void pressed() { press.run(); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            boolean now = on.getAsBoolean();
            light(now || active && isHighlighted());
            Neon.frame(g, Frame.CHIP, getX(), getY(), width, height, Neon.mix(0xFF141B2A, now ? 0xFF14484C : 0xFF222D45, lit), now ? Neon.CYAN : Neon.mix(0xFF2B3853, 0xFF6A7C9C, lit), now ? 0x502EE6DA : 0);
            Neon.centred(g, Type.SMALL, getMessage(), getX() + width / 2F, getY() + height / 2F - 3.5F, Neon.fade(now ? Neon.TEXT : Neon.mix(Neon.DIM, Neon.TEXT, lit), active ? 1 : 0.5F));
        }
    }

    /** A tiny screen with the implant display drawn in one of its corners. */
    private class Place extends Neon.Button {
        private final Corner corner;

        Place(Corner corner) {
            super(left + WIDE - 134 + corner.ordinal() * 31, rowY(1) + 7, 28, 19, name("hud_corner." + corner.name().toLowerCase(Locale.ROOT)));
            this.corner = corner;
        }

        @Override void pressed() { save(() -> ClientConfig.HUD_CORNER.set(corner)); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            boolean now = ClientConfig.HUD_CORNER.get() == corner;
            light(now || isHighlighted());
            Neon.frame(g, Frame.CHIP, getX(), getY(), width, height, now ? 0xFF14383C : 0xFF141B2A, now ? Neon.CYAN : Neon.mix(0xFF2B3853, 0xFF6A7C9C, lit), now ? 0x502EE6DA : 0);
            float x = corner.right() ? getX() + width - 14 : getX() + 4, y = corner.top() ? getY() + 4 : getY() + height - 9;
            int colour = now ? 0xFFE8FFFD : Neon.mix(0xFF50607F, 0xFFA9BAD8, lit);
            for (int i = 0; i < 3; i++) Neon.box(g, x + i * 3.5F, corner.top() ? y + 2 : y, 2.75F, 2.75F, colour);
            Neon.box(g, x, corner.top() ? y : y + 4, 10, 1, now ? Neon.CYAN : colour);
        }
    }

    private class Done extends Neon.Button {
        Done() { super(left + WIDE / 2 - 45, top + TALL - 25, 90, 18, CommonComponents.GUI_DONE); }

        @Override void pressed() { onClose(); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            Neon.frame(g, Frame.CHIP, getX(), getY(), width, height, Neon.mix(0xFF1B2438, 0xFF14585A, lit), Neon.mix(0xFF4A5B7C, Neon.CYAN, lit), Neon.fade(0x602EE6DA, lit));
            Neon.centred(g, Type.TITLE, getMessage(), getX() + width / 2F, getY() + 5, Neon.TEXT);
        }
    }

    @Override public void onClose() { minecraft.gui.setScreen(back); }
    @Override public boolean isPauseScreen() { return true; }
}
