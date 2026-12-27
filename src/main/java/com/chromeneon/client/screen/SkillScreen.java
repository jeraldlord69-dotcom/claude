package com.chromeneon.client.screen;

import com.chromeneon.client.CyberHud;
import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.cyberware.Augment;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Hack;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Perk;
import com.chromeneon.cyberware.Skill;
import com.chromeneon.cyberware.Skills;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Attachment;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Your Street Cred on top, your five skills next to each other with their perks below them, and what the chosen perk does. Click a perk to read about it, click it again to learn it. */
public class SkillScreen extends Screen {
    private static final int WIDE = 336, TALL = 226, COLUMN = 63, ROW = 19, CHIP = 18, PERKS_Y = 59, NOTE_Y = 180;
    private int left, top;
    private Perk chosen = Perk.THICK_SKIN, refused;
    private long refusedAt, sure, drawnAt;
    private final float[] shownPart = new float[Skill.values().length];
    private float shownCred;

    public SkillScreen() { super(Component.translatable("gui.chromeneon.skills.title")); }

    private static Skills skills() { return Cyberware.shown.skills; }

    @Override
    protected void init() {
        left = (width - WIDE) / 2;
        top = (height - TALL) / 2;
        for (Skill skill : Skill.values()) {
            List<Perk> perks = Perk.of(skill);
            for (int i = 0; i < perks.size(); i++) addRenderableWidget(new Chip(perks.get(i), left + 11 + skill.ordinal() * COLUMN + (i % 2 == 0 ? 8 : 32), top + PERKS_Y + i * ROW));
        }
        addRenderableWidget(new Forget());
    }

    private static ItemStack icon(Perk perk) {
        Item item = switch (perk) {
            case THICK_SKIN -> Items.ARMADILLO_SCUTE;
            case SECOND_WIND -> Items.GOLDEN_APPLE;
            case HARD_KNUCKLES -> implant(ImplantType.GORILLA_ARMS, 3);
            case BUCKSHOT -> ModItems.SHOTGUN_SHELLS.get();
            case STUBBORN -> Items.IRON_CHESTPLATE;
            case HEAVYWEIGHT -> Items.ANVIL;
            case LIGHT_FEET -> Items.FEATHER;
            case CAT_LANDING -> Items.SLIME_BALL;
            case MOMENTUM -> ModItems.KATANA.get();
            case RHYTHM -> ModItems.SMG.get();
            case SIDESTEP -> Items.RABBIT_FOOT;
            case QUICK_RECOVERY -> Items.CLOCK;
            case FAST_HANDS -> ModItems.TECH_BENCH.get();
            case SCAVENGER -> Items.BUNDLE;
            case SPARE_ROUNDS -> ModItems.PISTOL_ROUNDS.get();
            case STEADY_SURGEON -> ModItems.RIPPERDOC_CHAIR.get();
            case LUCKY_SALVAGE -> Items.EMERALD;
            case BUILT_FOR_CHROME -> implant(ImplantType.TITANIUM_BONES, 5);
            case SPARE_MEMORY -> ModItems.AUGMENTS.get(Augment.SPARE_RAM).get();
            case FAST_BUS -> Items.REDSTONE;
            case SALVAGED_CODE -> ModItems.HACKS.get(Hack.MEMORY_TAP).get();
            case LONG_LOOK -> implant(ImplantType.KIROSHI, 5);
            case DEEP_ROOTS -> ModItems.HACKS.get(Hack.BRAIN_WORM).get();
            case ROOT_ACCESS -> implant(ImplantType.CYBERDECK, 5);
            case SOFT_STEPS -> Items.LEATHER_BOOTS;
            case STEADY_BREATH -> ModItems.ATTACHMENTS.get(Attachment.RED_DOT).get();
            case HEADHUNTER -> ModItems.REVOLVER.get();
            case COLD_BLOOD -> Items.BLUE_ICE;
            case FINISHER -> ModItems.SNIPER.get();
            case FIRST_STRIKE -> Items.ENDER_EYE;
        };
        return new ItemStack(item);
    }

    private static Item implant(ImplantType type, int tier) { return ModItems.IMPLANTS.get(type).get(tier - 1).get(); }

    // ---- Drawing -----------------------------------------------------------------------------------------------------

    private void bar(GuiGraphicsExtractor g, float x, float y, float w, float h, float part, int colour) {
        Neon.box(g, x, y, w, h, 0xFF172033);
        if (part <= 0.003F) return;
        Neon.box(g, x, y, w * part, h, colour);
        Neon.light(g, x + w * part, y + h / 2, 5, Neon.fade(colour, 0.45F));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Skills now = skills();
        long time = Util.getMillis();
        float step = Math.min(200, time - drawnAt) / 1000F;
        drawnAt = time;
        Neon.frame(g, Frame.PANEL, left, top, WIDE, TALL, Neon.GLASS, 0xFF2B3B55, 0x402EE6DA);
        Neon.box(g, left + 9, top + 8, 1.5F, 9, Neon.YELLOW);
        Neon.light(g, left + 9.75F, top + 12.5F, 11, 0x50FCE83A);
        // Street Cred
        Component title = Component.translatable("gui.chromeneon.skills.cred");
        Neon.text(g, Type.TITLE, title, left + 14, top + 9, Neon.TEXT);
        float x = left + 18 + Neon.width(Type.TITLE, title);
        String cred = String.valueOf(now.cred());
        Neon.text(g, Type.TITLE, cred, x, top + 9, Neon.YELLOW);
        x += Neon.width(Type.TITLE, cred) + 6;
        int points = now.points();
        Component free = Component.translatable(points == 1 ? "gui.chromeneon.skills.point" : "gui.chromeneon.skills.points", points);
        float end = left + WIDE - 12 - Neon.width(Type.BODY, free);
        Neon.text(g, Type.BODY, free, end, top + 9.5F, points > 0 ? Neon.fade(Neon.YELLOW, Neon.pulse(0.6F)) : Neon.DIM);
        shownCred = Neon.ease(shownCred, now.credPart(), 9, step);
        bar(g, x, top + 11.5F, end - x - 8, 3, shownCred, Neon.YELLOW);
        Neon.fadeRight(g, left + 9, top + 22, WIDE - 18, 0.5F, Neon.YELLOW);

        for (Skill skill : Skill.values()) {
            int i = skill.ordinal(), colour = 0xFF000000 | skill.colour, level = now.level(skill);
            float cx = left + 11 + i * COLUMN;
            Neon.box(g, cx, top + 27, COLUMN - 5, NOTE_Y - 33, 0xFF0D1320);
            Neon.box(g, cx, top + 27, COLUMN - 5, 0.7F, Neon.fade(colour, 0.8F));
            Neon.fitted(g, Type.BODY, skill.title().getString(), cx + 3, top + 31, 40, Neon.TEXT, false);
            String number = String.valueOf(level);
            Neon.text(g, Type.TITLE, number, cx + COLUMN - 9 - Neon.width(Type.TITLE, number), top + 30.5F, colour);
            shownPart[i] = Neon.ease(shownPart[i], now.part(skill), 9, step);
            bar(g, cx + 3, top + 44, COLUMN - 11, 2, shownPart[i], colour);
            Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.skills.bonus", level), cx + 3, top + 48.5F, level > 0 ? Neon.DIM : Neon.FAINT);
            // The way from perk to perk, bright as far as you have come
            for (int row = 0; row < 5; row++) {
                List<Perk> perks = Perk.of(skill);
                boolean open = level >= perks.get(row + 1).from;
                float ax = cx + (row % 2 == 0 ? 8 : 32) + CHIP / 2F, bx = cx + (row % 2 == 0 ? 32 : 8) + CHIP / 2F, y = top + PERKS_Y + row * ROW + CHIP / 2F;
                Neon.line(g, ax, y, bx, y + ROW, 0.8F, open ? Neon.fade(colour, 0.75F) : 0xFF22304A);
            }
        }
        Neon.box(g, left + 1, top + NOTE_Y - 3, WIDE - 2, 0.5F, 0xFF24314A);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        note(g);
    }

    private void note(GuiGraphicsExtractor g) {
        Skills now = skills();
        Perk perk = chosen;
        int x = left + 10, y = top + NOTE_Y + 1, colour = 0xFF000000 | perk.skill.colour;
        Neon.frame(g, Frame.CHIP, x, y + 1, 36, 36, 0xFF0E1420, Neon.fade(colour, 0.8F), Neon.fade(colour, 0.35F));
        g.pose().pushMatrix();
        g.pose().translate(x + 18, y + 19);
        g.pose().scale(1.75F);
        g.item(icon(perk), -8, -8);
        g.pose().popMatrix();
        Neon.text(g, Type.TITLE, perk.title(), x + 43, y, colour);
        int row = 0;
        for (var line : Neon.split(Type.SMALL, perk.about(), 268)) if (row < 2) Neon.text(g, line, x + 43, y + 12 + row++ * 8, Neon.TEXT);
        boolean has = now.has(perk), can = now.can(perk);
        Component line = has ? Component.translatable("gui.chromeneon.skills.known") : now.level(perk.skill) < perk.from ? Component.translatable("gui.chromeneon.skills.needs", perk.skill.title(), perk.from, perk.skill.about())
                : can ? Component.translatable(perk.price() == 1 ? "gui.chromeneon.skills.learn" : "gui.chromeneon.skills.learn2") : Component.translatable(perk.price() == 1 ? "gui.chromeneon.skills.poor" : "gui.chromeneon.skills.poor2");
        Neon.text(g, Type.SMALL, line, x + 43, y + 30, has ? Neon.CYAN : can ? Neon.YELLOW : 0xFFFFB07A);
    }

    /** One perk. */
    private class Chip extends Neon.Button {
        private final Perk perk;

        Chip(Perk perk, int x, int y) {
            super(x, y, CHIP, CHIP, perk.title());
            this.perk = perk;
        }

        @Override
        void pressed() {
            boolean again = chosen == perk;
            chosen = perk;
            if (!again || skills().has(perk)) return;
            if (skills().can(perk)) Network.learn(perk.ordinal());
            else {
                refused = perk;
                refusedAt = Util.getMillis();
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HACK_FAIL.getHolder().orElseThrow(), 1, 0.35F));
            }
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted());
            Skills now = skills();
            int x = getX(), y = getY(), colour = 0xFF000000 | perk.skill.colour;
            boolean has = now.has(perk), can = now.can(perk), open = now.level(perk.skill) >= perk.from, no = refused == perk && Util.getMillis() - refusedAt < 400;
            float bright = has ? 1 : can ? Neon.pulse(0.45F) : open ? 0.5F : 0.16F;
            bright = Math.max(bright, chosen == perk ? 0.85F : lit * 0.7F);
            Neon.frame(g, Frame.CHIP, x, y, width, height, has ? Neon.mix(0xFF0E1420, colour, 0.34F) : 0xFF0E1420, no ? Neon.RED : Neon.fade(colour, bright), has || chosen == perk ? Neon.fade(colour, 0.45F) : 0);
            g.item(icon(perk), x + 1, y + 1);
            if (has) return;
            Neon.box(g, x + 1, y + 1, width - 2, height - 2, Neon.fade(0xFF0B0F19, (open ? 0.25F : 0.55F) - 0.25F * lit));
            if (open) return;
            String number = String.valueOf(perk.from);
            float wide = Neon.width(Type.SMALL, number);
            Neon.frame(g, Frame.SLOT, x + width - wide - 2.5F, y + height - 7.5F, wide + 3, 8, 0xF00B0F19, 0, 0);
            Neon.text(g, Type.SMALL, number, x + width - wide - 1, y + height - 6.5F, 0xFF9FB0CC);
        }
    }

    /** Gives all points back. Asks once more first. */
    private class Forget extends Neon.Button {
        Forget() { super(left + WIDE - 90, top + NOTE_Y + 1, 80, 9, Component.translatable("gui.chromeneon.skills.forget", Skills.FORGET_PRICE)); }

        @Override
        void pressed() {
            if (Util.getMillis() - sure < 3000) {
                Network.learn(Network.FORGET);
                sure = 0;
            } else sure = Util.getMillis();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            visible = active = true;
            if (skills().spent() == 0) { active = false; return; }
            light(isHighlighted());
            boolean asking = Util.getMillis() - sure < 3000, can = minecraft.player.hasInfiniteMaterials() || minecraft.player.experienceLevel >= Skills.FORGET_PRICE;
            Component text = asking ? Component.translatable("gui.chromeneon.skills.sure") : getMessage();
            Neon.text(g, Type.SMALL, text, getX() + width - Neon.width(Type.SMALL, text), getY() + 1, asking ? Neon.RED : can ? Neon.mix(Neon.DIM, Neon.TEXT, lit) : Neon.FAINT);
        }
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
