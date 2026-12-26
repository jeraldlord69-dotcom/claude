package com.chromeneon.client.screen;

import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Augment;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Hack;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.item.AugmentItem;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.item.QuickhackItem;
import com.chromeneon.menu.TechBenchMenu;
import com.chromeneon.recipe.StationRecipe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The Tech Bench screen: blueprints on the left, price and result on the right, your inventory below. */
public class TechBenchScreen extends AbstractContainerScreen<TechBenchMenu> {
    private static final int ROWS = 6, ROW_HEIGHT = 18, LIST_X = 8, LIST_Y = 25, LIST_WIDTH = 116;
    private static final int COST_X = 137, COST_Y = 77, MAKE_X = 137, MAKE_Y = 117, MAKE_WIDTH = 74;

    /** The pages, with the picture shown on each tab. */
    private static final String[] TABS = {"implants", "augments", "quickhacks", "weapons", "gear"};
    private static final Shape[] TAB_ICONS = {Shape.ICON_IMPLANTS, Shape.ICON_AUGMENTS, Shape.ICON_QUICKHACKS, Shape.ICON_WEAPONS, Shape.ICON_GEAR};
    private static String tab = TABS[0]; // remembered until you close the game

    private final List<Integer> shown = new ArrayList<>(); // which blueprints are on this page
    private int selected; // a place in the full list, not on the page
    private int scroll;
    /** On the implants page: which blueprint makes each tier of each kind. The list shows one row for every kind. */
    private final Map<ImplantType, int[]> kinds = new EnumMap<>(ImplantType.class);
    private float shownScroll, swap = 1; // swap goes from 0 to 1 after you pick another blueprint
    private long lastFrame = Util.getMillis();
    private Neon.Button make;

    public TechBenchScreen(TechBenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, TechBenchMenu.WIDTH, TechBenchMenu.HEIGHT);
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
        if (!kinds.isEmpty()) for (Tier tier : Tier.values()) addRenderableWidget(new TierButton(tier));
        make = addRenderableWidget(new MakeButton());
        containerTick();
    }

    private void open(String page) {
        tab = page;
        shown.clear();
        kinds.clear();
        for (int i = 0; i < menu.blueprints.size(); i++) {
            if (!menu.blueprints.get(i).tab().equals(page)) continue;
            if (implant(i) instanceof ImplantItem implant) kinds.computeIfAbsent(implant.type, type -> new int[] {-1, -1, -1, -1, -1})[implant.tier.ordinal()] = i;
            else shown.add(i);
        }
        kinds.keySet().stream().sorted(Comparator.comparing((ImplantType type) -> type.system)).forEach(type -> shown.add(kinds.get(type)[next(type)]));
        scroll = 0;
        if (!shown.contains(selected)) selected = shown.isEmpty() ? 0 : best();
    }

    private Item implant(int blueprint) { return menu.blueprints.get(blueprint).result().item().value(); }

    /** The tier to start on: one better than the best you have, in your body or in your bag. */
    private int next(ImplantType type) {
        Tier fitted = Cyberware.shown.tier(type);
        int best = fitted == null ? -1 : fitted.ordinal();
        for (int i = 0; i < minecraft.player.getInventory().getContainerSize(); i++) if (minecraft.player.getInventory().getItem(i).getItem() instanceof ImplantItem have && have.type == type) best = Math.max(best, have.tier.ordinal());
        return Math.min(4, best + 1);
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
        float step = Math.min(0.1F, (Util.getMillis() - lastFrame) / 1000F);
        lastFrame = Util.getMillis();
        shownScroll = Neon.ease(shownScroll, scroll, 18, step);
        swap = Neon.ease(swap, 1, 9, step);
        g.pose().pushMatrix();
        g.pose().translate(leftPos, topPos);
        Neon.frame(g, Frame.PANEL, 0, 0, imageWidth, imageHeight, Neon.GLASS, 0xFF2B3B55, 0x382EE6DA);
        Neon.box(g, 9, 8, 1.5F, 9, Neon.CYAN);
        Neon.light(g, 9.75F, 12.5F, 11, 0x502EE6DA);
        Neon.fadeRight(g, 9, 20.5F, imageWidth - 18, 0.5F, Neon.CYAN);
        Neon.box(g, 130.5F, 26, 0.5F, 110, 0xFF24314A);
        // Your inventory sits on a slightly lighter shelf
        Neon.box(g, 1, 141, imageWidth - 2, 0.5F, 0xFF24314A);
        for (var slot : menu.slots) {
            boolean output = slot == menu.slots.getFirst();
            if (!output) Neon.frame(g, Frame.SLOT, slot.x - 0.75F, slot.y - 0.75F, 17.5F, 17.5F, 0xFF151C2B, 0xFF24304A, 0);
        }
        output(g);
        g.pose().popMatrix();
    }

    /** Where the finished thing lands, with three arrows pointing to it that light up in turn while the bench works. */
    private void output(GuiGraphicsExtractor g) {
        int x = TechBenchMenu.OUTPUT_X, y = TechBenchMenu.OUTPUT_Y;
        boolean full = menu.slots.getFirst().hasItem(), working = menu.isWorking();
        Neon.frame(g, Frame.CHIP, x - 2.5F, y - 2.5F, 21, 21, 0xFF151C2B, full ? Neon.YELLOW : 0xFF3A4A68, full ? 0x70FCE83A : 0);
        for (int i = 0; i < 2; i++) {
            float on = working ? 0.35F + 0.65F * Math.max(0, Mth.sin(Neon.seconds() * 7 - i * 1.4F)) : 0.35F;
            Neon.shape(g, Shape.ARROW, x - 13 + i * 4, y + 4, 8, 8, Neon.fade(working ? Neon.YELLOW : Neon.DIM, on));
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        Neon.text(g, Type.TITLE, title, 14, 9, Neon.TEXT);
        Component page = Component.translatable("gui.chromeneon.tech_bench.tab." + tab);
        Neon.text(g, Type.SMALL, page, imageWidth - 12 - Neon.width(Type.SMALL, page), 10, Neon.CYAN);
        Neon.text(g, Type.SMALL, playerInventoryTitle, TechBenchMenu.INVENTORY_X, TechBenchMenu.INVENTORY_Y - 9.5F, Neon.DIM);
        int hidden = shown.size() - ROWS;
        if (hidden > 0) {
            float track = ROWS * ROW_HEIGHT - 2, thumb = Math.max(12, track * ROWS / shown.size());
            Neon.box(g, LIST_X + LIST_WIDTH + 2, LIST_Y, 1, track, 0xFF1C2639);
            Neon.box(g, LIST_X + LIST_WIDTH + 2, LIST_Y + (track - thumb) * shownScroll / hidden, 1, thumb, Neon.CYAN);
        }
        StationRecipe recipe = blueprint();
        if (recipe == null) return;
        ItemStack result = recipe.result().create();
        int mouseX = g.mouseX() - leftPos, mouseY = g.mouseY() - topPos, colour = colour(result);

        Neon.light(g, 156, 43, 30, Neon.fade(colour, 0.42F * swap));
        Neon.dial(g, 156, 43, 38, ClientConfig.calm() ? 0 : Neon.seconds() * 0.25F, Neon.fade(colour, 0.5F));
        g.pose().pushMatrix();
        g.pose().translate(156, 43);
        g.pose().scale(1.75F * (0.85F + 0.15F * swap));
        g.item(result, -8, -8);
        g.pose().popMatrix();
        if (inside(mouseX, mouseY, 138, 25, 36, 36)) g.setTooltipForNextFrame(font, result, g.mouseX(), g.mouseY());
        var name = Neon.split(Type.TITLE, result.getItem() instanceof ImplantItem kind ? Component.translatable("implant.chromeneon.name." + kind.type.id()) : result.getHoverName(), 70);
        int lines = Math.min(2, name.size());
        boolean body = result.getItem() instanceof ImplantItem;
        float top = body ? 34.5F - lines * 5.25F : 37 - lines * 5.5F, below = top + lines * 10.5F + 1.5F;
        for (int i = 0; i < lines; i++) Neon.text(g, name.get(i), 179, top + i * 10.5F, colour);
        if (result.getItem() instanceof ImplantItem part) {
            Neon.text(g, Type.SMALL, part.type.system.title(), 179, below, Neon.DIM);
            below += 8.5F;
        }
        Augment augment = result.getItem() instanceof AugmentItem part ? part.augment : null;
        Hack hack = result.getItem() instanceof QuickhackItem part ? part.hack : null;
        boolean noted = augment != null || hack != null;
        Neon.shape(g, Shape.ICON_TIME, 178.5F, below, 7, 7, Neon.DIM);
        String seconds = String.format("%.0f", recipe.ticks() / 20F);
        Neon.text(g, Type.SMALL, body || noted ? Component.translatable("gui.chromeneon.tech_bench.takes", seconds) : Component.translatable("gui.chromeneon.tech_bench.makes", seconds, recipe.result().count()), 187.5F, below, Neon.DIM);

        if (augment != null) { // what it does and what that costs you, right on the page
            float y = 63;
            for (var line : Neon.split(Type.SMALL, augment.buff(), 112).stream().limit(2).toList()) { Neon.text(g, line, COST_X, y, Neon.CYAN); y += 8; }
            for (var line : Neon.split(Type.SMALL, augment.price(), 112).stream().limit(2).toList()) { Neon.text(g, line, COST_X, y, augment.priced ? 0xFFFF7A86 : 0xFF9CE8A8); y += 8; }
        }

        if (hack != null) {
            float y = 63;
            for (var line : Neon.split(Type.SMALL, hack.about(), 112).stream().limit(3).toList()) { Neon.text(g, line, COST_X, y, Neon.TEXT); y += 8; }
            Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.tech_bench.hack", hack.ram, Tier.values()[hack.from - 1].numeral), COST_X, 87, 0xFF000000 | hack.group.colour);
        }

        for (int i = 0; i < recipe.costs().size(); i++) {
            var cost = recipe.costs().get(i);
            // Five or six ingredients need three smaller columns
            int columns = noted || recipe.costs().size() > 4 ? 3 : 2, step = columns == 3 ? 37 : 55, wide = step - 2;
            int x = COST_X + i % columns * step, y = noted ? 96 : COST_Y - (body ? 0 : 7) + i / columns * 19, have = menu.carried(cost);
            var options = cost.ingredient().items().toList();
            if (options.isEmpty()) continue;
            ItemStack shown = new ItemStack(options.get((int) (Util.getMillis() / 1200 % options.size())));
            boolean enough = have >= cost.count() || minecraft.player.hasInfiniteMaterials();
            Neon.frame(g, Frame.CHIP, x, y, wide, 17.5F, enough ? Neon.WELL : 0xFF26121C, enough ? 0xFF2A3853 : 0xFF7A2A3C, 0);
            g.item(shown, x + 2, y + 1);
            String count = columns == 3 ? String.valueOf(cost.count()) : Math.min(have, 999) + "/" + cost.count();
            Neon.fitted(g, Type.BODY, count, x + (columns == 3 ? 19 : 21), y + 5, wide - (columns == 3 ? 20 : 23), enough ? Neon.TEXT : Neon.RED, false);
            if (inside(mouseX, mouseY, x, y, wide, 18)) Neon.tip(g, shown.getHoverName(), Component.translatable("gui.chromeneon.tech_bench.have", have, cost.count()).withColor(enough ? 0x2EE6DA : 0xFF4D5E));
        }
    }

    /** Implants show their tier's colour. */
    private static int colour(ItemStack stack) {
        return stack.getItem() instanceof ImplantItem implant ? 0xFF000000 | implant.tier.colour : stack.getItem() instanceof AugmentItem part ? 0xFF000000 | part.augment.colour() : stack.getItem() instanceof QuickhackItem part ? 0xFF000000 | part.hack.group.colour : Neon.TEXT;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** A tab on the left, beside the bench. */
    private class Tab extends Neon.Button {
        private final String page;
        private final Shape icon;

        Tab(int place) {
            super(leftPos - 25, topPos + 25 + place * 25, 22, 22, Component.translatable("gui.chromeneon.tech_bench.tab." + TABS[place]));
            page = TABS[place];
            icon = TAB_ICONS[place];
        }

        @Override
        void pressed() {
            open(page);
            swap = 0;
            rebuildWidgets();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            boolean on = tab.equals(page);
            light(isHighlighted());
            int x = getX(), y = getY(), colour = on ? Neon.CYAN : Neon.mix(Neon.DIM, Neon.TEXT, lit);
            Neon.frame(g, Frame.CHIP, x, y, width, height, on ? 0xF2123038 : Neon.mix(Neon.GLASS, 0xF21B2438, lit), on ? Neon.CYAN : Neon.mix(0xFF2B3B55, 0xFF6A7C9C, lit), on ? 0x602EE6DA : 0);
            Neon.shape(g, icon, x + 3, y + 3, 16, 16, colour);
            if (isHighlighted()) Neon.tip(g, getMessage());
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
            if (row + scroll < shown.size() && selected != shown.get(row + scroll)) {
                selected = shown.get(row + scroll);
                swap = 0;
            }
            containerTick();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            if (row + scroll >= shown.size()) return;
            StationRecipe recipe = menu.blueprints.get(shown.get(row + scroll));
            ItemStack result = recipe.result().create();
            boolean on = shown.get(row + scroll) == selected, ready = canPay(recipe);
            light(on || isHighlighted());
            setMessage(result.getHoverName());
            int x = getX(), y = getY(), colour = colour(result), light = on ? Neon.CYAN : 0xFF9DB4D8;
            Neon.fadeRight(g, x, y, width, height, Neon.fade(light, lit * (on ? 0.30F : 0.16F)));
            if (on) Neon.box(g, x, y, 1.5F, height, Neon.fade(Neon.CYAN, lit));
            else Neon.box(g, x, y + height + 0.25F, width, 0.5F, 0xFF172033);
            g.item(result, x + 4, y);
            Neon.fitted(g, Type.BODY, result.getHoverName().getString(), x + 24 + lit, y + 4.5F, width - 33, ready || on ? colour : Neon.fade(colour, 0.5F), false);
            if (ready) Neon.light(g, x + width - 4, y + 8.5F, 5, 0x802EE6DA);
            Neon.shape(g, Shape.DOT, x + width - 5.5F, y + 7, 3, 3, ready ? Neon.CYAN : 0xFF33405A); // can you afford it?
        }
    }

    /** One of the five buttons that choose the tier of an implant. */
    private class TierButton extends Neon.Button {
        private final Tier tier;

        TierButton(Tier tier) {
            super(leftPos + COST_X + tier.ordinal() * 22, topPos + 63, 20, 11, tier.title());
            this.tier = tier;
        }

        private int blueprint() {
            return selected < menu.blueprints.size() && implant(selected) instanceof ImplantItem now && kinds.get(now.type) != null ? kinds.get(now.type)[tier.ordinal()] : -1;
        }

        @Override
        void pressed() {
            int next = blueprint(), row = shown.indexOf(selected);
            if (next < 0 || next == selected) return;
            if (row >= 0) shown.set(row, next);
            selected = next;
            swap = 0;
            containerTick();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            int blueprint = blueprint(), own = 0xFF000000 | tier.colour;
            if (blueprint < 0) return;
            boolean on = blueprint == selected;
            light(on || isHighlighted());
            Neon.frame(g, Frame.SLOT, getX(), getY(), width, height, Neon.mix(0xFF141B2A, Neon.mix(0xFF141B2A, own, 0.35F), lit), on ? own : Neon.mix(0xFF2B3853, own, 0.25F + 0.4F * lit), 0);
            Component word = Component.literal(tier.numeral);
            Neon.centred(g, Type.SMALL, word, getX() + width / 2F, getY() + 2, on ? 0xFFFFFFFF : Neon.fade(own, 0.6F + 0.4F * lit));
            if (canPay(menu.blueprints.get(blueprint))) Neon.shape(g, Shape.DOT, getX() + width - 4.5F, getY() + 1.5F, 2.5F, 2.5F, Neon.CYAN);
            if (isHighlighted()) Neon.tip(g, menu.blueprints.get(blueprint).result().create().getHoverName(), tier.title().copy().withColor(tier.colour));
        }
    }

    /** The big button. While the bench works, it fills up as a progress bar. */
    private class MakeButton extends Neon.Button {
        MakeButton() {
            super(leftPos + MAKE_X, topPos + MAKE_Y - 2, MAKE_WIDTH, 20, Component.empty());
        }

        @Override
        void pressed() {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(active && isHighlighted());
            int x = getX(), y = getY(), word;
            if (menu.isWorking()) {
                int end = x + Math.round(width * menu.progress());
                Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.WELL, 0xFF6E6420, 0x30FCE83A);
                g.enableScissor(x, y, end, y + height);
                Neon.frame(g, Frame.CHIP, x, y, width, height, 0xFF8A7D1C, Neon.YELLOW, 0);
                g.disableScissor();
                word = Neon.TEXT;
            } else if (active) {
                Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.mix(0xFFF2DC26, 0xFFFFF27A, lit), 0, Neon.fade(0x90FCE83A, 0.35F + 0.65F * lit));
                word = 0xFF14160A;
            } else {
                Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.WELL, 0xFF2B3853, 0);
                word = Neon.FAINT;
            }
            Neon.centred(g, Type.TITLE, Component.literal(getMessage().getString()), x + width / 2F, y + 6, word); // without the grey the game adds to buttons that are off
        }
    }
}
