package com.chromeneon.weapon;

import com.chromeneon.client.ImplantItemRenderer;
import com.chromeneon.registry.ModData;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A gun. Shooting and loading happen in Gunner, and everything you see in your own hands is drawn by client.weapon. */
public class GunItem extends Item implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final Gun gun;

    public GunItem(Gun gun, Properties properties) {
        super(properties);
        this.gun = gun;
    }

    public static int loaded(ItemStack stack) { return stack.getOrDefault(ModData.ROUNDS.get(), 0); }
    public static void load(ItemStack stack, int rounds) { stack.set(ModData.ROUNDS.get(), rounds); }

    /** The use key aims, so it must not also raise a shield in the other hand. */
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) { return hand == InteractionHand.MAIN_HAND ? InteractionResult.CONSUME : InteractionResult.PASS; }
    /** The attack key shoots, so it must not break blocks. */
    @Override public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity user) { return false; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) { return slotChanged || !before.is(now.getItem()); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("weapon.chromeneon.about." + gun.id()).withColor(0xE8F4FF));
        Build build = Build.of(stack);
        stat(lines, "loaded", loaded(stack), build.magazine());
        if (gun.pellets > 1) stat(lines, "pellets", gun.pellets, number(gun.damage * build.damage()));
        else stat(lines, "damage", number(gun.damage * build.damage()));
        stat(lines, "rate", number(Math.round(200F / gun.wait) / 10F));
        stat(lines, "range", Math.round(gun.full * build.reach()));
        if (gun.headshot > 1) stat(lines, "headshot", Math.round((gun.headshot - 1) * 100));
        for (Attachment part : build.parts()) lines.accept(Component.literal("+ ").append(part.title()).withColor(part.colour));
        lines.accept(Component.translatable("weapon.chromeneon.uses", gun.ammo().getName(new ItemStack(gun.ammo()))).withColor(0x9AA8BE));
        lines.accept(Component.translatable("weapon.chromeneon.keys", Component.keybind("key.attack"), Component.keybind("key.use"), Component.keybind("key.chromeneon.reload")).withColor(0x9AA8BE));
        lines.accept(Component.translatable("weapon.chromeneon.fit", Component.keybind("key.chromeneon.gun_parts")).withColor(0x9AA8BE));
    }

    private static void stat(Consumer<Component> lines, String key, Object... values) { lines.accept(Component.translatable("weapon.chromeneon." + key, values).withColor(0x7FD8D2)); }
    static String number(float value) { return Math.abs(value - Math.round(value)) < 0.05F ? String.valueOf(Math.round(value)) : String.valueOf(Math.round(value * 10) / 10F); }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) { consumer.accept(new ImplantItemRenderer.Provider(gun.id(), gun.id(), gun)); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
}
