package com.chromeneon.item;

import com.chromeneon.client.ImplantItemRenderer;
import com.chromeneon.cyberware.Hack;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.registry.ModItems;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A quickhack on its own little chip, before it is slotted into a Cyberdeck. */
public class QuickhackItem extends Item implements GeoItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final Hack hack;

    public QuickhackItem(Hack hack, Properties properties) {
        super(properties);
        this.hack = hack;
    }

    public static ItemStack of(Hack hack) { return new ItemStack(ModItems.HACKS.get(hack).get()); }

    /** "Combat quickhack, 3 RAM, lasts 5 s" */
    public static Component facts(Hack hack) {
        return hack.time < 20 ? Component.translatable("hack.chromeneon.facts", hack.group.title(), hack.ram) : Component.translatable("hack.chromeneon.facts.time", hack.group.title(), hack.ram, hack.time % 20 == 0 ? String.valueOf(hack.time / 20) : String.format(java.util.Locale.ROOT, "%.1f", hack.time / 20F));
    }

    public static Component needs(Hack hack) { return Component.translatable(hack.from == 1 ? "hack.chromeneon.any" : "hack.chromeneon.needs", Tier.values()[hack.from - 1].numeral); }

    @Override public Component getName(ItemStack stack) { return super.getName(stack).copy().withColor(hack.group.colour); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(facts(hack).copy().withColor(0xA9B6CC));
        lines.accept(hack.about().copy().withColor(0xE8F4FF));
        lines.accept(needs(hack).copy().withColor(0x7886A2));
        lines.accept(Component.translatable("hack.chromeneon.how", Component.keybind("key.chromeneon.quickhacks")).withColor(0x7886A2));
    }

    // One shape for every group, and a picture of its own for each hack
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) { consumer.accept(new ImplantItemRenderer.Provider("quickhack_" + hack.group.id(), "hack_" + hack.id())); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<QuickhackItem>("main", 0, state -> state.setAndContinue(IDLE)));
    }
}
