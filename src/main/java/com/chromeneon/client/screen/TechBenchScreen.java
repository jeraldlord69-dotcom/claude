package com.chromeneon.client.screen;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.menu.TechBenchMenu;
import com.chromeneon.recipe.StationRecipe;
import com.chromeneon.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The Tech Bench screen: blueprints on the left, price and result on the right, your inventory below. */
public class TechBenchScreen extends AbstractContainerScreen<TechBenchMenu> {
    private static final Identifier BACKGROUND = ChromeNeon.id("textures/gui/tech_bench.png");
    private static final int ROWS = 5, ROW_HEIGHT = 20, LIST_X = 10, LIST_Y = 23, LIST_WIDTH = 112;
    private static final int COST_X = 136, COST_Y = 62;

    /** The pages, with the item shown on each tab. */
    private static final String[] TABS = {"implants", "gear", "recycle"};
    private static String tab = TABS[0]; // remembered until you close the game

    private final List<Integer> shown = new ArrayList<>(); // which blueprints are on this page
    private int selected; // a place in the full list, not on the page
    private int scroll;
    private Neon.Button make;

    public TechBenchScreen(TechBenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, TechBenchMenu.WIDTH, TechBenchMenu.HEIGHT);
        titleLabelX = 10;
        titleLabelY = 8;
        inventoryLabelX = TechBenchMenu.INVENTORY_X;
        inventoryLabelY = TechBenchMenu.INVENTORY_Y - 10;
    }

    private StationRecipe blueprint() {
        return selected < menu.blueprints.size() ? menu.blueprints.get(selected) : null;
    }

    private boolean canPay(StationRecipe recipe) {
        return minecraft.player.hasInfiniteMaterials() || recipe.costs().stream().allMatch(cost -> menu.carried(cost) >= cost.count());
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < TABS.length; i++) addRenderableWidget(new Tab(i));
        open(tab);
        for (int i = 0; i < ROWS; i++) addRenderableWidget(new Row(i));
        make = addRenderableWidget(new MakeButton());
        containerTick();
    }

    private void open(String page) {
        tab = page;
        shown.clear();
        for (int i = 0; i < menu.blueprints.size(); i++) if (menu.blueprints.get(i).tab().equals(page)) shown.add(i);
        scroll = 0;
        if (!shown.contains(selected)) selected = shown.isEmpty() ? 0 : best();
    }

    /** Starts on the first thing you can pay for. */
    private int best() {
        for (int i : shown) if (canPay(menu.blueprints.get(i))) return i;
        return shown.getFirst();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        StationRecipe recipe = blueprint();
        ItemStack there = menu.slots.getFirst().getItem();
        boolean room = recipe != null && (there.isEmpty() || there.is(recipe.result().item())
                && there.getCount() + recipe.result().count() <= there.getMaxStackSize());
        make.active = recipe != null && !menu.isWorking() && room && canPay(recipe);
        make.setMessage(Component.translatable(menu.isWorking() ? "gui.chromeneon.tech_bench.working"
                : !room ? "gui.chromeneon.tech_bench.full" : "gui.chromeneon.tech_bench.make"));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double amount) {
        int hidden = shown.size() - ROWS;
        if (hidden > 0 && x < leftPos + LIST_X + LIST_WIDTH + 6) {
            scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, hidden);
            return true;
        }
        return super.mouseScrolled(x, y, sideways, amount);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        // The picture is stored at double size so it stays sharp on big screens
        g.blit(GuiPipeline.TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth * 2, imageHeight * 2, 512, 512);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        g.text(font, title, titleLabelX, titleLabelY, Neon.CYAN, false);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, Neon.DIM, false);
        int hidden = shown.size() - ROWS;
        if (hidden > 0) {
            int track = ROWS * ROW_HEIGHT, thumb = Math.max(12, track * ROWS / shown.size());
            g.fill(LIST_X + LIST_WIDTH + 1, LIST_Y + (track - thumb) * scroll / hidden, LIST_X + LIST_WIDTH + 3, LIST_Y + (track - thumb) * scroll / hidden + thumb, Neon.CYAN);
        }
        StationRecipe recipe = blueprint();
        if (recipe == null) return;
        ItemStack result = recipe.result().create();
        int mouseX = g.mouseX() - leftPos, mouseY = g.mouseY() - topPos;

        g.pose().pushMatrix();
        g.pose().translate(137, 25);
        g.pose().scale(2);
        g.item(result, 0, 0);
        g.pose().popMatrix();
        if (inside(mouseX, mouseY, 136, 24, 34, 34)) g.setTooltipForNextFrame(font, result, g.mouseX(), g.mouseY());
        var name = font.split(result.getHoverName(), 72);
        for (int i = 0; i < Math.min(2, name.size()); i++) g.text(font, name.get(i), 176, 26 + i * 10, colour(result), false);
        g.text(font, Component.translatable("gui.chromeneon.tech_bench.makes", recipe.result().count(), String.format("%.0f", recipe.ticks() / 20F)),
                176, 28 + Math.min(2, name.size()) * 10, Neon.YELLOW, false);

        for (int i = 0; i < recipe.costs().size(); i++) {
            var cost = recipe.costs().get(i);
            // Five or six ingredients need three smaller columns
            int columns = recipe.costs().size() > 4 ? 3 : 2, step = columns == 3 ? 37 : 56, wide = step - 2;
            int x = COST_X + i % columns * step, y = COST_Y + i / columns * 19, have = menu.carried(cost);
            var options = cost.ingredient().items().toList();
            if (options.isEmpty()) continue;
            ItemStack shown = new ItemStack(options.get((int) (Util.getMillis() / 1200 % options.size())));
            boolean enough = have >= cost.count() || minecraft.player.hasInfiniteMaterials();
            g.fill(x, y, x + wide, y + 18, enough ? 0x3018F0E0 : 0x30FF4058);
            g.fill(x, y, x + 1, y + 18, enough ? Neon.CYAN : Neon.RED);
            g.item(shown, x + 2, y + 1);
            Neon.label(g, columns == 3 ? String.valueOf(cost.count()) : Math.min(have, 999) + "/" + cost.count(), x + (columns == 3 ? 18 : 21), y + 5, columns == 3 ? 17 : 33, enough ? Neon.TEXT : Neon.RED);
            if (inside(mouseX, mouseY, x, y, wide, 18)) g.setComponentTooltipForNextFrame(font, List.of(shown.getHoverName(), Component.translatable("gui.chromeneon.tech_bench.have", have, cost.count()).withColor(enough ? 0x18F0E0 : 0xFF4058)), g.mouseX(), g.mouseY());
        }
    }

    /** Implants show their tier's colour. */
    private static int colour(ItemStack stack) {
        return stack.getItem() instanceof ImplantItem implant ? 0xFF000000 | implant.tier.colour : Neon.TEXT;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** A tab sticking out on the left. */
    private class Tab extends Neon.Button {
        private final String page;
        private final ItemStack icon;

        Tab(int place) {
            super(leftPos - 21, topPos + 21 + place * 25, 22, 23, Component.translatable("gui.chromeneon.tech_bench.tab." + TABS[place]));
            page = TABS[place];
            icon = new ItemStack(switch (place) {
                case 0 -> ModItems.IMPLANTS.get(ImplantType.KIROSHI).get(2).get();
                case 1 -> ModItems.RIPPERDOC_CHAIR.get();
                default -> ModItems.SCRAP.get();
            });
        }

        @Override
        void pressed() {
            open(page);
            rebuildWidgets();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            boolean on = tab.equals(page);
            int x = getX(), y = getY(), edge = on ? Neon.CYAN : isHighlighted() ? Neon.MAGENTA : 0xFF283A58;
            g.fill(x + 2, y, x + width, y + height, edge);
            g.fill(x, y + 2, x + 2, y + height - 2, edge);
            g.fill(x + 1, y + 1, x + width, y + height - 1, on ? 0xFF123040 : 0xFF0D111D);
            g.item(icon, x + 4, y + 3);
            if (isHighlighted()) g.setTooltipForNextFrame(font, getMessage(), g.mouseX(), g.mouseY());
        }
    }

    /** One line in the blueprint list. */
    private class Row extends Neon.Button {
        private final int row;

        Row(int row) {
            super(leftPos + LIST_X, topPos + LIST_Y + row * ROW_HEIGHT, LIST_WIDTH, ROW_HEIGHT - 1, Component.empty());
            this.row = row;
            visible = row < shown.size();
            if (visible) setMessage(menu.blueprints.get(shown.get(row)).result().create().getHoverName());
        }

        @Override
        void pressed() {
            if (row + scroll < shown.size()) selected = shown.get(row + scroll);
            containerTick();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            if (row + scroll >= shown.size()) return;
            StationRecipe recipe = menu.blueprints.get(shown.get(row + scroll));
            ItemStack result = recipe.result().create();
            boolean on = shown.get(row + scroll) == selected, ready = canPay(recipe);
            setMessage(result.getHoverName());
            int x = getX(), y = getY();
            g.fill(x, y, x + width, y + height, on ? 0x5018F0E0 : isHighlighted() ? 0x40FF2E88 : 0x28405878);
            g.fill(x, y, x + 2, y + height, on ? Neon.CYAN : isHighlighted() ? Neon.MAGENTA : 0xFF2A3850);
            g.item(result, x + 4, y + 1);
            Neon.label(g, result.getHoverName().getString(), x + 23, y + 6, width - 30, ready || on ? colour(result) : Neon.DIM);
            g.fill(x + width - 4, y + 8, x + width - 2, y + 11, ready ? Neon.CYAN : 0xFF4A2230); // a light: can you afford it?
        }
    }

    /** The big button. While the bench works, it fills up as a progress bar. */
    private class MakeButton extends Neon.Button {
        MakeButton() {
            super(leftPos + 136, topPos + 103, 80, 19, Component.empty());
        }

        @Override
        void pressed() {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            int x = getX(), y = getY();
            boolean working = menu.isWorking();
            int colour = working ? Neon.YELLOW : active ? isHighlighted() ? Neon.MAGENTA : Neon.CYAN : 0xFF34405C;
            g.fill(x, y, x + width, y + height, Neon.DARK);
            if (working) {
                int filled = (int) ((width - 2) * menu.progress());
                g.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, 0x60F8EE2A);
                g.fill(x + filled, y + 1, x + 1 + filled, y + height - 1, Neon.YELLOW);
            } else if (active) {
                g.fill(x + 1, y + 1, x + width - 1, y + height - 1, isHighlighted() ? 0x50FF2E88 : 0x3018F0E0);
            }
            g.outline(x, y, width, height, colour);
            Neon.label(g, getMessage().getString(), x + Math.max(3, (width - font.width(getMessage())) / 2), y + 6, width - 6, active || working ? colour : Neon.DIM);
        }
    }
}
