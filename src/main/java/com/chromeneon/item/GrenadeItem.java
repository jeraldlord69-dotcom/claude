package com.chromeneon.item;

import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Grenade;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Right click throws it, and while you sneak it only rolls a few blocks. */
public class GrenadeItem extends GadgetItem {
    private static final int REST = 24;
    public final Grenade.Kind kind;

    public GrenadeItem(Grenade.Kind kind, Properties properties) {
        super(kind.id(), properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer thrower) {
            Vec3 look = thrower.getLookAngle(), side = Vec3.directionFromRotation(0, thrower.getYRot() + 90).scale(hand == InteractionHand.MAIN_HAND ? 0.25 : -0.25), walk = thrower.getKnownMovement();
            double speed = thrower.isCrouching() ? 0.42 : 1.05;
            Grenade.toss(thrower, kind, thrower.getEyePosition().add(look.scale(0.4)).add(side).add(0, -0.2, 0), look.scale(speed).add(walk.x * 0.6, 0.12, walk.z * 0.6));
            for (var each : com.chromeneon.registry.ModItems.GRENADES.values()) thrower.getCooldowns().addCooldown(new ItemStack(each.get()), REST);
            level.playSound(null, thrower.getX(), thrower.getEyeY(), thrower.getZ(), ModSounds.GRENADE_PIN.get(), SoundSource.PLAYERS, 0.7F, 1);
            var perk = com.chromeneon.cyberware.Cyberware.of(thrower).skills.perk;
            perk.supplied(stack);
            if (!perk.keepsGrenade(thrower, kind, stack.getCount())) stack.consume(1, thrower);
        }
        return InteractionResult.SUCCESS;
    }
}
