package com.chromeneon.menu;

import com.chromeneon.mob.Fixer;
import com.chromeneon.mob.Jobs;
import com.chromeneon.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/** The link between the fixer and his screen. The jobs themselves are sent by Jobs. */
public class FixerMenu extends AbstractContainerMenu {
    public static final int WIDTH = 270, HEIGHT = 176, TAKE = 0, COLLECT = 10, DROP = 20;
    /** The number he has on screen, so it can show the real him. */
    public final int fixerId;
    private final Fixer fixer; // only on the server

    public FixerMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        super(ModMenus.FIXER.get(), id);
        fixerId = data.readVarInt();
        fixer = null;
    }

    public FixerMenu(int id, Inventory inventory, Fixer fixer) {
        super(ModMenus.FIXER.get(), id);
        fixerId = fixer.getId();
        this.fixer = fixer;
        fixer.opened(inventory.player);
    }

    /** The screen sends the number of a job, plus 10 to collect its reward or 20 to give it up. The server checks everything itself. */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer taker) || fixer == null || button < 0 || button >= 30 || !stillValid(player)) return false;
        Jobs jobs = Jobs.of(taker);
        boolean did = button < COLLECT ? jobs.take(taker, button) : button < DROP ? jobs.collect(taker, button - COLLECT) : jobs.drop(taker, button - DROP);
        if (did) fixer.dealt(button >= COLLECT && button < DROP);
        return did;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player player) { return fixer == null || fixer.isAlive() && fixer.doing() != Fixer.LEAVING && player.distanceToSqr(fixer) < 64; }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (fixer != null) fixer.closed(player);
    }
}
