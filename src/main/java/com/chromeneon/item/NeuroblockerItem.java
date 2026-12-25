package com.chromeneon.item;

import com.chromeneon.client.ImplantItemRenderer;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.registry.ModSounds;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Medicine: hold right click to breathe it in. Brings back Humanity and ends cyberpsychosis. */
public class NeuroblockerItem extends Item implements GeoItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), USE = RawAnimation.begin().thenPlay("use");
    private static final int USE_TICKS = 30, COOLDOWN_TICKS = 100;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public NeuroblockerItem(Properties properties) {
        super(properties);
        GeoItem.registerSyncedAnimatable(this);
    }

    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return USE_TICKS; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.DRINK; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        if (level instanceof ServerLevel server) {
            triggerAnim(player, GeoItem.getOrAssignId(player.getItemInHand(hand), server), "main", "use");
            server.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.NEUROBLOCKER.get(), SoundSource.PLAYERS, 0.7F, 1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (user instanceof ServerPlayer player) {
            Cyberware.of(player).changeHumanity(player, Stats.MEDICINE);
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
            stack.consume(1, player);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item.chromeneon.neuroblocker.restores", Stats.MEDICINE).withStyle(ChatFormatting.DARK_AQUA));
        lines.accept(Component.translatable("item.chromeneon.neuroblocker.cures").withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) { consumer.accept(new ImplantItemRenderer.Provider("neuroblocker", "neuroblocker")); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<NeuroblockerItem>("main", 2, state -> state.setAndContinue(IDLE)).triggerableAnim("use", USE));
    }
}
