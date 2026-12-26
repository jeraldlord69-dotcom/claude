package com.chromeneon.client.screen;

import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.menu.FixerMenu;
import com.chromeneon.mob.Job;
import com.chromeneon.mob.Jobs;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The fixer's job board: what he has for you, what you are working on, and what it pays, with the man himself beside it. */
public class FixerScreen extends AbstractContainerScreen<FixerMenu> {
    private static final int WARM = 0xFFFFBA5C, GREEN = 0xFF7CFF8A, ROWS = 4, ROW_HEIGHT = 30, LIST_X = 8, LIST_Y = 26, LIST_WIDTH = 118, RIGHT = 140;
    private static final String[] TABS = {"offered", "active"};

    private int page, selected;
    private float swap = 1, paid;
    private long lastFrame = Util.getMillis();
    private Act main, other;

    public FixerScreen(FixerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, FixerMenu.WIDTH, FixerMenu.HEIGHT);
        if (Jobs.shown.active.stream().anyMatch(job -> Jobs.ready(inventory.player, job))) page = 1; // you came for your money
    }

    private List<Job> jobs() { return page == 0 ? Jobs.shown.offered : Jobs.shown.active; }
    private Job job() { return selected < jobs().size() ? jobs().get(selected) : null; }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < TABS.length; i++) addRenderableWidget(new Tab(i));
        for (int i = 0; i < ROWS; i++) addRenderableWidget(new Row(i));
        main = addRenderableWidget(new Act(RIGHT, 76, true));
        other = addRenderableWidget(new Act(RIGHT + 80, 42, false));
        containerTick();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        selected = Math.clamp(selected, 0, Math.max(0, jobs().size() - 1));
        Job job = job();
        main.active = job != null && (page == 0 ? Jobs.shown.active.size() < Jobs.MOST : Jobs.ready(minecraft.player, job));
        other.seen(page == 1 && job != null);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        float step = Math.min(0.1F, (Util.getMillis() - lastFrame) / 1000F);
        lastFrame = Util.getMillis();
        swap = Neon.ease(swap, 1, 9, step);
        paid = Neon.ease(paid, 0, 4, step);
        portrait(g);
        g.pose().pushMatrix();
        g.pose().translate(leftPos, topPos);
        Neon.frame(g, Frame.PANEL, 0, 0, imageWidth, imageHeight, Neon.GLASS, 0xFF4B3A2B, 0x38FFBA5C);
        Neon.box(g, 9, 8, 1.5F, 9, WARM);
        Neon.light(g, 9.75F, 12.5F, 11, 0x50FFBA5C);
        Neon.fadeRight(g, 9, 20.5F, imageWidth - 18, 0.5F, WARM);
        Neon.box(g, 132.5F, 27, 0.5F, imageHeight - 38, 0xFF3A3026);
        g.pose().popMatrix();
    }

    private void portrait(GuiGraphicsExtractor g) {
        int x = leftPos + imageWidth + 6, y = topPos + 6, w = 72, h = 128;
        if (x + w + 4 > width || !(minecraft.level.getEntity(menu.fixerId) instanceof LivingEntity fixer)) return;
        Neon.frame(g, Frame.PANEL, x, y, w, h, 0xE6120E10, 0xFF4B3A2B, 0x28FFBA5C);
        Neon.light(g, x + w / 2F, y + 52, 46, 0x38FFBA5C);
        Neon.fadeUp(g, x + 2, y + h - 40, w - 4, 38, 0x30FFBA5C);
        EntityPortraitWidget.extractEntityInInventoryFollowsMouse(g, x + 3, y + 4, x + w - 3, y + h - 18, 50, 0.0625F, fixer);
        String mood = paid > 0.05F ? "deal" : page == 1 && main != null && main.active ? "ready" : Jobs.shown.active.size() >= Jobs.MOST ? "busy" : "hello";
        Neon.centred(g, Type.SMALL, Component.translatable("gui.chromeneon.fixer.mood." + mood), x + w / 2F, y + h - 13, WARM);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        Neon.text(g, Type.TITLE, title, 14, 9, Neon.TEXT);
        Component name = Component.translatable("gui.chromeneon.fixer.finished", Jobs.shown.finished);
        Neon.text(g, Type.SMALL, name, imageWidth - 12 - Neon.width(Type.SMALL, name), 10, WARM);
        Job job = job();
        if (job == null) {
            var lines = Neon.split(Type.BODY, Component.translatable("gui.chromeneon.fixer.empty." + TABS[page]), 108);
            for (int i = 0; i < lines.size(); i++) Neon.text(g, lines.get(i), LIST_X + 6, LIST_Y + 6 + i * 11, Neon.DIM);
            return;
        }
        int mouseX = g.mouseX() - leftPos, mouseY = g.mouseY() - topPos;
        Neon.light(g, 157, 45, 28 + 12 * paid, Neon.fade(WARM, 0.35F * swap + 0.5F * paid));
        Neon.dial(g, 157, 45, 36, ClientConfig.calm() ? 0 : Neon.seconds() * 0.25F, Neon.fade(WARM, 0.5F));
        g.pose().pushMatrix();
        g.pose().translate(157, 45);
        g.pose().scale(1.6F * (0.85F + 0.15F * swap));
        g.item(job.icon(), -8, -8);
        g.pose().popMatrix();
        var heading = Neon.split(Type.TITLE, job.kind().title(), 78);
        for (int i = 0; i < Math.min(2, heading.size()); i++) Neon.text(g, heading.get(i), 180, 30 + i * 11, Neon.TEXT);
        for (int i = 0; i < 3; i++) Neon.box(g, 180 + i * 6, 31 + Math.min(2, heading.size()) * 11, 4, 4, i < job.kind().level ? i == 2 ? Neon.RED : WARM : 0xFF3A3026); // how hard it is
        var text = Neon.split(Type.BODY, job.text(), 120);
        for (int i = 0; i < Math.min(3, text.size()); i++) Neon.text(g, text.get(i), RIGHT, 70 + i * 10.5F, Neon.DIM);
        if (page == 1) {
            int have = job.kind() == Job.Kind.BRING ? Math.min(job.goal(), Jobs.carried(minecraft.player, job.bring())) : job.done();
            boolean done = have >= job.goal();
            Component count = Component.literal(have + " / " + job.goal());
            Neon.box(g, RIGHT, 105, 88, 3, 0xFF241E1C);
            Neon.box(g, RIGHT, 105, 88F * have / job.goal(), 3, done ? GREEN : WARM);
            Neon.text(g, Type.SMALL, count, RIGHT + 122 - Neon.width(Type.SMALL, count), 102.5F, done ? GREEN : Neon.TEXT);
        }
        Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.fixer.pays"), RIGHT, 113, Neon.DIM);
        for (int i = 0; i < job.pay().size(); i++) {
            ItemStack stack = job.pay().get(i);
            int x = RIGHT + i * 23, y = 122;
            boolean special = stack.getItem() instanceof ImplantItem;
            Neon.frame(g, Frame.SLOT, x, y, 20, 20, 0xFF1A1820, special ? 0xFF000000 | ((ImplantItem) stack.getItem()).tier.colour : 0xFF54422E, special ? 0x40FFBA5C : 0);
            g.item(stack, x + 2, y + 2);
            g.itemDecorations(font, stack, x + 2, y + 2);
            if (inside(mouseX, mouseY, x, y, 20, 20)) g.setTooltipForNextFrame(font, stack, g.mouseX(), g.mouseY());
        }
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    private class Tab extends Neon.Button {
        private final int own;

        Tab(int place) {
            super(leftPos - 25, topPos + 25 + place * 25, 22, 22, Component.translatable("gui.chromeneon.fixer.tab." + TABS[place]));
            own = place;
        }

        @Override
        void pressed() {
            page = own;
            selected = 0;
            swap = 0;
            FixerScreen.this.containerTick();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            boolean on = page == own, waiting = own == 1 && Jobs.shown.active.stream().anyMatch(job -> Jobs.ready(minecraft.player, job));
            light(isHighlighted());
            int x = getX(), y = getY();
            Neon.frame(g, Frame.CHIP, x, y, width, height, on ? 0xF2382A18 : Neon.mix(Neon.GLASS, 0xF2261E1A, lit), on ? WARM : Neon.mix(0xFF4B3A2B, 0xFF9C7C5A, lit), on ? 0x60FFBA5C : 0);
            Neon.shape(g, own == 0 ? Shape.ICON_GEAR : Shape.ICON_WEAPONS, x + 3, y + 3, 16, 16, on ? WARM : Neon.mix(Neon.DIM, Neon.TEXT, lit));
            if (waiting) Neon.box(g, x + 16, y + 2, 4, 4, GREEN);
            if (isHighlighted()) Neon.tip(g, getMessage());
        }
    }

    /** One job in the list. */
    private class Row extends Neon.Button {
        private final int row;

        Row(int row) {
            super(leftPos + LIST_X, topPos + LIST_Y + row * ROW_HEIGHT, LIST_WIDTH, ROW_HEIGHT - 2, Component.empty());
            this.row = row;
        }

        @Override
        void pressed() {
            if (row < jobs().size() && selected != row) {
                selected = row;
                swap = 0;
            }
            FixerScreen.this.containerTick();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            if (row >= jobs().size()) return;
            Job job = jobs().get(row);
            boolean on = row == selected, ready = page == 1 && Jobs.ready(minecraft.player, job);
            light(on || isHighlighted());
            setMessage(job.kind().title());
            int x = getX(), y = getY();
            Neon.fadeRight(g, x, y, width, height, Neon.fade(on ? WARM : 0xFFD8BE9D, lit * (on ? 0.30F : 0.16F)));
            if (on) Neon.box(g, x, y, 1.5F, height, Neon.fade(WARM, lit));
            else Neon.box(g, x, y + height + 0.5F, width, 0.5F, 0xFF241E1C);
            g.item(job.icon(), x + 5, y + 6);
            Neon.fitted(g, Type.BODY, job.kind().title().getString(), x + 26 + lit, y + 5, width - 30, Neon.TEXT, false);
            if (page == 0) for (int i = 0; i < 3; i++) Neon.box(g, x + 26 + i * 5, y + 18, 3.5F, 3.5F, i < job.kind().level ? i == 2 ? Neon.RED : WARM : 0xFF3A3026);
            else {
                float part = ready ? 1 : job.kind() == Job.Kind.BRING ? Math.min(1, Jobs.carried(minecraft.player, job.bring()) / (float) job.goal()) : job.done() / (float) job.goal();
                Neon.box(g, x + 26, y + 18, 80, 2, 0xFF241E1C);
                Neon.box(g, x + 26, y + 18, 80 * part, 2, ready ? GREEN : WARM);
            }
        }
    }

    /** Takes a job, collects a reward, or gives up. */
    private class Act extends Neon.Button {
        private final boolean first;

        void seen(boolean on) { visible = on; }

        Act(int x, int width, boolean first) {
            super(leftPos + x, topPos + 149, width, 19, Component.empty());
            this.first = first;
        }

        @Override
        void pressed() {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected + (!first ? FixerMenu.DROP : page == 0 ? FixerMenu.TAKE : FixerMenu.COLLECT));
            if (first) paid = 1;
            swap = 0;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(active && isHighlighted());
            int x = getX(), y = getY();
            if (active && first) Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.mix(0xFFF2A94A, 0xFFFFCF8A, lit), 0, Neon.fade(0x90FFBA5C, 0.35F + 0.65F * lit));
            else Neon.frame(g, Frame.CHIP, x, y, width, height, active ? Neon.mix(0xFF2A2018, 0xFF4A2620, lit) : 0xFF1A1820, active ? 0xFF7A4A3C : 0xFF3A332E, 0);
            Neon.centred(g, first ? Type.TITLE : Type.BODY, Component.translatable("gui.chromeneon.fixer." + (!first ? "drop" : page == 0 ? "take" : "collect")), x + width / 2F, y + 5.5F, !active ? Neon.FAINT : first ? 0xFF1A1006 : Neon.DIM);
            if (!active && first && isHovered()) Neon.tip(g, Component.translatable("gui.chromeneon.fixer." + (page == 0 ? "full" : "unfinished")));
        }
    }
}
