package com.chromeneon.client.screen;

import static com.chromeneon.cyberware.BodySystem.*;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.screen.Neon.Frame;
import com.chromeneon.client.screen.Neon.Type;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.client.CyberHud;
import com.chromeneon.cyberware.Augment;
import com.chromeneon.cyberware.BodySystem;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.item.AugmentItem;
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
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2i;
import org.joml.Vector3f;

/** The Ripperdoc Chair screen: an x-ray of you in the middle, wired up to the implant slots on both sides. */
public class ChairScreen extends AbstractContainerScreen<ChairMenu> {
    private static final Identifier BACKDROP = ChromeNeon.id("textures/gui/cyberware_backdrop.png");
    private static final int CHOICES = 7; // how many fit in the box
    private static final int SLOT = 20, STEP = 21, RED = 0xFFFF4A52, SOFT = 0xFFFFC4B4, DARK_RED = 0xFF8A2834, TEAL = 0xFF6FB8B4, INK = 0xF0170A12;
    /** The picture for each system, in the order they are listed. */
    private static final Shape[] ICONS = {Shape.ICON_CORTEX, Shape.ICON_EYES, Shape.ICON_HEART, Shape.ICON_IMMUNE, Shape.ICON_NERVES, Shape.ICON_SKIN, Shape.ICON_OPERATING_SYSTEM, Shape.ICON_SKELETON, Shape.ICON_HANDS, Shape.ICON_ARMS, Shape.ICON_LEGS};
    /** Each row holds a system on the left and one on the right. Null leaves a gap. */
    private static final BodySystem[][] ROWS = {{CORTEX, OPERATING_SYSTEM}, {EYES, null}, {HEART, SKELETON}, {IMMUNE, HANDS}, {NERVES, ARMS}, {SKIN, LEGS}};

    /** Where a group of slots sits. The cable leaves from its inner edge. */
    private record Group(BodySystem system, boolean left, int row, int x, int y) {
        float inner() { return left ? x + mine().slots(system) * STEP + 1.5F : x - 2.5F; }
    }

    private static boolean augments; // which of the two pages is open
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
                int x = side == 0 ? middle - gap - mine().slots(system) * STEP : middle + gap, y = first + row * pitch;
                groups.put(system, new Group(system, side == 0, row, x, y));
                for (int i = 0; i < mine().slots(system); i++) addRenderableWidget(new Slot(system, i, x + i * STEP, y));
            }
        }
        int tab = labelsBeside ? 22 : 6;
        for (boolean page : new boolean[] {false, true}) tab += addRenderableWidget(new Page(page, tab)).getWidth() + 3;
        body.centreX = middle;
        body.scale = Math.min((areaHeight - 82) / 35F, gap / 13.5F); // leaves room for the Humanity bar above the head
        body.centreY = top + 43 + (areaHeight - 74) / 2F;
        openPanel();
    }

    private static Cyberware mine() { return Cyberware.shown; }

    /** Every augment you carry that does something in this implant. */
    private List<Integer> extras(ItemStack implant) {
        List<Integer> found = new ArrayList<>();
        var inventory = minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).getItem() instanceof AugmentItem part && part.augment.fits(implant)) found.add(i);
        found.removeIf(i -> found.stream().anyMatch(j -> j < i && inventory.getItem(j).is(inventory.getItem(i).getItem())));
        found.sort((a, b) -> ((AugmentItem) inventory.getItem(a).getItem()).augment.compareTo(((AugmentItem) inventory.getItem(b).getItem()).augment));
        return found;
    }

    /** The box beside an implant on the second page: its places on top, and below them what you carry for it. */
    private void openAugments(Group group, ItemStack implant) {
        int wide = Math.min(158, width / 2 - 8), places = Augment.slots(implant);
        List<Integer> choices = extras(implant);
        int shown = Math.min(places == 0 ? 0 : CHOICES - places + 1, choices.size());
        List<FormattedCharSequence> note = new ArrayList<>();
        if (places == 0) note.addAll(Neon.split(Type.BODY, Component.translatable("gui.chromeneon.chair.first"), wide - 12));
        else if (choices.isEmpty() && Augment.in(implant).size() < places) note.addAll(Neon.split(Type.BODY, Component.translatable("gui.chromeneon.chair.no_augment"), wide - 12));
        int tall = 20 + places * 17 + (shown > 0 ? 5 : 0) + shown * 21 + note.size() * 10 + (note.isEmpty() ? 0 : 3), x = (int) (group.left ? group.inner() + 5 : group.inner() - 5 - wide);
        int y = Math.clamp(group.y - 4, 24, Math.max(24, height - 24 - tall));
        panel = new Panel(x, y, wide, tall, note, y + 20 + places * 17 + 1);
        for (int i = 0; i < places; i++) addRenderableWidget(new Place(x + 4, y + 17 + i * 17, wide - 8, implant, i));
        for (int i = 0; i < shown; i++) addRenderableWidget(new Extra(x + 4, y + 17 + places * 17 + 5 + i * 21, wide - 8, implant, choices.get(i)));
    }

    /** Every item you carry that goes into this part of the body. */
    private List<Integer> carried(BodySystem system) {
        List<Integer> found = new ArrayList<>();
        var inventory = minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).getItem() instanceof ImplantItem implant && implant.type.system == system) found.add(i);
        found.removeIf(i -> found.stream().anyMatch(j -> j < i && inventory.getItem(j).is(inventory.getItem(i).getItem()))); // one of each is enough to choose from
        found.sort((a, b) -> ((ImplantItem) inventory.getItem(b).getItem()).tier.compareTo(((ImplantItem) inventory.getItem(a).getItem()).tier));
        return found;
    }

    /** The box next to the chosen slot, with what you can do there. */
    private void openPanel() {
        panel = null;
        if (chosen == null) return;
        Group group = groups.get(chosen);
        ItemStack fitted = mine().get(chosen, chosenSlot);
        if (augments) {
            openAugments(group, fitted);
            return;
        }
        List<Integer> choices = carried(chosen);
        int rows = Math.min(CHOICES, choices.size()) + (fitted.isEmpty() ? 0 : 1), wide = Math.min(148, width / 2 - 8);
        List<FormattedCharSequence> note = new ArrayList<>();
        if (rows == 0) {
            boolean exists = Arrays.stream(ImplantType.values()).anyMatch(type -> type.system == chosen);
            note.addAll(Neon.split(Type.BODY, Component.translatable(exists ? "gui.chromeneon.chair.none" : "gui.chromeneon.chair.soon"), wide - 12));
            if (exists) note.addAll(Neon.split(Type.BODY, Component.translatable("gui.chromeneon.chair.make"), wide - 12));
        }
        int tall = 20 + rows * 21 + note.size() * 10 + (rows == 0 ? 4 : 0), x = (int) (group.left ? group.inner() + 5 : group.inner() - 5 - wide);
        int y = Math.clamp(group.y - 4, 24, height - 24 - tall);
        panel = new Panel(x, y, wide, tall, note, y + 20);
        int row = 0;
        if (!fitted.isEmpty()) addRenderableWidget(new Choice(x + 4, y + 17 + row++ * 21, wide - 8, fitted, -1));
        for (int i = 0; i < Math.min(CHOICES, choices.size()); i++) addRenderableWidget(new Choice(x + 4, y + 17 + row++ * 21, wide - 8, minecraft.player.getInventory().getItem(choices.get(i)), choices.get(i)));
    }

    private record Panel(int x, int y, int width, int height, List<FormattedCharSequence> note, int noteY) {}

    /** Keeps descriptions next to the box, or above it in a small window, so they never cover the choices. */
    private ClientTooltipPositioner besidePanel() {
        Panel box = panel;
        boolean left = groups.get(chosen).left;
        return (screenWide, screenTall, mouseX, mouseY, wide, tall) -> {
            int x = left ? box.x + box.width + 7 : box.x - 7 - wide, y = Math.clamp(box.y + 4, 6, Math.max(6, screenTall - tall - 6));
            if (x < 5 || x + wide > screenWide - 5) {
                x = Math.clamp(box.x + 4, 5, Math.max(5, screenWide - wide - 5));
                y = Math.max(5, box.y - 7 - tall);
            }
            return new Vector2i(x, y);
        };
    }

    private int fingerprint() {
        int sum = mine().limit();
        for (BodySystem system : BodySystem.values()) {
            for (int i = 0; i < mine().slots(system); i++) sum = sum * 31 + ItemStack.hashItemAndComponents(mine().get(system, i));
            for (int i : carried(system)) sum = sum * 31 + i * 7 + ItemStack.hashItemAndComponents(minecraft.player.getInventory().getItem(i));
        }
        var inventory = minecraft.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).getItem() instanceof AugmentItem) sum = sum * 31 + i * 7 + ItemStack.hashItemAndComponents(inventory.getItem(i));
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
        for (var child : children()) if (child instanceof Preview choice && ((Neon.Button) child).isHighlighted()) preview = choice.limitAfter();
        for (var child : children()) if (child instanceof Slot slot && slot.pointedAt()) pointedAt = slot.system;

        float zoom = Math.max(width / 640F, height / 360F), wide = width / zoom * 2, tall = height / zoom * 2;
        g.blit(GuiPipeline.TEXTURED, BACKDROP, 0, 0, 640 - wide / 2, 360 - tall / 2, width, height, Mth.ceil(wide), Mth.ceil(tall), 1280, 720);
        title(g);

        turn += (turnGoal - turn) * (1 - (float) Math.exp(-step * 7));
        body.turn = turn + 0.16F * Mth.sin(seconds * 0.6F);
        body.breathe(seconds);
        BodySystem focus = focus();
        body.wallRing(g, body.scale * 31, seconds * 0.05F, 0x48FF4A52);
        body.wallRing(g, body.scale * 20, -seconds * 0.09F, 0x38FF4A52);
        body.floorRing(g, 27, seconds * 0.25F, 0xA0FF5A52);
        body.floorRing(g, 16, -seconds * 0.4F, 0x70FFB070);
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
        float reach = body.scale * 11;
        if (built < 1) {
            Neon.fadeUp(g, width / 2F - reach, line - 22, reach * 2, 22, 0x70FF4A52);
            Neon.line(g, width / 2F - reach, line, width / 2F + reach, line, 0.75F, 0xFFFFD8C8);
        }
        for (Group group : groups.values()) cable(g, group, focus, seconds, calm, true);

        for (Group group : groups.values()) if (arrived(group.row)) label(g, group, focus);
        vitals(g);
        humanity(g);
        if (panel != null) {
            Neon.frame(g, Frame.PANEL, panel.x, panel.y, panel.width, panel.height, 0xF8180A12, RED, 0x50FF4A52);
            Neon.fadeRight(g, panel.x + 1, panel.y + 1, panel.width - 12, 13, 0x60FF4A52);
            Neon.fitted(g, Type.TITLE, (augments && !mine().get(chosen, chosenSlot).isEmpty() ? mine().get(chosen, chosenSlot).getHoverName() : chosen.title()).getString(), panel.x + 6, panel.y + 4, panel.width - 20, SOFT, false);
            for (int i = 0; i < panel.note.size(); i++) Neon.text(g, panel.note.get(i), panel.x + 6, panel.noteY + i * 10, 0xFFD8B8BC);
        }
    }

    /** Your Humanity and its limit. Shows what would change while you point at a choice. */
    private void humanity(GuiGraphicsExtractor g) {
        float wide = 128, x = width / 2F - wide / 2, y = 24;
        int limit = mine().limit(), have = (int) mine().humanity;
        boolean less = preview >= 0 && preview < limit, more = preview > limit;
        String numbers = have + " / " + limit;
        Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.chair.humanity"), x, y, 0xFFC06068);
        float end = x + wide;
        if (less || more) {
            String change = "› " + preview;
            end -= Neon.width(Type.BODY, change);
            Neon.text(g, Type.BODY, change, end, y - 1, less ? 0xFFFFA24A : Neon.GREEN);
            end -= 4;
        }
        Neon.text(g, Type.BODY, numbers, end - Neon.width(Type.BODY, numbers), y - 1, 0xFFFFE6D8);
        int colour = CyberHud.colour(mine());
        float bar = y + 11, left = wide * limit / 100F, now = wide * Math.min(have, limit) / 100F, after = wide * preview / 100F;
        Neon.box(g, x, bar, wide, 2.5F, 0xFF2C0F18);
        Neon.box(g, x, bar, left, 2.5F, 0xFF6A2C38);
        Neon.box(g, x, bar, now, 2.5F, colour);
        if (less) Neon.box(g, x + after, bar, left - after, 2.5F, Neon.fade(0xFFFFA24A, Neon.pulse(0.55F)));
        if (more) Neon.box(g, x + left, bar, after - left, 2.5F, Neon.fade(Neon.GREEN, Neon.pulse(0.55F)));
        Neon.light(g, x + now, bar + 1.25F, 7, Neon.fade(colour, 0.55F));
        for (int i = 1; i < 10; i++) Neon.box(g, x + wide * i / 10 - 0.25F, bar, 0.5F, 2.5F, 0xFF14070D);
    }

    /** Title, and the thin corners around the edge of the screen. */
    private void title(GuiGraphicsExtractor g) {
        Component name = Component.translatable("gui.chromeneon.chair.title");
        float middle = width / 2F, half = Neon.width(Type.BIG, name) / 2F + 9;
        Neon.light(g, middle, 11, 46, 0x40FF4A52);
        Neon.centred(g, Type.BIG, name, middle, 7, 0xFFFFE0D6);
        Neon.fadeRight(g, middle + half, 11, 90, 0.75F, RED);
        Neon.fadeLeft(g, middle - half - 90, 11, 90, 0.75F, RED);
        Neon.shape(g, Shape.DOT, middle + half - 2, 10, 2.75F, 2.75F, RED);
        Neon.shape(g, Shape.DOT, middle - half - 0.75F, 10, 2.75F, 2.75F, RED);
        for (int i = 0; i < 4; i++) Neon.turned(g, Shape.BRACKET, i == 0 || i == 3 ? 14 : width - 14, i < 2 ? 14 : height - 14, 16, 16, i * Mth.HALF_PI, DARK_RED);
        if (labelsBeside) Neon.text(g, Type.SMALL, Component.translatable("gui.chromeneon.chair.hint"), 14, height - 18, 0xFFA04C56);
    }

    private void label(GuiGraphicsExtractor g, Group group, BodySystem focus) {
        boolean on = focus == group.system;
        ItemStack fitted = ItemStack.EMPTY;
        for (int i = 0; i < mine().slots(group.system) && fitted.isEmpty(); i++) fitted = mine().get(group.system, i);
        String name = group.system.title().getString(), empty = fitted.isEmpty() ? Component.translatable("gui.chromeneon.chair.empty").getString() : fitted.getHoverName().getString();
        int second = fitted.getItem() instanceof ImplantItem implant ? 0xFF000000 | implant.tier.colour : on(focus, group) ? 0xFFB8F0EC : TEAL;
        int colour = on ? 0xFFFFE6D8 : focus == null ? 0xFFF0A09A : 0xFF9A4C54;
        if (labelsBeside) {
            int x = group.left ? group.x - 5 : group.x + mine().slots(group.system) * STEP + 4, room = group.left ? x - (width - Math.min(width, 520)) / 2 - 5 : 92;
            Neon.fitted(g, Type.TITLE, name, x, group.y + 0.5F, room, colour, group.left);
            Neon.fitted(g, Type.SMALL, empty, x, group.y + 11.5F, room, second, group.left);
        } else {
            int room = 3 * STEP + 6, end = group.x + mine().slots(group.system) * STEP - 1;
            Neon.fitted(g, Type.SMALL, name, group.left ? end : group.x, group.y - 9, room, colour, group.left);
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
        for (String value : values) total += 12 + Neon.width(Type.BODY, value) + 11;
        int x = width / 2 - (total - 11) / 2, y = height - 15;
        for (int i = 0; i < 3; i++) {
            for (String icon : icons[i]) g.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace(icon), x, y, 9, 9);
            Neon.shadowed(g, Type.BODY, Component.literal(values[i]), x + 12, y, Neon.TEXT);
            x += 23 + Neon.width(Type.BODY, values[i]);
        }
    }

    private void cable(GuiGraphicsExtractor g, Group group, BodySystem focus, float seconds, boolean calm, boolean near) {
        if (!arrived(group.row)) return;
        Vector3f socket = body.socket(group.system);
        if (socket.z > 0 != near) return;
        boolean on = focus == group.system;
        float x = group.inner(), y = group.y + SLOT / 2F - 0.25F, pull = Math.abs(socket.x - x) / 2;
        int colour = on ? 0xFFFFC8A0 : focus == null ? 0xFFB03844 : 0xFF571C28;
        float grown = Math.clamp((seconds - 0.25F - group.row * 0.09F) / 0.4F, 0, 1);
        curve(g, x, y, group.left ? x + pull : x - pull, y, group.left ? socket.x - pull * 0.7F : socket.x + pull * 0.7F, socket.y + 8, socket.x, socket.y, grown, on ? 1 : 0.7F, colour,
                (seconds * (calm ? 0.25F : 0.5F) + group.system.ordinal() * 0.37F) % 1, on ? 0xFFFFFFFF : focus == null ? 0xFFFFA078 : 0xFF9A4448);
        Neon.box(g, group.left ? x - 1 : x, y - 3, 1, 6, colour);
        if (grown == 1) {
            if (on || focus == null) Neon.light(g, socket.x, socket.y, on ? 9 : 5, on ? 0xC0FF7A5A : 0x80FF4A52);
            Neon.shape(g, Shape.RING, socket.x - 3, socket.y - 3, 6, 6, on ? 0xFFFFE6D8 : colour);
            Neon.shape(g, Shape.DOT, socket.x - 1.25F, socket.y - 1.25F, 2.5F, 2.5F, on ? 0xFFFFFFFF : 0xFFFF8A6A);
        }
    }

    /** Loose cables hanging from the ceiling into the back of the head and shoulders. */
    private void ceilingCables(GuiGraphicsExtractor g, float seconds, boolean calm, float grown) {
        Vector3f neck = body.socket(OPERATING_SYSTEM), spine = body.socket(NERVES);
        float s = body.scale;
        for (int i = 0; i < 6; i++) {
            float side = i % 2 == 0 ? -1 : 1, far = 5 + i * 2.6F, sway = calm ? 0 : Mth.sin(seconds * 0.8F + i) * 2;
            Vector3f end = i < 4 ? neck : spine;
            curve(g, body.centreX + side * far * s * 0.8F, 18, body.centreX + side * far * s + sway, 18 + s * 9, end.x + side * s * (4 + i), end.y - s * 6 + sway, end.x + side * i * 0.4F, end.y, grown, i % 3 == 0 ? 1.1F : 0.8F,
                    i % 3 == 0 ? 0xFF64202C : 0xFF401722, (seconds * 0.3F + i * 0.21F) % 1, 0xFFC8504C);
        }
    }

    /** A thin cable following a smooth curve, with a spark of light running along it. */
    private static void curve(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, float length, float width, int colour, float spark, int sparkColour) {
        int steps = 26;
        float px = x0, py = y0;
        for (int i = 1; i <= steps && (i - 1F) / steps < length; i++) {
            float t = Math.min(length, i / (float) steps), r = 1 - t, a = r * r * r, b = 3 * r * r * t, c = 3 * r * t * t, d = t * t * t;
            float x = a * x0 + b * x1 + c * x2 + d * x3, y = a * y0 + b * y1 + c * y2 + d * y3, near = Math.max(0, 1 - Math.abs(t - spark) / 0.09F);
            // Each piece reaches a little into the next, so bends have no gaps
            float over = 0.25F / Math.max(0.5F, Mth.sqrt((x - px) * (x - px) + (y - py) * (y - py)));
            Neon.line(g, px - (x - px) * over, py - (y - py) * over, x, y, width, Neon.mix(colour, sparkColour, near));
            px = x;
            py = y;
        }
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
            boolean on = focus == system, mineChosen = chosen == system && chosenSlot == slot;
            light(on);
            float x = getX(), y = getY(), size = SLOT - 0.5F;
            ItemStack fitted = mine().get(system, slot);
            boolean filled = fitted.getItem() instanceof ImplantItem;
            int tier = fitted.getItem() instanceof ImplantItem implant ? 0xFF000000 | implant.tier.colour : 0;
            int edge = filled ? Neon.mix(Neon.fade(tier, 0.75F), tier, lit) : Neon.mix(focus == null ? 0xB0A03844 : 0x70802C38, 0xFFFFB898, lit);
            Neon.frame(g, Frame.CHIP, x, y, size, size, Neon.mix(INK, 0xF03A121C, lit), mineChosen ? 0xFFFFE6D8 : edge, Neon.fade(filled ? tier : RED, 0.42F * lit + (filled ? 0.14F : 0)));
            if (augments) places(g, this, fitted);
            if (filled) {
                Neon.fadeUp(g, x + 1, y + size / 2, size - 2, size / 2 - 1, Neon.fade(tier, 0.30F));
                g.item(fitted, getX() + 2, getY() + 2);
                if (!augments && !Augment.in(fitted).isEmpty()) places(g, this, fitted);
                if (pointedAt()) g.setTooltipForNextFrame(font, fitted, g.mouseX(), g.mouseY());
                return;
            }
            Neon.shape(g, ICONS[system.ordinal()], x + 3, y + 3, 13.5F, 13.5F, Neon.mix(focus == null ? 0xA0FF6A64 : 0x58FF6A64, 0xFFFFD8C0, lit));
            if (pointedAt()) Neon.tip(g, system.title(), system.about().copy().withColor(0xA8B4C8));
        }
    }

    /** A row of small lights under an implant: one for each place, lit when something is in it. */
    private void places(GuiGraphicsExtractor g, Slot at, ItemStack implant) {
        int count = Augment.slots(implant);
        var inside = Augment.in(implant);
        float x = at.getX() + (SLOT - count * 5 + 1) / 2F, y = at.getY() + SLOT + 0.75F;
        for (int i = 0; i < count; i++) {
            int colour = i < inside.size() ? 0xFF000000 | inside.get(i).colour() : 0xFF93404E;
            Neon.box(g, x + i * 5, y, 4, 1.75F, colour);
            if (i < inside.size()) Neon.light(g, x + i * 5 + 2, y + 1, 4, Neon.fade(colour, 0.5F));
        }
    }

    /** Something that would change your limit if you clicked it. */
    private interface Preview { int limitAfter(); }

    /** One of the two pages of this screen. */
    private class Page extends Neon.Button {
        private final boolean page;

        Page(boolean page, int x) {
            super(x, 6, 0, 15, Component.translatable(page ? "gui.chromeneon.chair.tab.augments" : "gui.chromeneon.chair.tab.implants"));
            this.page = page;
            setWidth(Neon.width(Type.BODY, getMessage()) + 24);
        }

        @Override
        void pressed() {
            if (augments == page) return;
            augments = page;
            chosen = null;
            rebuildWidgets();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            boolean on = augments == page;
            light(isHighlighted());
            int x = getX(), y = getY(), colour = on ? 0xFFFFE6D8 : Neon.mix(0xFFB05A60, 0xFFFFC4B4, lit);
            Neon.frame(g, Frame.CHIP, x, y, width, height, on ? 0xF04A1420 : Neon.mix(0xE0170A12, 0xF0301019, lit), on ? RED : Neon.mix(DARK_RED, RED, lit), on ? 0x60FF4A52 : 0);
            Neon.shape(g, page ? Shape.ICON_AUGMENTS : Shape.ICON_IMPLANTS, x + 4, y + 1.5F, 12, 12, colour);
            Neon.text(g, Type.BODY, getMessage(), x + 18, y + 3.5F, colour);
        }
    }

    /** One place in an implant. Clicking takes out what is in it. */
    private class Place extends Neon.Button implements Preview {
        private final ItemStack implant;
        private final int place;
        private final Augment inside;

        Place(int x, int y, int width, ItemStack implant, int place) {
            super(x, y, width, 16, Component.translatable("gui.chromeneon.chair.place"));
            this.implant = implant;
            this.place = place;
            inside = place < Augment.in(implant).size() ? Augment.in(implant).get(place) : null;
            if (inside != null) setMessage(inside.title());
            active = inside != null;
        }

        @Override public int limitAfter() { return inside == null ? mine().limit() : mine().limit() + inside.strain(); }
        @Override void pressed() { if (inside != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ChairMenu.slotOutButton(chosen, chosenSlot, place)); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted() && inside != null);
            int x = getX(), y = getY(), colour = inside == null ? 0xFF7A4650 : 0xFF000000 | inside.colour();
            Neon.frame(g, Frame.SLOT, x, y, width, height, Neon.mix(inside == null ? 0xFF1C0C14 : 0xFF2C131D, 0xFF4A1A26, lit), inside == null ? 0xFF3A1822 : Neon.mix(Neon.fade(colour, 0.6F), colour, lit), 0);
            if (inside == null) {
                Neon.fitted(g, Type.SMALL, getMessage().getString(), x + 21, y + 4.5F, width - 25, colour, false);
                Neon.shape(g, Shape.ICON_AUGMENTS, x + 4, y + 2, 12, 12, 0x707A4650);
                return;
            }
            ItemStack part = AugmentItem.of(inside);
            g.item(part, x + 2, y);
            Component take = Component.translatable("gui.chromeneon.chair.remove");
            float room = lit > 0.3F ? Neon.width(Type.SMALL, take) + 4 : 0;
            Neon.fitted(g, Type.BODY, inside.title().getString(), x + 21, y + 3.5F, (int) (width - 25 - room), colour, false);
            if (room > 0) Neon.text(g, Type.SMALL, take, x + width - room, y + 4.5F, Neon.fade(0xFFFF9A8C, lit));
            if (isHighlighted()) g.setTooltipForNextFrame(font, part, besidePanel(), g.mouseX(), g.mouseY());
        }
    }

    /** An augment you carry. Clicking slots it into the first free place. */
    private class Extra extends Neon.Button implements Preview {
        private final ItemStack stack;
        private final Augment augment;
        private final int inventoryIndex, place;
        private final boolean room, allowed;

        Extra(int x, int y, int width, ItemStack implant, int inventoryIndex) {
            super(x, y, width, 20, minecraft.player.getInventory().getItem(inventoryIndex).getHoverName());
            stack = minecraft.player.getInventory().getItem(inventoryIndex);
            augment = ((AugmentItem) stack.getItem()).augment;
            this.inventoryIndex = inventoryIndex;
            place = Augment.in(implant).size();
            room = place < Augment.slots(implant);
            allowed = room && mine().slots(chosen, chosenSlot, place, stack);
        }

        @Override public int limitAfter() { return allowed ? mine().limit() - augment.strain() : mine().limit(); }
        @Override void pressed() { if (allowed) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ChairMenu.slotInButton(chosen, chosenSlot, place, inventoryIndex)); }

        @Override
        protected void extractContents(GuiGraphicsExtractor g) {
            light(isHighlighted() && allowed);
            int x = getX(), y = getY(), colour = 0xFF000000 | augment.colour();
            Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.mix(0xFF260F19, 0xFF4A1A26, lit), Neon.mix(0xFF4A202C, allowed ? colour : 0xFF4A202C, lit), Neon.fade(colour, 0.25F * lit));
            Neon.box(g, x, y + 3, 1.5F, height - 9, allowed ? colour : 0xFF5A3A40);
            g.item(stack, x + 4, y + 2);
            Neon.fitted(g, Type.BODY, stack.getHoverName().getString(), x + 24, y + 1.5F, width - 28, allowed ? colour : 0xFF8A6A70, false);
            Component below = !room ? Component.translatable("gui.chromeneon.chair.no_place") : !allowed ? Component.translatable("gui.chromeneon.chair.too_much") : augment.priced ? augment.price() : augment.buff();
            Neon.fitted(g, Type.SMALL, below.getString(), x + 24, y + 11, width - 28, !allowed ? RED : augment.priced ? 0xFFFF9A8C : 0xFF9CE8A8, false);
            if (isHighlighted()) g.setTooltipForNextFrame(font, stack, besidePanel(), g.mouseX(), g.mouseY());
        }
    }

    /** One line in the box: an implant you can fit, or the one you can take out. */
    private class Choice extends Neon.Button implements Preview {
        private final ItemStack stack;
        private final int inventoryIndex; // -1 is the one already fitted
        private final boolean allowed;

        Choice(int x, int y, int width, ItemStack stack, int inventoryIndex) {
            super(x, y, width, 20, stack.getHoverName());
            this.stack = stack;
            this.inventoryIndex = inventoryIndex;
            allowed = inventoryIndex < 0 || mine().fits(chosen, chosenSlot, stack);
        }

        @Override public int limitAfter() { return mine().limitWith(chosen, chosenSlot, inventoryIndex < 0 ? ItemStack.EMPTY : stack); }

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
            light(isHighlighted() && allowed);
            Neon.frame(g, Frame.CHIP, x, y, width, height, Neon.mix(0xFF260F19, 0xFF4A1A26, lit), Neon.mix(0xFF4A202C, allowed ? colour : 0xFF4A202C, lit), Neon.fade(colour, 0.25F * lit));
            Neon.box(g, x, y + 3, 1.5F, height - 9, allowed ? colour : 0xFF5A3A40);
            g.item(stack, x + 4, y + 2);
            Neon.fitted(g, Type.BODY, stack.getHoverName().getString(), x + 24, y + 1.5F, width - 28, allowed ? colour : 0xFF8A6A70, false);
            Component below = remove ? Component.translatable("gui.chromeneon.chair.remove") : allowed ? Component.translatable("implant.chromeneon.strain", ImplantItem.strain(stack)) : Component.translatable("gui.chromeneon.chair.too_much");
            Neon.fitted(g, Type.SMALL, below.getString(), x + 24, y + 11, width - 28, remove ? 0xFFFF9A8C : allowed ? 0xFFB88A92 : RED, false);
            if (isHighlighted() && !remove) g.setTooltipForNextFrame(font, stack, besidePanel(), g.mouseX(), g.mouseY());
        }
    }
}
