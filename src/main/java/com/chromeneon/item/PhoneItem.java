package com.chromeneon.item;

import com.chromeneon.mob.Calls;
import com.chromeneon.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Right click to call the fixer. He takes a few seconds, and doesn't pick up again for five minutes. */
public class PhoneItem extends GadgetItem {
    public static final int WAIT = 6000;

    public PhoneItem(Properties properties) { super("burner_phone", properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer caller)) return InteractionResult.SUCCESS;
        String answer = "calling";
        if (Calls.near(caller)) answer = "already";
        else if (Calls.expected(caller)) answer = "calling";
        else {
            Calls.call(caller);
            caller.getCooldowns().addCooldown(caller.getItemInHand(hand), WAIT);
        }
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), ModSounds.PHONE_CALL.get(), SoundSource.PLAYERS, 0.8F, 1);
        caller.sendOverlayMessage(Component.translatable("item.chromeneon.burner_phone." + answer).withColor(0xFFBA5C));
        return InteractionResult.SUCCESS_SERVER;
    }
}
