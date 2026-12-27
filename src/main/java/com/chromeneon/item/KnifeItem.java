package com.chromeneon.item;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.ThrownKnife;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Cuts quickly up close, and right click throws it. It finds its own way back into your hand after a few seconds, or at once if you pick it up. */
public class KnifeItem extends GadgetItem {
    public static final int RECOVERY = 60;
    public static final float DAMAGE = 5, SPEED = 2.4F;

    public KnifeItem(String name, Properties properties) { super(name, properties.sword(ToolMaterial.IRON, DAMAGE - 1 - 2, SPEED - 4)); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer thrower) {
            Vec3 look = thrower.getLookAngle(), side = Vec3.directionFromRotation(0, thrower.getYRot() + 90).scale(hand == InteractionHand.MAIN_HAND ? 0.2 : -0.2);
            ThrownKnife.toss(thrower, stack, thrower.getEyePosition().add(look.scale(0.3)).add(side).add(0, -0.1, 0), thrower.getEyePosition().add(look.scale(30)));
            thrower.getCooldowns().addCooldown(stack, Math.round(RECOVERY * Cyberware.of(thrower).skills.perk.recovery()));
            level.playSound(null, thrower.getX(), thrower.getEyeY(), thrower.getZ(), ModSounds.KNIFE_THROW.get(), SoundSource.PLAYERS, 0.7F, 0.95F + thrower.getRandom().nextFloat() * 0.1F);
            stack.hurtAndBreak(1, thrower, hand.asEquipmentSlot());
        }
        return InteractionResult.SUCCESS;
    }

    /** It is back in your hand. */
    public static void ready(ServerPlayer player) { player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(new ItemStack(ModItems.THROWING_KNIFE.get()))); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.chromeneon.throwing_knife.numbers", (int) ThrownKnife.DAMAGE, RECOVERY / 20).withColor(0x7FD8D2));
    }
}
