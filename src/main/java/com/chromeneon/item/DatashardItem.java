package com.chromeneon.item;

import com.chromeneon.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Right click: a neon pulse that reports how many hostile mobs are close by. */
public class DatashardItem extends Item {
    public static final int RANGE = 12;
    public static final int COOLDOWN_TICKS = 80; // 20 ticks = 1 second

    private static final int CYAN = 0x18F0E0;
    private static final int MAGENTA = 0xFF2E88;
    private static final int YELLOW = 0xF8EE2A;

    public DatashardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        // The server decides what happens, then tells every nearby player's game to show it.
        if (level instanceof ServerLevel server) {
            int hostiles = countHostiles(server, player);
            Component message = hostiles == 0
                    ? Component.translatable("item.chromeneon.datashard.clear").withStyle(ChatFormatting.AQUA)
                    : Component.translatable("item.chromeneon.datashard.hostiles", hostiles)
                            .withStyle(ChatFormatting.LIGHT_PURPLE);
            player.sendOverlayMessage(message);

            ring(server, player, 1.0, 14, CYAN);
            ring(server, player, 1.8, 22, MAGENTA);
            ring(server, player, 2.6, 30, YELLOW);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.4, 0.5, 0.4, 0.05);
            server.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.DATASHARD_PING.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
            player.getCooldowns().addCooldown(player.getItemInHand(hand), COOLDOWN_TICKS);
        }
        return InteractionResult.SUCCESS;
    }

    public static int countHostiles(ServerLevel level, Player player) {
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
                entity -> entity instanceof Enemy && entity.isAlive()).size();
    }

    private static void ring(ServerLevel level, Player player, double radius, int points, int colour) {
        var dust = new DustParticleOptions(colour, 1.1F);
        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2 * i / points;
            level.sendParticles(dust, player.getX() + Math.cos(angle) * radius, player.getY() + 0.15,
                    player.getZ() + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item.chromeneon.datashard.tooltip", RANGE)
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
