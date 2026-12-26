package com.chromeneon.menu;

import com.chromeneon.cyberware.BodySystem;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.entity.ChairSeat;
import com.chromeneon.registry.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** What the Ripperdoc Chair does while you sit in it: fit and remove implants. */
public class ChairMenu extends AbstractContainerMenu {
    private static final int REMOVE = 255, PLACE = 1 << 16, AUGMENT = 1 << 20;

    public ChairMenu(int id) {
        super(ModMenus.RIPPERDOC_CHAIR.get(), id);
    }

    /** The screen sends its clicks as one number: which slot, and which item from your inventory goes in. */
    public static int fitButton(BodySystem system, int slot, int inventoryIndex) { return (system.ordinal() * 8 + slot) * 256 + inventoryIndex; }
    public static int removeButton(BodySystem system, int slot) { return fitButton(system, slot, REMOVE); }

    /** The same for augments: also which place in the implant. */
    public static int slotInButton(BodySystem system, int slot, int place, int inventoryIndex) { return AUGMENT + place * PLACE + fitButton(system, slot, inventoryIndex); }
    public static int slotOutButton(BodySystem system, int slot, int place) { return slotInButton(system, slot, place, REMOVE); }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        boolean augment = button >= AUGMENT;
        int place = augment ? (button - AUGMENT) / PLACE : 0;
        if (augment) button = (button - AUGMENT) % PLACE;
        int system = button / 256 / 8, slot = button / 256 % 8, item = button % 256;
        if (button < 0 || system >= BodySystem.values().length || !(player instanceof ServerPlayer patient) || !stillValid(player)) return false;
        Cyberware body = Cyberware.of(patient);
        BodySystem part = BodySystem.values()[system];
        if (augment) return item == REMOVE ? body.slotOut(patient, part, slot, place) : body.slotIn(patient, part, slot, place, item);
        return item == REMOVE ? body.remove(patient, part, slot) : body.fit(patient, part, slot, item);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) { return player.getVehicle() instanceof ChairSeat; }
}
