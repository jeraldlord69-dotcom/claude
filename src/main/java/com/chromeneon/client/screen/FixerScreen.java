package com.chromeneon.client.screen;

import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.menu.FixerMenu;
import com.chromeneon.mob.Offer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The fixer's shop. The same bones as the Tech Bench screen, in his warm light, with the man himself beside it. */
public class FixerScreen extends AbstractContainerScreen<FixerMenu> {
    private static final int WARM = 0xFFFFBA5C, ROWS = 6, ROW_HEIGHT = 18, LIST_X = 8, LIST_Y = 25, LIST_WIDTH = 116, RIGHT = 137;
    private static final String[] TABS = {"buy", "sell"};

    private final List<Integer> shown = new ArrayList<>();
    private int page = Offer.BUY, selected, scroll;
    private float shownScroll, swap = 1, paid;
    private long lastFrame = Util.getMillis();
    private Deal once, all;

    public FixerScreen(FixerMenu menu, Inventory inventory, Component title) { super(menu, inventory, title, FixerMenu.WIDTH, FixerMenu.HEIGHT); }

    private Offer offer() { return menu.offers.get(selected); }
    private boolean ready(int offer) { return menu.left(offer) > 0 && menu.canPay(menu.offers.get(offer)); }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < TABS.length; i++) addRenderableWidget(new Tab(i));
        open(page);
        for (int i = 0; i < ROWS; i++) addRenderableWidget(new Row(i));
        once = addRenderableWidget(new Deal(RIGHT, 70, false));
        all = addRenderableWidget(new Deal(RIGHT + 74, 34, true));
        containerTick();
    }

    private void open(int which) {
        page = which;
        shown.clear();
        for (int i = 0; i < menu.offers.size(); i++) if (menu.offers.get(i).page() == which) shown.add(i);
        scroll = 0;
        if (!shown.contains(selected)) selected = shown.stream().filter(this::ready).findFirst().orElse(shown.getFirst());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        once.active = all.active = ready(selected);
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
        paid = Neon.ease(paid, 0, 5, step);
        portrait(g);
        g.pose().pushMatrix();
        g.pose().translate(leftPos, topPos);
        Neon.frame(g, Frame.PANEL, 0, 0, imageWidth, imageHeight, Neon.GLASS, 0xFF4B3A2B, 0x38FFBA5C);
        Neon.box(g, 9, 8, 1.5F, 9, WARM);
        Neon.light(g, 9.75F, 12.5F, 11, 0x50FFBA5C);
        Neon.fadeRight(g, 9, 20.5F, imageWidth - 18, 0.5F, WARM);
        Neon.box(g, 130.5F, 26, 0.5F, 110, 0xFF3A3026);
        Neon.box(g, 1, 141, imageWidth - 2, 0.5F, 0xFF3A3026);
        for (var slot : menu.slots) Neon.frame(g, Frame.SLOT, slot.x - 0.75F, slot.y - 0.75F, 17.5F, 17.5F, 0xFF1A1820, 0xFF35302E, 0);
        g.pose().popMatrix();
    }

    /** The fixer himself, looking at your mouse, if there is room for him. */
    private void portrait(GuiGraphicsExtractor g) {
        int x = leftPos + imageWidth + 6, y = topPos + 6, w = 72, h = 128;
        if (x + w + 4 > width || !(minecraft.level.getEntity(menu.fixerId) instanceof LivingEntity fixer)) return;
        Neon.frame(g, Frame.PANEL, x, y, w, h, 0xE6120E10, 0xFF4B3A2B, 0x28FFBA5C);
        Neon.light(g, x + w / 2F, y + 52, 46, 0x38FFBA5C);
        Neon.fadeUp(g, x + 2, y + h - 40, w - 4, 38, 0x30FFBA5C);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(g, x + 3, y + 4, x + w - 3, y + h - 18, 48, 0.0625F, fixer);
        Neon.centred(g, Type.SMALL, Component.translatable("gui.chromeneon.fixer.mood." + (paid > 0.05F ? "deal" : ready(selected) ? "ready" : menu.left(selected) <= 0 ? "gone" : "short")), x + w / 2F, y + h - 13, WARM);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        Neon.text(g, Type.TITLE, title, 14, 9, Neon.TEXT);
        Component name = Component.translatable("gui.chromeneon.fixer.tab." + TABS[page]);
        Neon.text(g, Type.SMALL, name, imageWidth - 12 - Neon.width(Type.SMALL, name), 10, WARM);
        Neon.text(g, Type.SMALL, playerInventoryTitle, FixerMenu.INVENTORY_X, FixerMenu.INVENTORY_Y - 9.5F, Neon.DIM);
        int hidden = shown.size() - ROWS;
        if (hidden > 0) {
            float track = ROWS * ROW_HEIGHT - 2, thumb = Math.max(12, track * ROWS / shown.size());
            Neon.box(g, LIST_X + LIST_WIDTH + 2, LIST_Y, 1, track, 0xFF2A2420);
            Neon.box(g, LIST_X + LIST_WIDTH + 2, LIST_Y + (track - thumb) * shownScroll / hidden, 1, thumb, WARM);
        }
        Offer offer = offer();
        ItemStack goods = offer.goods();
        int mouseX = g.mouseX() - leftPos, mouseY = g.mouseY() - topPos, colour = colour(goods), left = menu.left(selected);
        Neon.light(g, 156, 43, 30 + 10 * paid, Neon.fade(colour, 0.42F * swap + 0.5F * paid));
        Neon.dial(g, 156, 43, 38, ClientConfig.calm() ? 0 : Neon.seconds() * 0.25F, Neon.fade(colour, 0.5F));
        g.pose().pushMatrix();
        g.pose().translate(156, 43);
        g.pose().scale(1.75F * (0.85F + 0.15F * swap));
        g.item(goods, -8, -8);
        g.pose().popMatrix();
        if (inside(mouseX, mouseY, 138, 25, 36, 36)) g.setTooltipForNextFrame(font, goods, g.mouseX(), g.mouseY());
        var lines = Neon.split(Type.TITLE, goods.getHoverName(), 70);
        int count = Math.min(2, lines.size());
        float top = 38 - count * 5.5F;
        for (int i = 0; i < count; i++) Neon.text(g, lines.get(i), 179, top + i * 10.5F, colour);
        Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.fixer.gives", goods.getCount()), 179, top + count * 10.5F + 1.5F, Neon.DIM);
        Neon.text(g, Type.SMALL, left > 0 ? Component.translatable("gui.chromeneon.fixer.left", left) : Component.translatable("gui.chromeneon.fixer.none"), 179, top + count * 10.5F + 10, left > 0 ? WARM : Neon.RED);

        Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.fixer.price"), RIGHT, 72, Neon.DIM);
        price(g, offer.price(), RIGHT, mouseX, mouseY);
        if (!offer.extra().isEmpty()) price(g, offer.extra(), RIGHT + 55, mouseX, mouseY);
    }

    private void price(GuiGraphicsExtractor g, ItemStack wanted, int x, int mouseX, int mouseY) {
        int have = menu.carried(wanted), y = 82;
        boolean enough = have >= wanted.getCount() || minecraft.player.hasInfiniteMaterials();
        Neon.frame(g, Frame.CHIP, x, y, 53, 17.5F, enough ? 0xFF1E1A1C : 0xFF26121C, enough ? 0xFF54422E : 0xFF7A2A3C, 0);
        g.item(wanted, x + 2, y + 1);
        Neon.fitted(g, Type.BODY, Math.min(have, 999) + "/" + wanted.getCount(), x + 21, y + 5, 30, enough ? Neon.TEXT : Neon.RED, false);
        if (inside(mouseX, mouseY, x, y, 53, 18)) Neon.tip(g, wanted.getHoverName(), Component.translatable("gui.chromeneon.tech_bench.have", have, wanted.getCount()).withColor(enough ? 0xFFBA5C : 0xFF4D5E));
    }

    private static int colour(ItemStack stack) { return stack.getItem() instanceof ImplantItem implant ? 0xFF000000 | implant.tier.colour : Neon.TEXT; }
    private static boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    private class Tab extends Neon.Button {
        private final int own;

        Tab(int place) {
            super(leftPos - 25, topPos + 25 + place * 25, 22, 22, Component.translatable("gui.chromeneon.fixer.tab." + TABS[place]));
            own = place;
        }

        @Override
        void pressed() {
            open(own);
            swap = 0;
            rebuildWidgets();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            boolean on = page == own;
            light(isHighlighted());
            int x = getX(), y = getY();
            Neon.frame(g, Frame.CHIP, x, y, width, height, on ? 0xF2382A18 : Neon.mix(Neon.GLASS, 0xF2261E1A, lit), on ? WARM : Neon.mix(0xFF4B3A2B, 0xFF9C7C5A, lit), on ? 0x60FFBA5C : 0);
            Neon.shape(g, own == Offer.BUY ? Shape.ICON_GEAR : Shape.ICON_RECYCLE, x + 3, y + 3, 16, 16, on ? WARM : Neon.mix(Neon.DIM, Neon.TEXT, lit));
            if (isHighlighted()) Neon.tip(g, getMessage());
        }
    }

    /** One line of his list: what you get, and what it costs on the right. */
    private class Row extends Neon.Button {
        private final int row;

        Row(int row) {
            super(leftPos + LIST_X, topPos + LIST_Y + row * ROW_HEIGHT, LIST_WIDTH, ROW_HEIGHT - 1, Component.empty());
            this.row = row;
            visible = row < shown.size();
            if (visible) setMessage(menu.offers.get(shown.get(row)).goods().getHoverName());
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
            int which = shown.get(row + scroll);
            Offer offer = menu.offers.get(which);
            // On the selling page the interesting thing is what he wants from you
            ItemStack main = page == Offer.SELL ? offer.price() : offer.goods(), other = page == Offer.SELL ? offer.goods() : offer.price();
            boolean on = which == selected, ready = ready(which);
            light(on || isHighlighted());
            setMessage(main.getHoverName());
            int x = getX(), y = getY(), colour = colour(main);
            Neon.fadeRight(g, x, y, width, height, Neon.fade(on ? WARM : 0xFFD8BE9D, lit * (on ? 0.30F : 0.16F)));
            if (on) Neon.box(g, x, y, 1.5F, height, Neon.fade(WARM, lit));
            else Neon.box(g, x, y + height + 0.25F, width, 0.5F, 0xFF241E1C);
            g.item(main, x + 4, y);
            String price = String.valueOf(other.getCount());
            int wide = Neon.width(Type.SMALL, price);
            Neon.fitted(g, Type.BODY, main.getHoverName().getString(), x + 24 + lit, y + 4.5F, width - 44 - wide, ready || on ? colour : Neon.fade(colour, 0.5F), false);
            Neon.text(g, Type.SMALL, price, x + width - 14 - wide, y + 5, ready ? WARM : Neon.fade(WARM, 0.45F));
            g.pose().pushMatrix();
            g.pose().translate(x + width - 13, y + 3);
            g.pose().scale(0.68F);
            g.item(other, 0, 0);
            g.pose().popMatrix();
        }
    }

    /** Trades once, or as often as you can. */
    private class Deal extends Neon.Button {
        private final boolean max;

        Deal(int x, int width, boolean max) {
            super(leftPos + x, topPos + 113, width, 20, Component.empty());
            this.max = max;
        }

        @Override
        void pressed() {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected + (max ? 100 : 0));
            paid = 1;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(active && isHighlighted());
            int x = getX(), y = getY();
            if (active && !max) Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.mix(0xFFF2A94A, 0xFFFFCF8A, lit), 0, Neon.fade(0x90FFBA5C, 0.35F + 0.65F * lit));
            else Neon.frame(g, Frame.CHIP, x, y, width, height, active ? Neon.mix(0xFF2A2018, 0xFF4A3620, lit) : 0xFF1A1820, active ? WARM : 0xFF3A332E, 0);
            Neon.centred(g, Type.TITLE, Component.translatable("gui.chromeneon.fixer." + (max ? "all" : page == Offer.BUY ? "buy" : "sell")), x + width / 2F, y + 6, !active ? Neon.FAINT : max ? WARM : 0xFF1A1006);
            if (max && isHighlighted()) Neon.tip(g, Component.translatable("gui.chromeneon.fixer.all.about"));
        }
    }
}
