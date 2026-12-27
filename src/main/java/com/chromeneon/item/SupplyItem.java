package com.chromeneon.item;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.registry.ModEffects;
import com.chromeneon.registry.ModSounds;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** Medicine and boosters: hold right click for a moment. */
public class SupplyItem extends GadgetItem {
    public enum Kind {
        /** Ticks to use it, and ticks until you can use another one. */
        FIRST_AID(20, 400), SLOW_FIX(16, 300), HEALTH_BOOSTER(24, 600), RAM_JOLT(16, 600), SPRINT_BOOSTER(24, 600), RED_HAZE(24, 1200);

        public final int use, rest;

        Kind(int use, int rest) {
            this.use = use;
            this.rest = rest;
        }

        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final float AID = 8, HAZE_POWER = 0.25F, HAZE_PRICE = 15;
    public static final int FIX_TIME = 200, HEALTH_TIME = 3600, SPRINT_TIME = 3600, HAZE_TIME = 600;
    public final Kind kind;

    public SupplyItem(Kind kind, Properties properties) {
        super(kind.id(), properties);
        this.kind = kind;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        var skills = user instanceof Player player ? com.chromeneon.cyberware.Skills.of(player) : null;
        return skills == null ? kind.use : Math.round(kind.use * skills.perk.medicineSpeed());
    }
    private boolean heals() { return kind == Kind.FIRST_AID || kind == Kind.SLOW_FIX; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return kind == Kind.SLOW_FIX ? ItemUseAnimation.BOW : ItemUseAnimation.DRINK; }

    private void sound(LivingEntity user, SoundEvent sound) { user.level().playSound(null, user.getX(), user.getEyeY(), user.getZ(), sound, SoundSource.PLAYERS, 0.8F, 1); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer someone) {
            boolean useless = kind == Kind.FIRST_AID && player.getHealth() >= player.getMaxHealth() || kind == Kind.RAM_JOLT && Cyberware.of(someone).tier(ImplantType.CYBERDECK) == null;
            if (useless) {
                someone.sendOverlayMessage(Component.translatable("hud.chromeneon.useless." + kind.id()));
                return InteractionResult.FAIL;
            }
            sound(player, (kind == Kind.SLOW_FIX ? ModSounds.INJECT : ModSounds.INHALE).get());
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(user instanceof ServerPlayer player)) return stack;
        var perk = Cyberware.of(player).skills.perk;
        switch (kind) {
            case FIRST_AID -> player.heal(AID * perk.medicine(stack.getCount()));
            case SLOW_FIX -> player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Math.round(FIX_TIME * perk.medicine(stack.getCount())), 1, false, false, true));
            case HEALTH_BOOSTER -> player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, HEALTH_TIME, 1, false, false, true));
            case RAM_JOLT -> {
                Cyberware body = Cyberware.of(player);
                body.ram = body.ramLimit();
                body.changeHumanity(player, 0);
            }
            case SPRINT_BOOSTER -> {
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, SPRINT_TIME, 0, false, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.HASTE, SPRINT_TIME, 0, false, false, true));
            }
            case RED_HAZE -> {
                player.addEffect(new MobEffectInstance(ModEffects.RED_HAZE.getHolder().orElseThrow(), HAZE_TIME, 0, false, false, true));
                Cyberware.of(player).changeHumanity(player, -HAZE_PRICE);
            }
        }
        if (kind != Kind.SLOW_FIX) sound(player, ModSounds.BOOST.get());
        if (heals()) {
            perk.medicated(player);
            perk.supplied(stack);
        }
        player.getCooldowns().addCooldown(stack, Math.round(kind.rest * (heals() ? perk.medicineRest(true) : 1)));
        stack.consume(1, player);
        return stack;
    }
}
