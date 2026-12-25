package com.chromeneon.client.screen;

import com.chromeneon.config.ClientConfig;
import com.chromeneon.config.ClientConfig.Effects;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** The mod's settings: open it with its key, or from the Mods list. Changes are saved straight away. */
public class SettingsScreen extends Screen {
    private final Screen back;

    public SettingsScreen(Screen back) {
        super(Component.translatable("settings.chromeneon.title"));
        this.back = back;
    }

    @Override
    protected void init() {
        int x = width / 2 - 110, y = height / 2 - 46;
        toggle(x, y, "reduce_flashing", ClientConfig.REDUCE_FLASHING);
        addRenderableWidget(CycleButton.builder((Effects e) -> Component.translatable("settings.chromeneon.effects." + e.name().toLowerCase(Locale.ROOT)), ClientConfig.EFFECTS.get())
                .withValues(Effects.values()).withTooltip(e -> about("effects"))
                .create(x, y + 24, 220, 20, Component.translatable("settings.chromeneon.effects"), (button, value) -> save(() -> ClientConfig.EFFECTS.set(value))));
        toggle(x, y + 48, "screen_effects", ClientConfig.SCREEN_EFFECTS);
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(width / 2 - 75, y + 84, 150, 20).build());
    }

    private void toggle(int x, int y, String key, net.minecraftforge.common.ForgeConfigSpec.BooleanValue setting) {
        addRenderableWidget(CycleButton.onOffBuilder(setting.get()).withTooltip(on -> about(key))
                .create(x, y, 220, 20, Component.translatable("settings.chromeneon." + key), (button, value) -> save(() -> setting.set(value))));
    }

    private static Tooltip about(String key) { return Tooltip.create(Component.translatable("settings.chromeneon." + key + ".about")); }

    private static void save(Runnable change) {
        change.run();
        ClientConfig.SPEC.save();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        g.centeredText(font, title, width / 2, height / 2 - 72, 0xFF18F0E0);
    }

    @Override public void onClose() { minecraft.gui.setScreen(back); }
    @Override public boolean isPauseScreen() { return true; }
}
