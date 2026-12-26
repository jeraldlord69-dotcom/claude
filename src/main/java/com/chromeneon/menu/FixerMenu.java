package com.chromeneon.menu;

import com.chromeneon.mob.Fixer;
import com.chromeneon.mob.Offer;
import com.chromeneon.registry.ModMenus;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** The link between the fixer and his screen: his list, how much is left of everything, and your inventory. */
public class FixerMenu extends AbstractContainerMenu {
    public static final int WIDTH = 256, HEIGHT = 235, INVENTORY_X = 48, INVENTORY_Y = 153;
    public final List<Offer> offers;
    /** The number he has on screen, so it can show the real him. */
    public final int fixerId;
    private final ContainerData left;
    private final Fixer fixer; // only on the server
    private final Inventory inventory;

    public FixerMenu(int id, Inventory inventory, FriendlyByteBuf raw) { this(id, inventory, Offer.LIST.decode(new RegistryFriendlyByteBuf(raw, inventory.player.registryAccess())), raw.readVarInt()); }

    private FixerMenu(int id, Inventory inventory, List<Offer> offers, int fixerId) { this(id, inventory, offers, fixerId, null, new SimpleContainerData(offers.size())); }

    public FixerMenu(int id, Inventory inventory, Fixer fixer) {
        this(id, inventory, fixer.offers(), fixer.getId(), fixer, new ContainerData() {
            @Override public int get(int i) { return fixer.left(i); }
            @Override public void set(int i, int value) {}
            @Override public int getCount() { return fixer.offers().size(); }
        });
        fixer.opened(inventory.player);
    }

    private FixerMenu(int id, Inventory inventory, List<Offer> offers, int fixerId, Fixer fixer, ContainerData left) {
        super(ModMenus.FIXER.get(), id);
        this.offers = offers;
        this.fixerId = fixerId;
        this.fixer = fixer;
        this.left = left;
        this.inventory = inventory;
        addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
        addDataSlots(left);
    }

    public static void write(RegistryFriendlyByteBuf out, Fixer fixer) {
        Offer.LIST.encode(out, fixer.offers());
        out.writeVarInt(fixer.getId());
    }

    public int left(int offer) { return left.get(offer); }

    /** How many of this thing the player carries. */
    public int carried(ItemStack wanted) {
        int found = 0;
        for (int i = 0; i < 36; i++) if (inventory.getItem(i).is(wanted.getItem())) found += inventory.getItem(i).getCount();
        return found;
    }

    public boolean canPay(Offer offer) {
        return inventory.player.hasInfiniteMaterials() || carried(offer.price()) >= offer.price().getCount() && (offer.extra().isEmpty() || carried(offer.extra()) >= offer.extra().getCount());
    }

    /** The screen sends the number of the offer, plus 100 to buy as much as you can. The server checks everything again itself. */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer buyer) || fixer == null || button < 0) return false;
        int which = button % 100, times = button >= 100 ? 64 : 1;
        if (which >= offers.size() || button >= 200) return false;
        Offer offer = offers.get(which);
        boolean any = false;
        for (int i = 0; i < times && fixer.left(which) > 0 && canPay(offer) && room(offer.goods()); i++) {
            if (!buyer.hasInfiniteMaterials()) {
                take(offer.price());
                take(offer.extra());
            }
            inventory.add(offer.goods().copy());
            fixer.sold(buyer, which);
            any = true;
        }
        if (any) inventory.setChanged();
        return any;
    }

    /** Whether it all fits, so nothing you paid for lands on the ground. */
    private boolean room(ItemStack goods) {
        int free = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack there = inventory.getItem(i);
            if (there.isEmpty()) free += goods.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(there, goods)) free += there.getMaxStackSize() - there.getCount();
        }
        return free >= goods.getCount();
    }

    private void take(ItemStack wanted) {
        int still = wanted.getCount();
        for (int i = 0; i < 36 && still > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (wanted.isEmpty() || !stack.is(wanted.getItem())) continue;
            int part = Math.min(still, stack.getCount());
            stack.shrink(part);
            still -= part;
        }
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (!(index < 27 ? moveItemStackTo(stack, 27, 36, false) : moveItemStackTo(stack, 0, 27, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override public boolean stillValid(Player player) { return fixer == null || fixer.isAlive() && fixer.doing() != Fixer.LEAVING && player.distanceToSqr(fixer) < 64; }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (fixer != null) fixer.closed(player);
    }
}
