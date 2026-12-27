package com.chromeneon.client.screen;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.CyberHud;
import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.client.weapon.Fittings;
import com.chromeneon.item.AttachmentItem;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Attachment;
import com.chromeneon.weapon.Attachment.Place;
import com.chromeneon.weapon.Build;
import com.chromeneon.weapon.Gun;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/** The gun in your hand from the side, with everything that can be fitted to it below. Click a part you carry to fit it, click it again to take it off. */
public class GunScreen extends Screen {
    private static final int WIDE = 332, TALL = 220, CHIP = 20, STEP = 20, COLUMN = 63, LIST_Y = 126, NOTE_Y = 173, VIEW_X = 112, VIEW_Y = 66, STATS_X = 230;
    private int left, top;
    private Attachment shown = Attachment.RED_DOT, pointed, refused;
    private long refusedAt;
    private final float[] fitted = new float[Attachment.values().length]; // how far each part has slid into place
    private float step;
    private long drawnAt;

    public GunScreen() { super(Component.translatable("gui.chromeneon.gun.title")); }

    private ItemStack held() { return minecraft.player.getMainHandItem(); }
    private Build build() { return Build.of(held()); }

    private int carried(Attachment part) {
        var bag = minecraft.player.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).getItem() instanceof AttachmentItem item && item.part == part) return i;
        return -1;
    }

    private int count(Attachment part) {
        var bag = minecraft.player.getInventory();
        int found = 0;
        for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).getItem() instanceof AttachmentItem item && item.part == part) found += bag.getItem(i).getCount();
        return found;
    }

    @Override
    protected void init() {
        left = (width - WIDE) / 2;
        top = (height - TALL) / 2;
        int[] places = new int[Place.values().length];
        for (Attachment part : Attachment.values()) addRenderableWidget(new Chip(part, places[part.place.ordinal()]++));
        if (build() != null) for (Attachment part : build().parts()) fitted[part.ordinal()] = 1;
    }

    @Override public void tick() { if (build() == null) onClose(); }

    private void refuse(Attachment part) {
        refused = part;
        refusedAt = Util.getMillis();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HACK_FAIL.getHolder().orElseThrow(), 1, 0.35F));
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------------

    /** How large a gun is shown (interface pixels for each unit of its model), and which spot along it is in the middle. */
    private static float[] view(Gun gun) {
        return switch (gun) {
            case PISTOL -> new float[] {5.6F, 6, 7.9F};
            case REVOLVER -> new float[] {5.4F, 4, 8.3F};
            case SMG -> new float[] {4.9F, 5.5F, 8.2F};
            case SHOTGUN -> new float[] {4.9F, 6, 8.6F};
            case SMART_RIFLE -> new float[] {5, 4.5F, 8};
            case SNIPER -> new float[] {3.9F, 0, 9.5F};
        };
    }

    private static float viewX(float[] view, float z) { return VIEW_X - (z - view[1]) * view[0]; }
    private static float viewY(float[] view, float y) { return VIEW_Y - (y - view[2]) * view[0]; }

    /** A picture made by tools/make_arsenal.py: 24 pixels for each unit, with (8, 8) in its middle. */
    private void picture(GuiGraphicsExtractor g, String name, int w, int h, float x, float y, float size, float turn, int colour) {
        g.pose().pushMatrix();
        g.pose().translate(left + x, top + y);
        if (turn != 0) g.pose().rotate(turn);
        g.pose().scale(size / 24);
        g.blit(GuiPipeline.TEXTURED, ChromeNeon.id("textures/gui/gun/" + name + ".png"), -w / 2, -h / 2, 0, 0, w, h, w, h, colour);
        g.pose().popMatrix();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Build build = build();
        if (build == null) return;
        long now = Util.getMillis();
        step = Math.min(200, now - drawnAt) / 1000F;
        drawnAt = now;
        Gun gun = build.gun();
        Neon.frame(g, Frame.PANEL, left, top, WIDE, TALL, Neon.GLASS, 0xFF2B3B55, 0x402EE6DA);
        Neon.box(g, left + 9, top + 8, 1.5F, 9, Neon.CYAN);
        Neon.light(g, left + 9.75F, top + 12.5F, 11, 0x502EE6DA);
        Neon.text(g, Type.TITLE, held().getHoverName(), left + 14, top + 9, Neon.TEXT);
        Component rounds = gun.ammo().getName(new ItemStack(gun.ammo()));
        Neon.text(g, Type.SMALL, rounds, left + WIDE - 12 - Neon.width(Type.SMALL, rounds), top + 10, Neon.DIM);
        Neon.fadeRight(g, left + 9, top + 20.5F, WIDE - 18, 0.5F, Neon.CYAN);
        // A drawing board behind the gun
        Neon.box(g, left + 9, top + 24, 212, 88, 0xFF0B101B);
        for (int i = 1; i < 12; i++) Neon.box(g, left + 9 + i * 17.7F, top + 24, 0.35F, 88, 0xFF141C2C);
        for (int i = 1; i < 5; i++) Neon.box(g, left + 9, top + 24 + i * 17.6F, 212, 0.35F, 0xFF141C2C);
        float[] view = view(gun);
        g.enableScissor(left + 9, top + 24, left + 221, top + 112);
        picture(g, gun.id(), 1280, 480, viewX(view, 8), viewY(view, 8), view[0], 0, 0xFFFFFFFF);
        for (Attachment part : Attachment.values()) {
            float to = fitted[part.ordinal()] = Neon.ease(fitted[part.ordinal()], build.has(part) ? 1 : 0, 14, step);
            Vector3f at = Fittings.spot(gun, part.place);
            if (to < 0.02F || at == null) continue;
            boolean chamber = part.place == Place.CHAMBER;
            float away = (1 - to) * 16;
            picture(g, part.id(), 480, 480, viewX(view, at.z) + (part.place == Place.MUZZLE ? away : 0), viewY(view, at.y) + (part.place == Place.SIGHT ? -away : part.place == Place.BELOW ? away : 0), view[0] * (chamber ? 0.24F : 1), chamber ? (float) Math.PI / 2 : 0, Neon.fade(0xFFFFFFFF, to));
        }
        g.disableScissor();
        // A line from each group of parts to its spot on the gun
        for (Place place : Place.values()) {
            Vector3f at = place == Place.MAGAZINE ? magazine(gun) : Fittings.spot(gun, place);
            boolean any = false, on = false;
            for (Attachment part : Attachment.values()) if (part.place == place) { any |= part.fits(gun); on |= build.has(part); }
            float x = left + 11 + place.ordinal() * COLUMN;
            int colour = on ? Neon.CYAN : any ? 0xFF55698C : 0xFF263248;
            Neon.text(g, Type.SMALL, place.title(), x, top + 116, any ? on ? Neon.CYAN : Neon.TEXT : Neon.FAINT);
            if (!any) { Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.gun.none"), x, top + LIST_Y + 7, 0xFF3A4760); continue; }
            float sx = left + Math.clamp(viewX(view, at.z), 12, 218), sy = top + Math.clamp(viewY(view, at.y), 27, 109), lx = x + 8;
            boolean show = pointed != null ? pointed.place == place : on;
            int line = Neon.fade(colour, show ? 0.9F : 0.35F);
            Neon.line(g, sx, sy, sx, top + 112, 0.6F, line);
            Neon.line(g, sx, top + 112, lx, top + 114.5F, 0.6F, line);
            Neon.shape(g, Shape.DOT, sx - 1.5F, sy - 1.5F, 3, 3, line);
        }
        Neon.box(g, left + 1, top + NOTE_Y - 5, WIDE - 2, 0.5F, 0xFF24314A);
    }

    private static Vector3f magazine(Gun gun) {
        return switch (gun) {
            case PISTOL -> new Vector3f(8, 2.5F, 12.5F);
            case SHOTGUN -> new Vector3f(8, 8.8F, 1);
            case SMART_RIFLE -> new Vector3f(8, 5, 7);
            case SMG -> new Vector3f(8, 4, 4.5F);
            case REVOLVER -> new Vector3f(8, 9.2F, 7.2F);
            case SNIPER -> new Vector3f(8, 6, 7.2F);
        };
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        pointed = null;
        super.extractRenderState(g);
        if (build() == null) return;
        stats(g);
        note(g, pointed == null ? shown : pointed);
    }

    /** What the gun can do now, and what would change with the part under the mouse. */
    private void stats(GuiGraphicsExtractor g) {
        Build now = build(), then = now;
        if (pointed != null && pointed.fits(now.gun())) {
            List<Attachment> parts = new ArrayList<>(now.parts());
            if (!parts.remove(pointed)) {
                parts.removeIf(part -> part.place == pointed.place);
                parts.add(pointed);
            }
            then = new Build(now.gun(), parts);
        }
        String[] names = {"damage", "rounds", "range", "reload", "recoil", "hip", "aimed"};
        float[] a = numbers(now), b = numbers(then);
        for (int i = 0; i < names.length; i++) {
            float y = top + 27 + i * 12.2F;
            boolean changes = Math.abs(a[i] - b[i]) > 0.004F, better = i < 3 == b[i] > a[i];
            Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.gun." + names[i]), left + STATS_X, y, Neon.DIM);
            String value = write(i, now.gun(), b[i]);
            Neon.text(g, Type.BODY, value, left + WIDE - 12 - Neon.width(Type.BODY, value), y - 1, changes ? better ? Neon.GREEN : 0xFFFF7A5A : Neon.TEXT);
            Neon.box(g, left + STATS_X, y + 9, WIDE - STATS_X - 12, 0.4F, 0xFF1C2639);
        }
    }

    private static float[] numbers(Build build) {
        Gun gun = build.gun();
        return new float[] {gun.damage * build.damage(), build.magazine(), gun.full * build.reach(), gun == Gun.SHOTGUN ? Gun.SHELL_EACH / 20F : build.reload() / 20, build.recoil() * 100, build.spread(false), build.spread(true)};
    }

    private static String write(int row, Gun gun, float value) {
        String number = row == 1 || row == 2 || row == 4 ? String.valueOf(Math.round(value)) : String.format(java.util.Locale.ROOT, row == 6 ? "%.2f" : "%.1f", value);
        return switch (row) {
            case 0 -> gun.pellets > 1 ? gun.pellets + " x " + number : number;
            case 2 -> number + " m";
            case 3 -> number + " s";
            case 4 -> number + "%";
            case 5, 6 -> number + "°";
            default -> number;
        };
    }

    private void note(GuiGraphicsExtractor g, Attachment part) {
        int x = left + 10, y = top + NOTE_Y, colour = 0xFF000000 | part.colour;
        Neon.frame(g, Frame.CHIP, x, y + 1, 36, 36, 0xFF0E1420, Neon.fade(colour, 0.8F), Neon.fade(colour, 0.35F));
        g.pose().pushMatrix();
        g.pose().translate(x + 18, y + 19);
        g.pose().scale(1.75F);
        g.item(AttachmentItem.of(part), -8, -8);
        g.pose().popMatrix();
        Neon.text(g, Type.TITLE, part.title(), x + 43, y, colour);
        Neon.text(g, Type.SMALL, part.about(), x + 43, y + 12.5F, Neon.TEXT);
        Neon.text(g, Type.SMALL, part.price(), x + 43, y + 21, 0xFFFFB07A);
        boolean on = build().has(part), fits = part.fits(build().gun());
        Component line = Component.translatable("gui.chromeneon.gun." + (on ? "on" : !fits ? "wrong" : count(part) > 0 ? "fit" : part.rare() ? "rare" : "make"));
        Neon.text(g, Type.SMALL, line, x + 43, y + 31, on ? Neon.CYAN : !fits ? Neon.RED : count(part) > 0 ? Neon.YELLOW : Neon.DIM);
    }

    /** One part in the list. */
    private class Chip extends Neon.Button {
        private final Attachment part;

        Chip(Attachment part, int place) {
            super(left + 11 + part.place.ordinal() * COLUMN + place % 3 * STEP, top + LIST_Y + place / 3 * STEP, CHIP - 1, CHIP - 1, part.title());
            this.part = part;
        }

        @Override
        void pressed() {
            shown = part;
            if (build() == null) return;
            int bag = carried(part);
            if (build().has(part)) Network.fit(Network.SLOT_OUT, part.ordinal());
            else if (bag < 0 || !part.fits(build().gun())) refuse(part);
            else Network.fit(Network.SLOT_IN, bag);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            if (build() == null || !part.fits(build().gun())) return;
            light(isHighlighted());
            if (isHovered()) pointed = part;
            int x = getX(), y = getY(), have = count(part), colour = 0xFF000000 | part.colour;
            boolean on = build().has(part), mine = on || have > 0, no = refused == part && Util.getMillis() - refusedAt < 400;
            Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.mix(0xFF0E1420, colour, on ? 0.26F : 0.1F * lit), no ? Neon.RED : mine ? Neon.fade(colour, on ? 1 : 0.6F + 0.4F * lit) : 0xFF263248, on ? Neon.fade(colour, 0.5F) : 0);
            g.item(AttachmentItem.of(part), x + 1, y + 1);
            if (!mine) Neon.box(g, x + 1, y + 1, width - 2, height - 2, Neon.fade(0xFF0B0F19, 0.66F - 0.3F * lit));
            if (have > 0) {
                Component number = Component.literal(String.valueOf(have));
                float wide = Neon.width(Type.SMALL, number);
                Neon.frame(g, Frame.SLOT, x + width - wide - 2.5F, y + height - 7.5F, wide + 3, 8, 0xF00B0F19, 0, 0);
                Neon.text(g, Type.SMALL, number, x + width - wide - 1, y + height - 6.5F, Neon.YELLOW);
            }
        }
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        if (CyberHud.PARTS.matches(key) || minecraft.options.keyInventory.matches(key)) {
            onClose();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override public boolean isPauseScreen() { return false; }
}
