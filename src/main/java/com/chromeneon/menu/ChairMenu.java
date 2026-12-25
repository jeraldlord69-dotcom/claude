package com.chromeneon.menu;

import com.chromeneon.entity.ChairSeat;
import com.chromeneon.registry.ModMenus;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** The body readout shown while you sit in the Ripperdoc Chair. Fitting implants plugs in here. */
public class ChairMenu extends AbstractContainerMenu {
    public ChairMenu(int id) {
        super(ModMenus.RIPPERDOC_CHAIR.get(), id);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) { return player.getVehicle() instanceof ChairSeat; }
}
