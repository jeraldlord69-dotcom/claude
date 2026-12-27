package com.chromeneon.item;

import com.chromeneon.cyberware.Cyberware;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** The shard Ashwing lives on. Right click to let her in. */
public class AshwingItem extends GadgetItem {
    public AshwingItem(Properties properties) { super("ashwing_shard", properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer host)) return InteractionResult.CONSUME;
        if (!Cyberware.of(host).guest.enter(host)) return InteractionResult.FAIL;
        host.getItemInHand(hand).shrink(1); // also in creative, because she comes back out as an item
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.chromeneon.ashwing_shard.price", com.chromeneon.cyberware.Guest.STRAIN).withColor(0xFF7A86));
    }
}
