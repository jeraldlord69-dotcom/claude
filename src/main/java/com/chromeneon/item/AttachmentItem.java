package com.chromeneon.item;

import com.chromeneon.client.ImplantItemRenderer;
import com.chromeneon.weapon.Attachment;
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

/** Something for a gun, before it is fitted. */
public class AttachmentItem extends Item implements GeoItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final Attachment part;

    public AttachmentItem(Attachment part, Properties properties) {
        super(properties);
        this.part = part;
    }

    public static ItemStack of(Attachment part) { return new ItemStack(ModItems.ATTACHMENTS.get(part).get()); }

    @Override public Component getName(ItemStack stack) { return super.getName(stack).copy().withColor(part.colour); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("attachment.chromeneon.kind", part.place.title()).withStyle(ChatFormatting.GRAY));
        lines.accept(part.about().copy().withColor(0x7FD8D2));
        lines.accept(part.price().copy().withColor(0xFFB07A));
        if (part.rare()) lines.accept(Component.translatable("attachment.chromeneon.rare").withColor(0xFFD65A));
        lines.accept(Component.translatable("attachment.chromeneon.how", Component.keybind("key.chromeneon.gun_parts")).withColor(0x7886A2));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) { consumer.accept(new ImplantItemRenderer.Provider(part.id(), part.id())); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<AttachmentItem>("main", 0, state -> state.setAndContinue(IDLE)));
    }
}
