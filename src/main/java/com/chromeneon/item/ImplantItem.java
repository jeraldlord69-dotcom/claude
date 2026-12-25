package com.chromeneon.item;

import com.chromeneon.client.ImplantItemRenderer;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.cyberware.Stats;
import com.chromeneon.cyberware.Tier;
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

/** An implant before it is fitted. The Ripperdoc Chair puts it in. */
public class ImplantItem extends Item implements GeoItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final ImplantType type;
    public final Tier tier;

    public ImplantItem(ImplantType type, Tier tier, Properties properties) {
        super(properties);
        this.type = type;
        this.tier = tier;
    }

    /** Humanity it takes away while fitted. */
    public int strain() { return Stats.strain(type, tier); }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withColor(tier.colour);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("implant.chromeneon.tier", tier.number(), tier.title(), type.system.title()).withStyle(ChatFormatting.GRAY));
        switch (type) {
            case KIROSHI -> {
                stat(lines, "scan_range", Stats.scanRange(tier));
                lines.accept(Component.translatable("implant.chromeneon.scan_time", Component.keybind("key.chromeneon.scan"), seconds(Stats.scanTime(tier))).withColor(0x7FD8D2));
                stat(lines, "scan_wait", seconds(Stats.scanCooldown(tier)));
                float night = Stats.nightVision(tier);
                if (Float.isInfinite(night)) lines.accept(Component.translatable("implant.chromeneon.night_always").withColor(0x7FD8D2));
                else stat(lines, "night", (int) night);
                if (tier.number() >= Stats.HEALTH_TIER) lines.accept(Component.translatable("implant.chromeneon.shows_health").withColor(0x7FD8D2));
            }
            case SANDEVISTAN -> {
                lines.accept(Component.translatable("implant.chromeneon.toggle", Component.keybind("key.chromeneon.sandevistan")).withColor(0xE8F4FF));
                stat(lines, "world_speed", Math.round(Stats.worldSpeed(tier) * 100));
                stat(lines, "run", Math.round(Stats.runBonus(tier) * 100));
                stat(lines, "lasts", seconds(Stats.slowTime(tier)));
                stat(lines, "reach", Stats.slowReach(tier));
                stat(lines, "cooldown", seconds(Stats.slowCooldown(tier)));
                lines.accept(Component.translatable("implant.chromeneon.cost", Stats.slowCost(tier)).withColor(0xFF7A86));
            }
            case REINFORCED_TENDONS -> {
                lines.accept(Component.translatable(Stats.airJumps(tier) > 1 ? "implant.chromeneon.air_jumps" : "implant.chromeneon.air_jump", Component.keybind("key.jump")).withColor(0xE8F4FF));
                stat(lines, "jump_height", Stats.jumpHeight(tier));
                stat(lines, "soft_landing", Stats.softLanding(tier));
                stat(lines, "fall_limit", Stats.fallLimit(tier));
            }
            case GORILLA_ARMS -> {
                lines.accept(Component.translatable("implant.chromeneon.empty_hand").withColor(0xE8F4FF));
                stat(lines, "damage", number(Stats.punchDamage(tier)));
                stat(lines, "speed", number(Stats.punchSpeed(tier)));
                stat(lines, "knockback", number(Stats.punchKnockback(tier)));
                stat(lines, "wave", number(Stats.waveReach(tier)));
            }
            case MANTIS_BLADES -> {
                lines.accept(Component.translatable("implant.chromeneon.blades", Component.keybind("key.chromeneon.blades")).withColor(0xE8F4FF));
                stat(lines, "damage", number(Stats.bladeDamage(tier)));
                stat(lines, "speed", number(Stats.bladeSpeed(tier)));
                stat(lines, "bleed", seconds(Stats.bleedTime(tier)));
                lines.accept(Component.translatable("implant.chromeneon.leap", Component.keybind("key.use"), number(Stats.leapRange(tier)), seconds(Stats.leapCooldown(tier))).withColor(0x7FD8D2));
            }
            case BERSERK -> {
                about(lines, Component.keybind("key.chromeneon.sandevistan"));
                stat(lines, "guard", percent(Stats.rageGuard(tier)));
                stat(lines, "power", percent(Stats.ragePower(tier)));
                stat(lines, "kill_heals", number(Stats.rageHeal(tier)));
                stat(lines, "lasts", seconds(Stats.rageTime(tier)));
                stat(lines, "cooldown", seconds(Stats.rageCooldown(tier)));
                lines.accept(Component.translatable("implant.chromeneon.cost", Stats.rageCost(tier)).withColor(0xFF7A86));
            }
            case NEWTON_MODULE -> {
                about(lines);
                stat(lines, "newton", seconds(Stats.newtonSaves(tier)));
            }
            case SECOND_HEART -> {
                about(lines);
                stat(lines, "revive", percent(Stats.reviveHealth(tier)));
                stat(lines, "cooldown_minutes", number(Stats.rest(type, tier) / 1200F));
            }
            case BLOOD_PUMP -> {
                about(lines, Component.keybind("key.chromeneon.blood_pump"));
                stat(lines, "pump", number(Stats.pumpHeal(tier)));
                stat(lines, "cooldown", seconds(Stats.rest(type, tier)));
            }
            case HEAL_ON_KILL -> {
                about(lines);
                stat(lines, "kill_heals", number(Stats.killHeal(tier)));
            }
            case DETOXIFIER -> {
                about(lines);
                stat(lines, "detox", percent(1 - Stats.detoxLeft(tier)));
                if (tier.number() >= Stats.NO_POISON_TIER) lines.accept(Component.translatable("implant.chromeneon.no_poison").withColor(0x7FD8D2));
                if (tier.number() >= Stats.NO_WITHER_TIER) lines.accept(Component.translatable("implant.chromeneon.no_wither").withColor(0x7FD8D2));
            }
            case KERENZIKOV -> {
                about(lines, Component.keybind("key.chromeneon.kerenzikov"));
                stat(lines, "world_speed", percent(Stats.dodgeSpeed(tier)));
                stat(lines, "lasts", seconds(Stats.dodgeTime(tier)));
                stat(lines, "cooldown", seconds(Stats.rest(type, tier)));
            }
            case ADRENO_TRIGGER -> {
                about(lines);
                stat(lines, "run", percent(Stats.adrenoSpeed(tier)));
                stat(lines, "lasts", seconds(Stats.adrenoTime(tier)));
            }
            case SUBDERMAL_ARMOR -> {
                about(lines);
                stat(lines, "armor", Stats.skinArmor(tier));
                if (Stats.skinToughness(tier) > 0) stat(lines, "toughness", Stats.skinToughness(tier));
            }
            case OPTICAL_CAMO -> {
                about(lines, Component.keybind("key.chromeneon.optical_camo"));
                stat(lines, "lasts", seconds(Stats.camoTime(tier)));
                stat(lines, "cooldown", seconds(Stats.rest(type, tier)));
            }
            case SHOCK_N_AWE -> {
                about(lines);
                stat(lines, "chance", percent(Stats.shockChance(tier)));
                stat(lines, "shock", number(Stats.shockDamage(tier)));
                stat(lines, "reach", number(Stats.shockReach(tier)));
            }
            case TITANIUM_BONES -> {
                about(lines);
                stat(lines, "health", number(Stats.bonesHealth(tier) / 2F));
            }
            case DENSE_MARROW -> {
                about(lines);
                stat(lines, "power", percent(Stats.marrowPower(tier)));
            }
            case BALLISTIC_COPROCESSOR -> {
                about(lines);
                stat(lines, "bounces", Stats.bounces(tier));
                stat(lines, "bounce_angle", Stats.bounceAngle(tier));
                stat(lines, "bounce_power", percent(Stats.bouncePower(tier)));
            }
            case SMART_LINK -> {
                about(lines);
                stat(lines, "link_range", Stats.linkRange(tier));
                stat(lines, "link_cone", Stats.linkCone(tier));
                stat(lines, "link_power", percent(Stats.linkPower(tier)));
            }
            case MONOWIRE -> {
                about(lines);
                stat(lines, "damage", number(Stats.wireDamage(tier)));
                stat(lines, "speed", number(Stats.wireSpeed(tier)));
                stat(lines, "wire_reach", number(3 + Stats.wireReach(tier)));
            }
            case FORTIFIED_ANKLES -> {
                about(lines, Component.keybind("key.sneak"), Component.keybind("key.jump"));
                stat(lines, "leap_height", Stats.leapHeight(tier));
                stat(lines, "soft_landing", Stats.leapLanding(tier));
            }
        }
        lines.accept(Component.translatable("implant.chromeneon.strain", strain()).withColor(0xFF7A86));
    }

    private static void stat(Consumer<Component> lines, String key, Object value) {
        lines.accept(Component.translatable("implant.chromeneon." + key, value).withColor(0x7FD8D2));
    }

    /** What it does, in one line. */
    private void about(Consumer<Component> lines, Object... keys) { lines.accept(Component.translatable("implant.chromeneon.about." + type.id(), keys).withColor(0xE8F4FF)); }
    private static int percent(float part) { return Math.round(part * 100); }

    private static String number(float value) { return value == (int) value ? String.valueOf((int) value) : String.valueOf(value); }

    /** Turns ticks into seconds without a needless ".0". */
    private static String seconds(int ticks) {
        return ticks % 20 == 0 ? String.valueOf(ticks / 20) : String.valueOf(ticks / 20F);
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) { consumer.accept(new ImplantItemRenderer.Provider(type.id(), type.id() + "_" + tier.number())); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ImplantItem>("main", 0, state -> state.setAndContinue(IDLE)));
    }
}
