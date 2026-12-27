package com.chromeneon.item;

import com.chromeneon.client.ImplantItemRenderer;
import com.chromeneon.entity.Bike;
import com.chromeneon.registry.ModData;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModSounds;
import com.geckolib.animatable.client.GeoRenderProvider;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** Right click the ground to put the bike down. Hit it a few times to pick it up again. */
public class BikeItem extends GadgetItem {
    private final int paint;

    public BikeItem(int paint, Properties properties) {
        super("bike", properties);
        this.paint = paint;
    }

    @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) { consumer.accept(new ImplantItemRenderer.Provider("bike", "bike_" + (paint + 1))); }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("entity.chromeneon.bike.charge", stack.getOrDefault(ModData.CHARGE.get(), Bike.FULL) * 100 / Bike.FULL).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        Bike bike = ModEntities.BIKE.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (bike == null) return InteractionResult.FAIL;
        Vec3 at = context.getClickLocation();
        bike.snapTo(at.x, at.y, at.z, context.getRotation(), 0);
        if (!level.noCollision(bike, bike.getBoundingBox().deflate(0.02))) return InteractionResult.FAIL;
        bike.paint(paint);
        bike.charge(context.getItemInHand().getOrDefault(ModData.CHARGE.get(), Bike.FULL));
        if (context.getItemInHand().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) bike.setCustomName(context.getItemInHand().getHoverName());
        level.addFreshEntity(bike);
        level.playSound(null, at.x, at.y, at.z, ModSounds.BIKE_START.get(), SoundSource.PLAYERS, 0.7F, 1.15F);
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.SUCCESS_SERVER;
    }
}
