package com.chromeneon.client.screen;

import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;

/** The mod's settings: open it with its key, or from the Mods list. Changes are saved straight away. */
public class SettingsScreen extends Screen {
    private static final int WIDE = 268, TALL = 202, ROW = 34;
    private final Screen back;
    private int left, top;

    public SettingsScreen(Screen back) {
        super(Component.translatable("settings.chromeneon.title"));
        this.back = back;
    }

    private static Component name(String key) { return Component.translatable("settings.chromeneon." + key); }

    @Override
    protected void init() {
        left = (width - WIDE) / 2;
        top = (height - TALL) / 2;
        addRenderableWidget(new Switch(0, "reduce_flashing", ClientConfig.REDUCE_FLASHING));
        addRenderableWidget(new Switch(1, "screen_effects", ClientConfig.SCREEN_EFFECTS));
        addRenderableWidget(new Switch(3, "damage_counter", ClientConfig.DAMAGE_COUNTER));
        for (Effects level : Effects.values()) addRenderableWidget(new Level(level));
        addRenderableWidget(new Done());
    }

    private int rowY(int row) { return top + 25 + row * ROW; }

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
        about(g, 2, "effects");
    }

    /** A setting's name with a short explanation under it. */
    private void about(GuiGraphicsExtractor g, int row, String key) {
        int y = rowY(row);
        Neon.text(g, Type.BODY, name(key), left + 14, y + 4, Neon.TEXT);
        List<FormattedCharSequence> lines = Neon.split(Type.SMALL, name(key + ".about"), key.equals("effects") ? 112 : 180);
        for (int i = 0; i < Math.min(key.equals("effects") ? 3 : 2, lines.size()); i++) Neon.text(g, lines.get(i), left + 14, y + 14 + i * 7.5F, Neon.DIM);
        if (row > 0) Neon.box(g, left + 9, y - 0.5F, WIDE - 18, 0.5F, 0xFF1C2639);
    }

    /** An on and off switch with a knob that slides. */
    private class Switch extends Neon.Button {
        private final int row;
        private final String key;
        private final BooleanValue setting;
        private float slide;

        Switch(int row, String key, BooleanValue setting) {
            super(left + 6, rowY(row) + 1, WIDE - 12, ROW - 3, name(key));
            this.row = row;
            this.key = key;
            this.setting = setting;
            slide = setting.get() ? 1 : 0;
            describe();
        }

        private void describe() { setMessage(CommonComponents.optionStatus(name(key), setting.get())); }

        @Override
        void pressed() {
            save(() -> setting.set(!setting.get()));
            describe();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            slide = Neon.ease(slide, setting.get() ? 1 : 0, 20, 1 / 60F);
            Neon.fadeRight(g, getX(), getY(), width, height, Neon.fade(0xFF9DB4D8, 0.12F * lit));
            about(g, row, key);
            float x = left + WIDE - 46, y = getY() + height / 2F - 7;
            Neon.frame(g, Frame.CHIP, x, y, 32, 14, Neon.mix(0xFF1A2234, 0xFF14585A, slide), Neon.mix(Neon.mix(0xFF3A4966, 0xFF8193B4, lit), Neon.CYAN, slide), Neon.fade(0x602EE6DA, slide));
            Neon.frame(g, Frame.CHIP, x + 2 + 16 * slide, y + 2, 12, 10, Neon.mix(0xFF7584A2, 0xFFE8FFFD, slide), 0, 0);
        }
    }

    /** One of the three choices for effect detail, side by side. */
    private class Level extends Neon.Button {
        private final Effects level;

        Level(Effects level) {
            super(left + WIDE - 134 + level.ordinal() * 41, rowY(2) + 8, 39, 17, name("effects." + level.name().toLowerCase(Locale.ROOT)));
            this.level = level;
        }

        @Override void pressed() { save(() -> ClientConfig.EFFECTS.set(level)); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            boolean on = ClientConfig.EFFECTS.get() == level;
            light(on || isHighlighted());
            Neon.frame(g, Frame.CHIP, getX(), getY(), width, height, Neon.mix(0xFF141B2A, on ? 0xFF14484C : 0xFF222D45, lit), on ? Neon.CYAN : Neon.mix(0xFF2B3853, 0xFF6A7C9C, lit), on ? 0x502EE6DA : 0);
            Neon.centred(g, Type.SMALL, getMessage(), getX() + width / 2F, getY() + 5, on ? Neon.TEXT : Neon.mix(Neon.DIM, Neon.TEXT, lit));
        }
    }

    private class Done extends Neon.Button {
        Done() { super(left + WIDE / 2 - 45, top + TALL - 27, 90, 18, CommonComponents.GUI_DONE); }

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
