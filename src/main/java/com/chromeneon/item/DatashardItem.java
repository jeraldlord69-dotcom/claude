package com.chromeneon.item;

import com.chromeneon.client.DatashardRenderer;
import com.chromeneon.entity.ScanPulse;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Right click: the device unfolds and sends out a scan wave that marks hostile mobs nearby. */
public class DatashardItem extends Item implements GeoItem {
    public static final int COOLDOWN_TICKS = 80; // 20 ticks = 1 second

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SCAN = RawAnimation.begin().thenPlay("scan");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public DatashardItem(Properties properties) {
        super(properties);
        GeoItem.registerSyncedAnimatable(this);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        // The server starts the scan, then every nearby player's game draws it.
        if (level instanceof ServerLevel server) {
            ItemStack stack = player.getItemInHand(hand);
            triggerAnim(player, GeoItem.getOrAssignId(stack, server), "main", "scan");
            ScanPulse.spawn(server, player);
            server.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.DATASHARD_SCAN.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
            player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item.chromeneon.datashard.tooltip", ScanPulse.RANGE)
                .withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<DatashardItem>("main", 3, state -> state.setAndContinue(IDLE))
                .triggerableAnim("scan", SCAN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new DatashardRenderer.Provider());
    }
}
