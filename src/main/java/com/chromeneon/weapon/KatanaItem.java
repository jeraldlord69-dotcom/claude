package com.chromeneon.weapon;

import com.chromeneon.ChromeNeon;
import com.chromeneon.client.ImplantItemRenderer;
import com.chromeneon.entity.Burst;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Tier;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.UseEffects;
import net.minecraft.world.phys.Vec3;

/** A long, quick sword. Holding the use key guards: it softens blows from the front, and sends arrows and bullets back where you look. */
public class KatanaItem extends Item implements GeoItem {
    /** A diamond sword does 7 damage 1.6 times a second, a netherite one 8. */
    public static final float DAMAGE = 7, SPEED = 1.8F, GUARD = 0.5F;
    private static final ToolMaterial STEEL = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1700, 8, 3, 14, ItemTags.DIAMOND_TOOL_MATERIALS);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    /** Which model it has, and the part of a blow that still gets through a guard. */
    public final String id;
    private final float guard;

    public KatanaItem(String id, float damage, float speed, float guard, Properties properties) {
        super(properties.sword(STEEL, damage - 1 - 3, speed - 4)
                .component(DataComponents.USE_EFFECTS, new UseEffects(false, false, 0.55F))
                .delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(0.05F, 0.5F,
                        List.of(new BlocksAttacks.DamageReduction(75, Optional.empty(), 0, 1 - guard)), new BlocksAttacks.ItemDamageFunction(2, 1, 0.5F),
                        Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)), ModSounds.KATANA_BLOCK.getHolder().map(h -> h), Optional.empty())));
        this.id = id;
        this.guard = guard;
    }

    public static boolean guarding(LivingEntity user) { return user.isUsingItem() && user.getUseItem().getItem() instanceof KatanaItem; }

    /** Whether this player's sword is in the way of something flying at them. If it is, it is already on its way back. */
    public static boolean deflects(ServerPlayer player, Projectile shot) {
        if (!guarding(player)) return false;
        Vec3 way = shot.getDeltaMovement();
        if (way.lengthSqr() < 1.0E-4 || way.normalize().dot(player.getLookAngle()) > -Cyberware.of(player).skills.perk.guardFront()) return false; // only what comes from the front
        deflect(player, shot);
        return true;
    }

    private static void deflect(ServerPlayer player, Projectile shot) {
        Vec3 look = player.getLookAngle();
        double speed = shot.getDeltaMovement().length();
        shot.setPos(player.getEyePosition().add(look.scale(0.7)).subtract(0, 0.15, 0));
        if (shot instanceof Bullet bullet) bullet.turned(player);
        else {
            shot.setOwner(player);
            shot.shoot(look.x, look.y, look.z, (float) Math.max(0.6, speed * 0.9), 1);
            shot.needsSync = true;
        }
        player.getUseItem().hurtAndBreak(1, player, player.getUsedItemHand().asEquipmentSlot());
        Gunner.play(player, ModSounds.KATANA_DEFLECT.get(), 0.9F, 0.92F + player.getRandom().nextFloat() * 0.16F);
        for (ServerPlayer other : player.level().players()) { // right in front of your own eyes they would be huge; you see a glint on the blade instead
            if (other != player) player.level().sendParticles(other, ParticleTypes.ELECTRIC_SPARK, false, false, shot.getX(), shot.getY(), shot.getZ(), 8, 0.05, 0.05, 0.05, 0.35);
        }
        Network.act(player, Gunner.Act.DEFLECT, 0, true);
        com.chromeneon.mob.Jobs.did(player, com.chromeneon.mob.Job.Kind.DEFLECT, 1);
        var goal = player.level().getServer().getAdvancements().get(ChromeNeon.id("main/deflect"));
        if (goal != null) player.getAdvancements().award(goal, "deflected");
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity user) {
        super.hurtEnemy(stack, target, user);
        if (!(user instanceof ServerPlayer player)) return;
        Gunner.play(player, ModSounds.KATANA_CUT.get(), 0.6F, 0.95F + player.getRandom().nextFloat() * 0.1F);
        Vec3 middle = target.position().add(0, target.getBbHeight() * 0.6, 0);
        Burst.spawn(player.level(), Burst.Kind.SLASH, Tier.COPPER, middle.subtract(player.getLookAngle().scale(target.getBbWidth() * 0.5 + 0.35)), player.getYRot(), player.getXRot());
    }

    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.BLOCK; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("weapon.chromeneon.about." + id, Component.keybind("key.use")).withColor(0xE8F4FF));
        lines.accept(Component.translatable("weapon.chromeneon.guard", Math.round((1 - guard) * 100)).withColor(0x7FD8D2));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) { consumer.accept(new ImplantItemRenderer.Provider(id, id)); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
}
