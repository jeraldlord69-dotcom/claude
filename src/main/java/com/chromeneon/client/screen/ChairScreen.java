package com.chromeneon.client.screen;

import static com.chromeneon.cyberware.BodySystem.*;

import com.chromeneon.ChromeNeon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.client.CyberHud;
import com.chromeneon.cyberware.BodySystem;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.menu.ChairMenu;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/** The Ripperdoc Chair screen: an x-ray of you in the middle, wired up to the implant slots on both sides. */
public class ChairScreen extends AbstractContainerScreen<ChairMenu> {
    private static final Identifier SHEET = ChromeNeon.id("textures/gui/cyberware.png"), BACKDROP = ChromeNeon.id("textures/gui/cyberware_backdrop.png");
    private static final int SLOT = 20, STEP = 21, RED = 0xFFFF5448, SOFT_RED = 0xFFFF8A78, DARK_RED = 0xFF7A1E2A, TEAL = 0xFF5FA8A0;
    /** Each row holds a system on the left and one on the right. Null leaves a gap. */
    private static final BodySystem[][] ROWS = {{CORTEX, OPERATING_SYSTEM}, {EYES, null}, {HEART, SKELETON}, {IMMUNE, HANDS}, {NERVES, ARMS}, {SKIN, LEGS}};

    /** Where a group of slots sits. The cable leaves from its inner edge. */
    private record Group(BodySystem system, boolean left, int row, int x, int y) {
        int inner() { return left ? x + system.slots * STEP + 1 : x - 3; }
    }

    private final Map<BodySystem, Group> groups = new EnumMap<>(BodySystem.class);
    private final BodyView body = new BodyView();
    private final long opened = Util.getMillis();
    private long lastFrame = opened;
    private boolean labelsBeside;
    private int gap;
    private BodySystem chosen, pointedAt;
    private int chosenSlot;
    private int seen; // changes whenever your inventory or body does, so the list of choices stays right
    private int preview = -1; // your Humanity limit if you take the choice you are pointing at
    private Panel panel;
    private float turn, turnGoal;

    public ChairScreen(ChairMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        groups.clear();
        int areaWidth = Math.min(width, 520), areaHeight = Math.min(height, 300), top = (height - areaHeight) / 2, middle = width / 2;
        labelsBeside = areaWidth >= 400;
        // The widest group on the left decides how much room is left for the body
        gap = labelsBeside ? areaWidth / 2 - 2 * STEP - 92 : areaWidth / 2 - 3 * STEP - 8;
        int first = top + (labelsBeside ? 28 : 34), pitch = (areaHeight - (labelsBeside ? 52 : 58)) / ROWS.length;
        for (int row = 0; row < ROWS.length; row++) {
            for (int side = 0; side < 2; side++) {
                BodySystem system = ROWS[row][side];
                if (system == null) continue;
                int x = side == 0 ? middle - gap - system.slots * STEP : middle + gap, y = first + row * pitch;
                groups.put(system, new Group(system, side == 0, row, x, y));
                for (int i = 0; i < system.slots; i++) addRenderableWidget(new Slot(system, i, x + i * STEP, y));
            }
        }
        body.centreX = middle;
        body.scale = Math.min((areaHeight - 82) / 35F, gap / 13.5F); // leaves room for the Humanity bar above the head
        body.centreY = top + 43 + (areaHeight - 74) / 2F;
        openPanel();
    }

    private static Cyberware mine() { return Cyberware.shown; }

    /** Every item you carry that goes into this part of the body. */
    private List<Integer> carried(BodySystem system) {
        List<Integer> found = new ArrayList<>();
        var inventory = minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).getItem() instanceof ImplantItem implant && implant.type.system == system) found.add(i);
        found.sort((a, b) -> ((ImplantItem) inventory.getItem(b).getItem()).tier.compareTo(((ImplantItem) inventory.getItem(a).getItem()).tier));
        return found;
    }

    /** The box next to the chosen slot, with what you can do there. */
    private void openPanel() {
        panel = null;
        if (chosen == null) return;
        Group group = groups.get(chosen);
        ItemStack fitted = mine().get(chosen, chosenSlot);
        List<Integer> choices = carried(chosen);
        int rows = Math.min(4, choices.size()) + (fitted.isEmpty() ? 0 : 1), wide = Math.min(148, width / 2 - 8);
        List<FormattedCharSequence> note = new ArrayList<>();
        if (rows == 0) {
            boolean exists = Arrays.stream(ImplantType.values()).anyMatch(type -> type.system == chosen);
            note.addAll(font.split(Component.translatable(exists ? "gui.chromeneon.chair.none" : "gui.chromeneon.chair.soon"), wide - 12));
            if (exists) note.addAll(font.split(Component.translatable("gui.chromeneon.chair.make"), wide - 12));
        }
        int tall = 17 + rows * 21 + note.size() * 10 + (rows == 0 ? 3 : 0), x = group.left ? group.inner() + 4 : group.inner() - 4 - wide;
        int y = Math.clamp(group.y - 4, 24, height - 24 - tall);
        panel = new Panel(x, y, wide, tall, note);
        int row = 0;
        if (!fitted.isEmpty()) addRenderableWidget(new Choice(x + 4, y + 15 + row++ * 21, wide - 8, fitted, -1));
        for (int i = 0; i < Math.min(4, choices.size()); i++) addRenderableWidget(new Choice(x + 4, y + 15 + row++ * 21, wide - 8, minecraft.player.getInventory().getItem(choices.get(i)), choices.get(i)));
    }

    private record Panel(int x, int y, int width, int height, List<FormattedCharSequence> note) {}

    private int fingerprint() {
        int sum = mine().limit();
        for (BodySystem system : BodySystem.values()) {
            for (int i = 0; i < system.slots; i++) sum = sum * 31 + ItemStack.hashItemAndComponents(mine().get(system, i));
            for (int i : carried(system)) sum = sum * 31 + i * 7 + ItemStack.hashItemAndComponents(minecraft.player.getInventory().getItem(i));
        }
        return sum;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int now = fingerprint();
        if (now != seen) {
            seen = now;
            rebuildWidgets();
        }
    }

    private float seconds() { return (Util.getMillis() - opened) / 1000F; }
    private BodySystem focus() { return pointedAt != null ? pointedAt : chosen; }
    /** Slots light up one row after another when the screen opens. */
    private boolean arrived(int row) { return seconds() > 0.25F + row * 0.09F; }

    /** How far the body turns to show this part of it best. */
    private static float bestTurn(BodySystem system) {
        return switch (system) {
            case NERVES, OPERATING_SYSTEM -> Mth.PI * 0.86F;
            case CORTEX, EYES -> 0.3F;
            case SKELETON, HANDS, ARMS -> -0.45F;
            case SKIN, LEGS -> 0.4F;
            default -> 0;
        };
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        float seconds = seconds(), step = Math.min(0.1F, (Util.getMillis() - lastFrame) / 1000F);
        lastFrame = Util.getMillis();
        boolean calm = ClientConfig.calm();
        pointedAt = null;
        preview = -1;
        for (var child : children()) if (child instanceof Choice choice && choice.isHighlighted()) preview = choice.limitAfter();
        for (var child : children()) if (child instanceof Slot slot && slot.pointedAt()) pointedAt = slot.system;

        // Enlarged in whole steps only, so its pixels stay even
        int zoom = Math.max(1, Math.max(Mth.ceil(width / 640F), Mth.ceil(height / 360F)));
        g.blit(GuiPipeline.TEXTURED, BACKDROP, 0, 0, 320 - width / 2F / zoom, 180 - height / 2F / zoom, width, height, Mth.ceil(width / (float) zoom), Mth.ceil(height / (float) zoom), 640, 360);
        frame(g);

        turn += (turnGoal - turn) * (1 - (float) Math.exp(-step * 7));
        body.turn = turn + 0.16F * Mth.sin(seconds * 0.6F);
        body.breathe(seconds);
        BodySystem focus = focus();
        body.wallRing(g, body.scale * 31, seconds * 0.05F, 0x3CFF5448);
        body.wallRing(g, body.scale * 20, -seconds * 0.09F, 0x30FF5448);
        body.floorRing(g, 27, seconds * 0.25F, 0x90FF6A50);
        body.floorRing(g, 16, -seconds * 0.4F, 0x60FFB060);
        ceilingCables(g, seconds, calm, Math.clamp((seconds - 0.5F) / 0.9F, 0, 1));
        for (Group group : groups.values()) cable(g, group, focus, seconds, calm, false);

        // The scan builds you up from head to toe
        float built = Math.clamp((seconds - 0.15F) / 0.9F, 0, 1);
        int from = (int) (body.centreY - body.scale * 19), to = (int) (body.centreY + body.scale * 19), line = (int) Mth.lerp(built, from, to);
        if (minecraft.player != null) {
            g.enableScissor(0, 0, width, line);
            body.draw(g, minecraft.player, focus, calm ? 0.8F : 0.78F + 0.16F * Mth.sin(seconds * 2.6F));
            g.disableScissor();
        }
        int wide = (int) (body.scale * 11);
        if (built < 1) {
            g.fill(width / 2 - wide, line, width / 2 + wide, line + 1, 0xFFFFD0B0);
            g.fillGradient(width / 2 - wide, line - 14, width / 2 + wide, line, 0x00FF5448, 0x60FF5448);
        }
        for (Group group : groups.values()) cable(g, group, focus, seconds, calm, true);

        for (Group group : groups.values()) if (arrived(group.row)) label(g, group, focus);
        vitals(g);
        humanity(g);
        if (panel != null) {
            g.fill(panel.x + 1, panel.y, panel.x + panel.width - 1, panel.y + panel.height, RED);
            g.fill(panel.x, panel.y + 1, panel.x + panel.width, panel.y + panel.height - 1, RED);
            g.fill(panel.x + 1, panel.y + 1, panel.x + panel.width - 1, panel.y + panel.height - 1, 0xF8160810);
            g.fill(panel.x + 1, panel.y + 1, panel.x + panel.width - 1, panel.y + 13, 0xFF4A101A);
            Neon.label(g, chosen.title().getString(), panel.x + 5, panel.y + 3, panel.width - 10, 0xFFFFD0C0);
            for (int i = 0; i < panel.note.size(); i++) g.text(font, panel.note.get(i), panel.x + 6, panel.y + 17 + i * 10, 0xFFD0B0B4, false);
        }
    }

    /** Your Humanity and its limit. Shows what would change while you point at a choice. */
    private void humanity(GuiGraphicsExtractor g) {
        int wide = 120, x = width / 2 - wide / 2, y = 24, limit = mine().limit(), have = (int) mine().humanity;
        Component word = Component.translatable("gui.chromeneon.chair.humanity");
        String numbers = have + " / " + limit + (preview >= 0 && preview != limit ? " > " + preview : "");
        g.text(font, word, x, y, 0xFFB04440, false);
        g.text(font, numbers, x + wide - font.width(numbers), y, preview >= 0 && preview < limit ? 0xFFFFB060 : 0xFFFFE0C0, false);
        g.fill(x, y + 10, x + wide, y + 15, 0xFF2A0C14);
        int end = wide * limit / 100, now = wide * have / 100;
        g.fill(x, y + 10, x + end, y + 15, 0xFF5A2A30);
        g.fill(x, y + 10, x + now, y + 15, CyberHud.colour(mine()));
        if (preview >= 0 && preview < limit) g.fill(x + wide * preview / 100, y + 10, x + end, y + 15, 0xFFFF8A3A);
        if (preview > limit) g.fill(x + end, y + 10, x + wide * preview / 100, y + 15, 0xFF4AD08A);
        for (int i = end + 1; i < wide; i += 3) if (preview <= limit || i > wide * preview / 100) g.fill(x + i, y + 11, x + i + 1, y + 14, 0xFF6A2030);
    }

    /** Title and the corner pieces around the edge of the screen. */
    private void frame(GuiGraphicsExtractor g) {
        Component name = Component.translatable("gui.chromeneon.chair.title");
        int half = font.width(name) / 2 + 12, middle = width / 2;
        g.fill(6, 6, middle - half, 7, DARK_RED);
        g.fill(middle + half, 6, width - 6, 7, DARK_RED);
        g.fill(6, height - 7, middle - 78, height - 6, DARK_RED);
        g.fill(middle + 78, height - 7, width - 6, height - 6, DARK_RED);
        for (int i = 0; i < 4; i++) g.fill(middle - half + i, 6 + i * 3, middle + half - i, 9 + i * 3, 0xFF4A101A); // the title plate, stepped like stairs
        g.fill(middle - half, 6, middle + half, 7, RED);
        g.text(font, name, middle - font.width(name) / 2, 9, SOFT_RED, false);
        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? 6 : width - 9, in = side == 0 ? 1 : -1;
            for (int y : new int[] {6, height - 21}) g.fill(x, y, x + 3, y + 15, RED);
            for (int i = 0; i < 6; i++) g.fill(x + in * (6 + i * 4), height - 12, x + in * (6 + i * 4) + 3, height - 12 + 3, i < 4 ? DARK_RED : RED);
        }
        if (labelsBeside) Neon.label(g, Component.translatable("gui.chromeneon.chair.hint").getString(), 40, height - 16, 70, 0xFF8A3A40);
    }

    private void label(GuiGraphicsExtractor g, Group group, BodySystem focus) {
        boolean on = focus == group.system;
        ItemStack fitted = ItemStack.EMPTY;
        for (int i = 0; i < group.system.slots && fitted.isEmpty(); i++) fitted = mine().get(group.system, i);
        String name = group.system.title().getString(), empty = fitted.isEmpty() ? Component.translatable("gui.chromeneon.chair.empty").getString() : fitted.getHoverName().getString();
        int second = fitted.getItem() instanceof ImplantItem implant ? 0xFF000000 | implant.tier.colour : on(focus, group) ? 0xFFA8E8E0 : TEAL;
        int colour = on ? 0xFFFFE0C0 : focus == null ? RED : 0xFFB04440;
        if (labelsBeside) {
            int x = group.left ? group.x - 4 : group.x + group.system.slots * STEP + 3, room = group.left ? x - (width - Math.min(width, 520)) / 2 - 5 : 92;
            Neon.label(g, name, group.left ? x - Neon.labelWidth(name, room) : x, group.y + 1, room, colour);
            Neon.label(g, empty, group.left ? x - Neon.labelWidth(empty, room) : x, group.y + 11, room, second);
        } else {
            int room = 3 * STEP + 6, end = group.x + group.system.slots * STEP - 1;
            Neon.label(g, name, group.left ? end - Neon.labelWidth(name, room) : group.x, group.y - 9, room, colour);
        }
    }

    private static boolean on(BodySystem focus, Group group) { return focus == group.system; }

    /** Hearts, food and armour, using the game's own pictures. */
    private void vitals(GuiGraphicsExtractor g) {
        var player = minecraft.player;
        if (player == null) return;
        String[] values = {Mth.ceil(player.getHealth()) + "/" + Mth.ceil(player.getMaxHealth()), player.getFoodData().getFoodLevel() + "/20", player.getArmorValue() + "/20"};
        String[][] icons = {{"hud/heart/container", "hud/heart/full"}, {"hud/food_empty", "hud/food_full"}, {"hud/armor_empty", "hud/armor_full"}};
        int total = 0;
        for (String value : values) total += 11 + font.width(value) + 10;
        int x = width / 2 - (total - 10) / 2, y = height - 14;
        for (int i = 0; i < 3; i++) {
            for (String icon : icons[i]) g.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace(icon), x, y, 9, 9);
            g.text(font, values[i], x + 11, y + 1, Neon.TEXT, true);
            x += 21 + font.width(values[i]);
        }
    }

    private void cable(GuiGraphicsExtractor g, Group group, BodySystem focus, float seconds, boolean calm, boolean near) {
        if (!arrived(group.row)) return;
        Vector3f socket = body.socket(group.system);
        if (socket.z > 0 != near) return;
        boolean on = focus == group.system;
        int x = group.inner(), y = group.y + SLOT / 2, pull = Math.abs((int) socket.x - x) / 2;
        int colour = on ? 0xFFFFC890 : focus == null ? 0xFF9C2A34 : 0xFF501822;
        float grown = Math.clamp((seconds - 0.25F - group.row * 0.09F) / 0.4F, 0, 1);
        curve(g, x, y, group.left ? x + pull : x - pull, y, group.left ? socket.x - pull * 0.7F : socket.x + pull * 0.7F, socket.y + 8, socket.x, socket.y, grown, colour,
                (seconds * (calm ? 0.25F : 0.5F) + group.system.ordinal() * 0.37F) % 1, on ? 0xFFFFFFFF : focus == null ? 0xFFFF9A6A : 0xFF8A3A3C);
        g.fill(x - 1, y - 1, x + 2, y + 2, colour);
        if (grown == 1) {
            int sx = Math.round(socket.x), sy = Math.round(socket.y);
            g.fill(sx - 2, sy - 2, sx + 2, sy + 2, 0xFF2A0810);
            g.fill(sx - 1, sy - 1, sx + 1, sy + 1, on ? 0xFFFFFFFF : 0xFFFF7A5A);
        }
    }

    /** Loose cables hanging from the ceiling into the back of the head and shoulders. */
    private void ceilingCables(GuiGraphicsExtractor g, float seconds, boolean calm, float grown) {
        Vector3f neck = body.socket(OPERATING_SYSTEM), spine = body.socket(NERVES);
        float s = body.scale;
        for (int i = 0; i < 6; i++) {
            float side = i % 2 == 0 ? -1 : 1, far = 5 + i * 2.6F, sway = calm ? 0 : Mth.sin(seconds * 0.8F + i) * 2;
            Vector3f end = i < 4 ? neck : spine;
            curve(g, body.centreX + side * far * s * 0.8F, 18, body.centreX + side * far * s + sway, 18 + s * 9, end.x + side * s * (4 + i), end.y - s * 6 + sway, end.x + side * i * 0.4F, end.y, grown,
                    i % 3 == 0 ? 0xFF6A1C28 : 0xFF3C1420, (seconds * 0.3F + i * 0.21F) % 1, 0xFFC04A40);
        }
    }

    /** A cable made of square pixels, following a smooth curve, with a spark of light running along it. */
    private static void curve(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, float length, int colour, float spark, int sparkColour) {
        int steps = 28, px = Math.round(x0), py = Math.round(y0);
        for (int i = 1; i <= steps * length; i++) {
            float t = i / (float) steps, r = 1 - t, a = r * r * r, b = 3 * r * r * t, c = 3 * r * t * t, d = t * t * t;
            int x = Math.round(a * x0 + b * x1 + c * x2 + d * x3), y = Math.round(a * y0 + b * y1 + c * y2 + d * y3);
            // One run across and one down, so there are never gaps
            boolean flat = Math.abs(x - px) >= Math.abs(y - py);
            int cornerX = flat ? x : px, cornerY = flat ? py : y;
            if (flat && y != py) cornerX = (px + x) / 2;
            if (!flat && x != px) cornerY = (py + y) / 2;
            int tint = Math.abs(t - spark) < 0.05F ? sparkColour : colour;
            run(g, px, py, flat ? cornerX : px, flat ? py : cornerY, tint);
            run(g, flat ? cornerX : px, flat ? py : cornerY, flat ? cornerX : x, flat ? y : cornerY, tint);
            run(g, flat ? cornerX : x, flat ? y : cornerY, x, y, tint);
            px = x;
            py = y;
        }
    }

    private static void run(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int colour) {
        if (x0 == x1 && y0 == y1) return;
        g.fill(Math.min(x0, x1), Math.min(y0, y1), Math.max(x0, x1) + 1, Math.max(y0, y1) + 1, colour);
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g) {}

    /** Dragging anywhere in the middle turns the body. */
    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.buttonInfo().isLeftMouse() && Math.abs(event.x() - width / 2.0) < gap) {
            turnGoal += (float) dx * 0.025F;
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    /** One implant slot. Pointing at it lights up its cable and body part; clicking keeps it lit and turns the body to show it. */
    private class Slot extends Neon.Button {
        private final BodySystem system;
        private final int slot;

        Slot(BodySystem system, int slot, int x, int y) {
            super(x, y, SLOT, SLOT, Component.empty().append(system.title()).append(", ").append(Component.translatable("gui.chromeneon.chair.empty")));
            this.system = system;
            this.slot = slot;
        }

        /** With the mouse, or by moving to it with the Tab and arrow keys. */
        boolean pointedAt() {
            return isHovered() || isFocused() && minecraft.getLastInputType().isKeyboard();
        }

        @Override
        void pressed() {
            chosen = chosen == system && chosenSlot == slot ? null : system;
            chosenSlot = slot;
            // Go to the nearest full turn, so the body never spins the long way round
            float goal = chosen == null ? 0 : bestTurn(chosen);
            turnGoal = goal + Mth.TWO_PI * Math.round((turn - goal) / Mth.TWO_PI);
            rebuildWidgets();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            if (!arrived(groups.get(system).row)) return;
            BodySystem focus = focus();
            boolean on = focus == system;
            int x = getX(), y = getY();
            g.blit(GuiPipeline.TEXTURED, SHEET, x, y, on ? 20 : 0, 0, SLOT, SLOT, 256, 64);
            ItemStack fitted = mine().get(system, slot);
            if (fitted.getItem() instanceof ImplantItem implant) {
                g.outline(x + 1, y + 1, SLOT - 2, SLOT - 2, 0xFF000000 | implant.tier.colour);
                g.item(fitted, x + 2, y + 2);
                if (pointedAt()) g.setTooltipForNextFrame(font, fitted, g.mouseX(), g.mouseY());
                return;
            }
            g.blit(GuiPipeline.TEXTURED, SHEET, x + 2, y + 2, system.ordinal() * 16, 24, 16, 16, 256, 64, on ? 0xE0FFD8B0 : focus == null ? 0x70FF5A50 : 0x40FF5A50);
            if (pointedAt()) g.setComponentTooltipForNextFrame(font, List.of(system.title(), system.about().copy().withColor(0xA8B4C8)), g.mouseX(), g.mouseY());
        }
    }

    /** One line in the box: an implant you can fit, or the one you can take out. */
    private class Choice extends Neon.Button {
        private final ItemStack stack;
        private final int inventoryIndex; // -1 is the one already fitted
        private final boolean allowed;

        Choice(int x, int y, int width, ItemStack stack, int inventoryIndex) {
            super(x, y, width, 20, stack.getHoverName());
            this.stack = stack;
            this.inventoryIndex = inventoryIndex;
            allowed = inventoryIndex < 0 || mine().fits(chosen, chosenSlot, stack);
        }

        int limitAfter() { return mine().limitWith(chosen, chosenSlot, inventoryIndex < 0 ? ItemStack.EMPTY : stack); }

        @Override
        void pressed() {
            if (!allowed) return;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, inventoryIndex < 0 ? ChairMenu.removeButton(chosen, chosenSlot) : ChairMenu.fitButton(chosen, chosenSlot, inventoryIndex));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            if (!(stack.getItem() instanceof ImplantItem implant)) return;
            int x = getX(), y = getY(), colour = 0xFF000000 | implant.tier.colour;
            boolean remove = inventoryIndex < 0;
            g.fill(x, y, x + width, y + height, isHighlighted() && allowed ? 0xFF5A1822 : 0xFF260C14);
            g.fill(x, y, x + 1, y + height, allowed ? colour : 0xFF5A3A40);
            g.item(stack, x + 3, y + 2);
            Neon.label(g, stack.getHoverName().getString(), x + 22, y + 2, width - 25, allowed ? colour : 0xFF8A6A70);
            Component below = remove ? Component.translatable("gui.chromeneon.chair.remove") : allowed ? Component.translatable("implant.chromeneon.strain", implant.strain()) : Component.translatable("gui.chromeneon.chair.too_much");
            Neon.label(g, below.getString(), x + 22, y + 11, width - 25, remove ? 0xFFFF8A78 : allowed ? 0xFFB08088 : RED);
            if (isHighlighted() && !remove) g.setTooltipForNextFrame(font, stack, g.mouseX(), g.mouseY());
        }
    }
}
