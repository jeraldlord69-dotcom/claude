package com.chromeneon.menu;

import com.chromeneon.block.TechBenchEntity;
import com.chromeneon.recipe.StationRecipe;
import com.chromeneon.registry.ModBlocks;
import com.chromeneon.registry.ModMenus;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** The link between the Tech Bench and its screen: one slot for finished items, your inventory, and the blueprint list. */
public class TechBenchMenu extends AbstractContainerMenu {
    public static final int WIDTH = 256, HEIGHT = 222, OUTPUT_X = 225, OUTPUT_Y = 104, INVENTORY_X = 48, INVENTORY_Y = 140;
    private static final StreamCodec<RegistryFriendlyByteBuf, List<StationRecipe>> LIST = StationRecipe.STREAM.apply(ByteBufCodecs.list());

    public final List<StationRecipe> blueprints;
    private final ContainerData data;
    private final ContainerLevelAccess access;
    private final TechBenchEntity bench; // only set on the server

    /** Used by the player's game. The blueprint list is sent along when the screen opens. */
    public TechBenchMenu(int id, Inventory inventory, FriendlyByteBuf raw) {
        this(id, inventory, LIST.decode(new RegistryFriendlyByteBuf(raw, inventory.player.registryAccess())),
                null, new SimpleContainer(1), new SimpleContainerData(2), ContainerLevelAccess.NULL);
    }

    /** Used by the server. */
    public TechBenchMenu(int id, Inventory inventory, TechBenchEntity bench, List<RecipeHolder<StationRecipe>> blueprints) {
        this(id, inventory, blueprints.stream().map(RecipeHolder::value).toList(), bench, bench.output, bench.data,
                ContainerLevelAccess.create(bench.getLevel(), bench.getBlockPos()));
    }

    private TechBenchMenu(int id, Inventory inventory, List<StationRecipe> blueprints, TechBenchEntity bench,
                          Container output, ContainerData data, ContainerLevelAccess access) {
        super(ModMenus.TECH_BENCH.get(), id);
        this.blueprints = blueprints;
        this.bench = bench;
        this.data = data;
        this.access = access;
        addSlot(new Slot(output, 0, OUTPUT_X, OUTPUT_Y, Slot.Section.RESULT) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public void onTake(Player player, ItemStack stack) {
                stack.onCraftedBy(player, stack.getCount());
                super.onTake(player, stack);
            }
        });
        addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
        addDataSlots(data);
    }

    public static void write(RegistryFriendlyByteBuf buffer, List<RecipeHolder<StationRecipe>> blueprints) {
        LIST.encode(buffer, blueprints.stream().map(RecipeHolder::value).toList());
    }

    public boolean isWorking() { return data.get(1) > 0; }
    public float progress() { return isWorking() ? data.get(0) / (float) data.get(1) : 0; }

    /** How many of this ingredient the player is carrying. */
    public int carried(StationRecipe.Cost cost) {
        int found = 0;
        for (int i = 1; i < slots.size(); i++) {
            ItemStack stack = slots.get(i).getItem();
            if (!stack.isEmpty() && cost.ingredient().test(stack)) found += stack.getCount();
        }
        return found;
    }

    /** The screen sends the number of the blueprint to make. The server checks everything again itself. */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        return bench != null && button >= 0 && button < blueprints.size() && bench.start(player, blueprints.get(button));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, 37, true)
                : index < 28 ? moveItemStackTo(stack, 28, 37, false) : moveItemStackTo(stack, 1, 28, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, before.copyWithCount(before.getCount() - stack.getCount()));
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.TECH_BENCH.get());
    }
}
