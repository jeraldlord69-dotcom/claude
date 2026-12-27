package com.chromeneon.client.screen;

import com.chromeneon.client.CyberHud;
import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Perk;
import com.chromeneon.cyberware.Skill;
import com.chromeneon.cyberware.Skills;
import com.chromeneon.cyberware.Trait;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;

/**
 * Your attributes, a tree of perks for each of them, and your five skills. Every tree is read from the bottom up: its four rows open as the attribute grows.
 * Clicking a perk learns the next level of it, a right click gives one back.
 */
public class SkillScreen extends Screen {
    private static final int TALL = 228, HEAD = 25, BIG = 20, SMALL = 14, NOTE = 156, DEEP = 0xFF0E1420, OFF = 0xFF26334C;
    /** The middle of each row of a tree, from the lowest to the highest. */
    private static final int[] ROWS = {187, 138, 89, 46};
    /** The page that was open last: 0 for the attributes, then the five trees, then the skills. */
    private static int page;
    private int wide, left, top;
    private long drawnAt, sure;
    private final Map<Perk, Node> nodes = new EnumMap<>(Perk.class);
    private Perk refused;
    private long refusedAt;
    private final float[] parts = new float[8];
    private Component[] tip;
    private int tipX, tipY, tipColour;

    public SkillScreen() { super(Component.translatable("gui.chromeneon.skills.title")); }

    private static Skills skills() { return Cyberware.shown.skills; }
    private static int colour(Trait trait) { return 0xFF000000 | trait.colour; }
    private Trait tree() { return page >= 1 && page <= 5 ? Trait.values()[page - 1] : null; }

    @Override
    protected void init() {
        wide = Math.min(412, width - 6);
        left = (width - wide) / 2;
        top = (height - TALL) / 2;
        nodes.clear();
        int x = left + 8;
        for (int i = 0; i < 7; i++) x += addRenderableWidget(new Tab(i, x)).getWidth() + 2;
        if (page == 0) {
            int each = (wide - 16 + 4) / 5;
            for (Trait trait : Trait.values()) {
                addRenderableWidget(new Card(trait, left + 8 + trait.ordinal() * each, top + HEAD + 5, each - 4, 132));
                addRenderableWidget(new Raise(trait, left + 8 + trait.ordinal() * each + (each - 4) / 2 - 15, top + HEAD + 118));
            }
            addRenderableWidget(new Reset());
        } else if (page <= 5) {
            for (Perk perk : Perk.of(tree())) nodes.put(perk, addRenderableWidget(new Node(perk)));
            addRenderableWidget(new Clear());
        } else for (Skill skill : Skill.values()) for (int rank = Skill.STEP; rank <= Skill.MOST; rank += Skill.STEP) addRenderableWidget(new Gift(skill, rank));
    }

    private void open(int which) {
        page = which;
        sure = 0;
        rebuildWidgets();
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------------

    private static void bar(GuiGraphicsExtractor g, float x, float y, float w, float h, float part, int colour) {
        Neon.box(g, x, y, w, h, 0xFF172033);
        if (part <= 0.003F) return;
        Neon.box(g, x, y, w * part, h, colour);
        Neon.light(g, x + w * part, y + h / 2, 5, Neon.fade(colour, 0.45F));
    }
    private float eased(int which, float goal, float step) { return parts[which] = Neon.ease(parts[which], goal, 9, step); }
    /** An icon in a tint. */
    private static void icon(GuiGraphicsExtractor g, String name, float middleX, float middleY, float size, int colour) { Neon.shape(g, Shape.valueOf(name), middleX - size / 2, middleY - size / 2, size, size, colour); }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        long time = Util.getMillis();
        float step = Math.min(200, time - drawnAt) / 1000F;
        drawnAt = time;
        tip = null;
        int main = tree() == null ? Neon.CYAN : colour(tree());
        Neon.frame(g, Frame.PANEL, left, top, wide, TALL, Neon.GLASS, 0xFF2B3B55, Neon.fade(main, 0.22F));
        Neon.box(g, left + 1, top + HEAD - 2, wide - 2, 0.5F, 0xFF24314A);
        points(g);
        if (page == 0) overview(g, step);
        else if (page <= 5) lines(g, tree());
        else progress(g, step);
    }

    /** What you can spend, on the right of the tabs. */
    private void points(GuiGraphicsExtractor g) {
        int free = page == 0 ? skills().traitPoints() : skills().perkPoints();
        if (page == 6) return;
        Component what = Component.translatable(page == 0 ? "gui.chromeneon.skills.trait_points" : "gui.chromeneon.skills.perk_points");
        String number = String.valueOf(Math.max(0, free));
        float end = left + wide - 11 - Neon.width(Type.TITLE, number);
        int colour = free > 0 ? Neon.fade(Neon.YELLOW, Neon.pulse(0.65F)) : Neon.DIM;
        Neon.text(g, Type.TITLE, number, end, top + 10.5F, colour);
        Neon.text(g, Type.SMALL, what, end - 4 - Neon.width(Type.SMALL, what), top + 10, free > 0 ? Neon.TEXT : Neon.DIM);
    }

    private void overview(GuiGraphicsExtractor g, float step) {
        Skills now = skills();
        float x = left + 10, w = wide - 20, y = top + 168;
        Component level = Component.translatable("gui.chromeneon.skills.level");
        Neon.text(g, Type.BODY, level, x, y, Neon.TEXT);
        Neon.text(g, Type.BIG, String.valueOf(now.level()), x + 5 + Neon.width(Type.BODY, level), y + 1, Neon.YELLOW);
        Component left2 = now.level() >= Skills.MOST_LEVEL ? Component.translatable("gui.chromeneon.skills.top") : Component.translatable("gui.chromeneon.skills.to_next", (int) (now.levelPart() * Skills.levelPrice(now.level())), Skills.levelPrice(now.level()));
        Neon.text(g, Type.SMALL, left2, x + w - Neon.width(Type.SMALL, left2), y + 1, Neon.DIM);
        bar(g, x, y + 11, w, 3, eased(0, now.levelPart(), step), Neon.YELLOW);
        y += 21;
        Component cred = Component.translatable("gui.chromeneon.skills.cred");
        Neon.text(g, Type.SMALL, cred, x, y + 0.5F, Neon.DIM);
        String much = String.valueOf(now.cred());
        Neon.text(g, Type.BODY, much, x + 4 + Neon.width(Type.SMALL, cred), y + 0.5F, 0xFF7FD8FF);
        bar(g, x, y + 10, w, 2, eased(1, now.credPart(), step), 0xFF7FD8FF);
        Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.skills.how"), x, y + 17, Neon.FAINT);
    }

    /** The rows of a tree, and the ways between its perks. */
    private void lines(GuiGraphicsExtractor g, Trait trait) {
        Skills now = skills();
        int colour = colour(trait);
        for (int row = 0; row < 4; row++) {
            boolean open = now.trait(trait) >= Trait.ROWS[row];
            float y = top + (row == 3 ? HEAD : (ROWS[row] + ROWS[row + 1]) / 2F + (row == 2 ? 2 : 0)), end = top + (row == 0 ? 211 : (ROWS[row] + ROWS[row - 1]) / 2F + (row == 3 ? 2 : 0));
            if (open) Neon.box(g, left + 1, y, wide - 2, end - y, Neon.fade(colour, 0.05F));
            if (row < 3) Neon.box(g, left + 4, y, wide - 8, 0.5F, Neon.fade(open ? colour : 0xFF33425F, 0.5F));
            String number = String.valueOf(Trait.ROWS[row]);
            Neon.text(g, Type.TITLE, number, left + 6, y + 3, open ? colour : 0xFF3A4966);
            if (!open) icon(g, "ICON_LOCK", left + 9 + Neon.width(Type.TITLE, number) + 2, y + 7, 7, 0xFF3A4966);
        }
        for (Node node : nodes.values()) for (Perk below : node.perk.needs()) {
            Node from = nodes.get(below);
            boolean done = now.level(below) >= below.levels, both = done && now.has(node.perk);
            Neon.line(g, from.middleX(), from.middleY(), node.middleX(), node.middleY(), both ? 1.1F : 0.7F, both ? Neon.fade(colour, 0.9F) : done ? Neon.fade(colour, 0.5F) : OFF);
        }
        Neon.box(g, left + 1, top + 211, wide - 2, 0.5F, 0xFF24314A);
        Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.skills.hint"), left + 9, top + 216, Neon.FAINT);
    }

    private void progress(GuiGraphicsExtractor g, float step) {
        Skills now = skills();
        for (Skill skill : Skill.values()) {
            float y = top + HEAD + 5 + skill.ordinal() * 39.5F, x = left + 10, w = wide - 20;
            int colour = colour(skill.trait), rank = now.rank(skill);
            Neon.box(g, x - 2, y - 2, w + 4, 36.5F, 0xFF0C111D);
            Neon.box(g, x - 2, y - 2, 1.5F, 36.5F, colour);
            Neon.text(g, Type.TITLE, skill.title(), x + 4, y, Neon.TEXT);
            Neon.text(g, Type.TITLE, String.valueOf(rank), x + 10 + Neon.width(Type.TITLE, skill.title()), y, colour);
            float at = x + 32 + Neon.width(Type.TITLE, skill.title());
            Neon.fitted(g, Type.SMALL, skill.about().getString(), at, y - 0.5F, (int) (x + w - at), Neon.DIM, false);
            bar(g, x + 4, y + 21.5F, w - 14, 2, Math.min(1, (rank + eased(2 + skill.ordinal(), now.part(skill), step)) / Skill.MOST), colour);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        if (tip != null) note(g);
    }

    /** A box beside whatever you point at. The first line is its name. */
    private void note(GuiGraphicsExtractor g) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        List<Integer> colours = new ArrayList<>();
        for (int i = 1; i < tip.length; i++) {
            if (tip[i] == null) continue;
            var style = tip[i].getStyle().getColor();
            for (var line : Neon.split(Type.SMALL, tip[i].copy().withStyle(s -> s.withColor((net.minecraft.network.chat.TextColor) null)), NOTE - 14)) {
                lines.add(line);
                colours.add(style == null ? Neon.TEXT : 0xFF000000 | style.getValue());
            }
            lines.add(null);
            colours.add(0);
        }
        int tall = 19;
        for (var line : lines) tall += line == null ? 3 : 8;
        int x = tipX + 14 + NOTE > width - 3 ? tipX - 14 - NOTE : tipX + 14, y = Math.clamp(tipY - 10, 3, Math.max(3, height - tall - 3));
        Neon.frame(g, Frame.CHIP, Math.max(2, x), y, NOTE, tall, 0xFA0A0E18, Neon.fade(tipColour, 0.9F), Neon.fade(tipColour, 0.35F));
        x = Math.max(2, x);
        Neon.text(g, Type.TITLE, tip[0], x + 7, y + 5, tipColour);
        float at = y + 17;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i) != null) Neon.text(g, lines.get(i), x + 7, at, colours.get(i));
            at += lines.get(i) == null ? 3 : 8;
        }
    }

    private void say(int x, int y, int colour, Component... what) {
        tip = what;
        tipX = x;
        tipY = y;
        tipColour = colour;
    }

    private void no() { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HACK_FAIL.getHolder().orElseThrow(), 1, 0.35F)); }

    // ---- What you can click ------------------------------------------------------------------------------------------

    private class Tab extends Neon.Button {
        private final int which;

        Tab(int which, int x) {
            super(x, top + 4, 0, 17, which == 0 ? Component.translatable("gui.chromeneon.skills.traits") : which == 6 ? Component.translatable("gui.chromeneon.skills.progress") : Trait.values()[which - 1].title());
            this.which = which;
            width = which == 0 || which == 6 ? Neon.width(Type.SMALL, getMessage()) + 12 : 33;
        }

        @Override void pressed() { if (page != which) open(which); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            boolean on = page == which;
            int x = getX(), y = getY(), colour = which == 0 || which == 6 ? Neon.CYAN : colour(Trait.values()[which - 1]);
            Neon.frame(g, Frame.SLOT, x, y, width, height, on ? Neon.mix(DEEP, colour, 0.22F) : DEEP, Neon.fade(colour, on ? 0.9F : 0.15F + 0.45F * lit), 0);
            if (which == 0 || which == 6) {
                Neon.centred(g, Type.SMALL, getMessage(), x + width / 2F, y + 5, on ? Neon.TEXT : Neon.mix(Neon.DIM, Neon.TEXT, lit));
                return;
            }
            Trait trait = Trait.values()[which - 1];
            icon(g, "TRAIT_" + trait.name(), x + 9, y + 8.5F, 12, Neon.fade(colour, on ? 1 : 0.6F + 0.4F * lit));
            String number = String.valueOf(skills().trait(trait));
            Neon.text(g, Type.BODY, number, x + 24 - Neon.width(Type.BODY, number) / 2F, y + 4.5F, on ? Neon.TEXT : Neon.DIM);
            if (isHovered()) say(x, y + 28, colour, trait.title(), trait.about());
        }
    }

    /** One attribute: how high it is, and what every point of it does. */
    private class Card extends Neon.Button {
        private final Trait trait;

        Card(Trait trait, int x, int y, int w, int h) {
            super(x, y, w, h, trait.title());
            this.trait = trait;
        }

        @Override void pressed() { open(trait.ordinal() + 1); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            Skills now = skills();
            int x = getX(), y = getY(), colour = colour(trait), value = now.trait(trait);
            float middle = x + width / 2F;
            Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.mix(DEEP, colour, 0.05F + 0.08F * lit), Neon.fade(colour, 0.35F + 0.6F * lit), Neon.fade(colour, 0.25F * lit));
            Neon.light(g, middle, y + 25, 26, Neon.fade(colour, 0.16F + 0.1F * lit));
            icon(g, "TRAIT_" + trait.name(), middle, y + 24, 26, colour);
            Neon.fitted(g, Type.BODY, trait.title().getString(), middle - Math.min(width - 6, Neon.width(Type.BODY, trait.title())) / 2F, y + 42, width - 6, Neon.TEXT, false);
            Neon.centred(g, Type.HUGE, Component.literal(String.valueOf(value)), middle, y + 63, colour);
            for (int row = 0; row < 4; row++) Neon.box(g, middle - 21 + row * 11, y + 82, 9, 2, value >= Trait.ROWS[row] ? colour : OFF); // the rows that are open
            int line = 0;
            for (var text : Neon.split(Type.SMALL, trait.about(), width - 8)) if (line < 2) Neon.text(g, text, middle - minecraft.font.width(text) / 2F, y + 88 + line++ * 8, Neon.DIM);
            int perks = now.spent(trait);
            Component many = Component.translatable("gui.chromeneon.skills.spent", perks);
            Neon.centred(g, Type.SMALL, many, middle, y + 104.5F, perks > 0 ? Neon.fade(colour, 0.9F) : Neon.FAINT);
        }
    }

    private class Raise extends Neon.Button {
        private final Trait trait;

        Raise(Trait trait, int x, int y) {
            super(x, y, 30, 13, Component.literal("+"));
            this.trait = trait;
        }

        @Override void pressed() { if (skills().canRaise(trait)) Network.learn(Network.RAISE, trait.ordinal()); else no(); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            boolean can = skills().canRaise(trait), full = skills().trait(trait) >= Trait.MOST;
            int colour = colour(trait);
            float middle = getX() + width / 2F, y = getY() + height / 2F;
            Neon.frame(g, Frame.SLOT, getX(), getY(), width, height, can ? Neon.mix(DEEP, Neon.YELLOW, 0.12F + 0.3F * lit) : DEEP, can ? Neon.fade(Neon.YELLOW, Neon.pulse(0.6F)) : OFF, can ? Neon.fade(Neon.YELLOW, 0.2F * lit) : 0);
            if (full) {
                Neon.centred(g, Type.SMALL, Component.translatable("gui.chromeneon.skills.most"), middle, y - 3.5F, colour);
                return;
            }
            Neon.box(g, middle - 3.5F, y - 0.5F, 7, 1, can ? Neon.YELLOW : 0xFF4A5975);
            Neon.box(g, middle - 0.5F, y - 3.5F, 1, 7, can ? Neon.YELLOW : 0xFF4A5975);
        }
    }

    /** A button in words that asks once more. */
    private abstract class Again extends Neon.Button {
        Again(int y, Component text) {
            super(left + wide - 12 - Neon.width(Type.SMALL, text), y, Neon.width(Type.SMALL, text) + 4, 10, text);
        }

        abstract boolean can();
        abstract void sure();

        @Override
        void pressed() {
            if (!can()) return;
            if (Util.getMillis() - sure < 3000) {
                sure();
                sure = 0;
            } else sure = Util.getMillis();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            active = can();
            if (!active) return;
            light(isHighlighted());
            boolean asking = Util.getMillis() - sure < 3000;
            Component text = asking ? Component.translatable("gui.chromeneon.skills.sure") : getMessage();
            Neon.text(g, Type.SMALL, text, getX() + width - 1 - Neon.width(Type.SMALL, text), getY() + 1, asking ? Neon.RED : Neon.mix(Neon.DIM, Neon.TEXT, lit));
        }
    }

    private class Reset extends Again {
        Reset() { super(top + 206, Component.translatable("gui.chromeneon.skills.reset")); }
        @Override boolean can() { return skills().canReset(); }
        @Override void sure() { Network.learn(Network.RESET, 0); }
    }

    private class Clear extends Again {
        Clear() { super(top + 215, Component.translatable("gui.chromeneon.skills.clear")); }
        @Override boolean can() { return skills().spent(tree()) > 0; }
        @Override void sure() { Network.learn(Network.CLEAR, tree().ordinal()); }
    }

    /** What a rank of a skill brings. */
    private class Gift extends Neon.Button {
        private final Skill skill;
        private final int rank;

        Gift(Skill skill, int rank) {
            super(left + 14 + Math.round((wide - 34) * rank / (float) Skill.MOST) - 7, top + HEAD + 5 + Math.round(skill.ordinal() * 39.5F) + 16, 13, 13, skill.gift(rank));
            this.skill = skill;
            this.rank = rank;
        }

        @Override void pressed() {}
        @Override public void playDownSound(net.minecraft.client.sounds.SoundManager sounds) {}

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            boolean has = skills().rank(skill) >= rank, point = rank == Skill.POINT || rank == Skill.SECOND_POINT;
            int colour = point ? Neon.YELLOW : colour(skill.trait);
            Neon.frame(g, Frame.SLOT, getX(), getY(), width, height, has ? Neon.mix(DEEP, colour, 0.35F) : DEEP, Neon.fade(has ? colour : 0xFF43526F, has ? 1 : 0.6F + 0.4F * lit), has ? Neon.fade(colour, 0.25F) : 0);
            Neon.centred(g, Type.SMALL, Component.literal(String.valueOf(rank)), getX() + width / 2F, getY() + 3, has ? Neon.TEXT : Neon.DIM);
            if (isHovered()) say(getX() + 6, getY() + 6, colour, Component.translatable("gui.chromeneon.skills.at", skill.title(), rank), skill.gift(rank), Component.translatable(has ? "gui.chromeneon.skills.yours" : "gui.chromeneon.skills.not_yet").withColor(has ? 0x2EE6DA : 0x8593AC));
        }
    }

    /** One perk in a tree. */
    private class Node extends Neon.Button {
        private final Perk perk;

        Node(Perk perk) {
            super(0, 0, perk.big() ? BIG : SMALL, perk.big() ? BIG : SMALL, perk.title());
            this.perk = perk;
            float column = (wide - 22) / 3F, away = Math.abs(perk.across) == 3 ? column / 2 : Math.abs(perk.across) == 2 ? 42 : perk.row == 3 ? 15 : 23;
            setX(Math.round(left + 18 + column * (perk.column + 0.5F) + Math.signum(perk.across) * away - width / 2F));
            setY(top + ROWS[perk.row] + (perk.across == 0 ? 0 : perk.down * 9) - height / 2);
        }

        float middleX() { return getX() + width / 2F; }
        float middleY() { return getY() + height / 2F; }

        @Override
        void pressed() {
            if (skills().can(perk)) Network.learn(Network.TAKE, perk.ordinal());
            else if (skills().level(perk) < perk.levels) {
                refused = perk;
                refusedAt = Util.getMillis();
                no();
            }
        }

        @Override public void playDownSound(net.minecraft.client.sounds.SoundManager sounds) {}

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            Skills now = skills();
            int x = getX(), y = getY(), colour = colour(perk.trait), level = now.level(perk);
            boolean open = now.open(perk), full = level >= perk.levels, can = now.can(perk), no = refused == perk && Util.getMillis() - refusedAt < 400;
            float bright = level > 0 ? 1 : can ? Neon.pulse(0.55F) : open ? 0.6F : 0.32F;
            Neon.frame(g, perk.big() ? Frame.CHIP : Frame.SLOT, x, y, width, height, level > 0 ? Neon.mix(DEEP, colour, full ? 0.42F : 0.22F) : 0xFF0D121D, no ? Neon.RED : Neon.fade(colour, Math.max(bright, 0.8F * lit)), level > 0 || lit > 0.05F ? Neon.fade(colour, (level > 0 ? 0.28F : 0) + 0.3F * lit) : 0);
            icon(g, "PERK_" + perk.name(), middleX(), middleY(), perk.big() ? 15 : 10.5F, level > 0 ? 0xFFFFFFFF : Neon.mix(open ? Neon.mix(0xFF56657F, colour, 0.75F) : 0xFF56667F, 0xFFFFFFFF, 0.6F * lit));
            if (perk.levels > 1) for (int i = 0; i < perk.levels; i++) Neon.box(g, middleX() - perk.levels * 2.5F + 0.5F + i * 5, y + height + 1.5F, 4, 1.5F, i < level ? colour : OFF);
            if (isHovered()) describe(now, level, full, can, colour);
        }

        private void describe(Skills now, int level, boolean full, boolean can, int colour) {
            List<Component> all = new ArrayList<>();
            all.add(perk.title());
            for (int i = 1; i <= perk.levels; i++) {
                Component about = perk.about(i);
                all.add((perk.levels > 1 ? Component.literal(i + "  ").append(about) : about.copy()).withColor(i <= level ? 0xEAF3FC : i == level + 1 ? 0xB4C2D8 : 0x66758F));
            }
            Component last;
            if (full) last = Component.translatable(now.canReturn(perk) ? "gui.chromeneon.skills.have" : "gui.chromeneon.skills.held").withColor(0x2EE6DA);
            else if (now.trait(perk.trait) < perk.from()) last = Component.translatable("gui.chromeneon.skills.needs", perk.trait.title(), perk.from()).withColor(0xFFB07A);
            else if (!now.open(perk)) {
                var missing = Component.empty();
                for (Perk below : perk.needs()) if (now.level(below) < below.levels) missing.append(missing.getSiblings().isEmpty() ? "" : ", ").append(below.title());
                last = Component.translatable("gui.chromeneon.skills.first", missing).withColor(0xFFB07A);
            } else last = Component.translatable(can ? level > 0 ? "gui.chromeneon.skills.more" : "gui.chromeneon.skills.learn" : "gui.chromeneon.skills.poor").withColor(can ? 0xFCE83A : 0xFFB07A);
            all.add(last);
            say((int) middleX(), (int) middleY(), colour, all.toArray(Component[]::new));
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (event.button() == 1) for (Node node : nodes.values()) if (node.isMouseOver(event.x(), event.y()) && skills().has(node.perk)) {
            if (skills().canReturn(node.perk)) Network.learn(Network.GIVE_BACK, node.perk.ordinal());
            else no();
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        if (CyberHud.SKILLS.matches(key) || minecraft.options.keyInventory.matches(key)) {
            onClose();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override public boolean isPauseScreen() { return false; }
}
