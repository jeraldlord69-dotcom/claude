package com.chromeneon.item;

import com.chromeneon.client.ImplantItemRenderer;
import com.chromeneon.cyberware.Augment;
import com.chromeneon.registry.ModItems;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** An augment before it is slotted into an implant, in the Ripperdoc Chair. */
public class AugmentItem extends Item implements GeoItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final Augment augment;

    public AugmentItem(Augment augment, Properties properties) {
        super(properties);
        this.augment = augment;
    }

    public static ItemStack of(Augment augment) { return new ItemStack(ModItems.AUGMENTS.get(augment).get()); }

    @Override public Component getName(ItemStack stack) { return super.getName(stack).copy().withColor(augment.colour()); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("augment.chromeneon.kind", augment.where()).withStyle(ChatFormatting.GRAY));
        lines.accept(augment.buff().copy().withColor(0x7FD8D2));
        lines.accept(augment.price().copy().withColor(augment.priced ? 0xFF7A86 : 0x9CE8A8));
        lines.accept(Component.translatable("augment.chromeneon.how").withColor(0x7886A2));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) { consumer.accept(new ImplantItemRenderer.Provider(augment.id(), augment.id())); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<AugmentItem>("main", 0, state -> state.setAndContinue(IDLE)));
    }
}
