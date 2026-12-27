package com.chromeneon.item;

import com.chromeneon.mob.Cyberpsycho;
import com.chromeneon.mob.Spots;
import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Comes with a job from the fixer. Right click outside, and the cyberpsycho it is about finds you. */
public class ContractItem extends GadgetItem {
    private static final String[] WAYS = {"south", "west", "north", "east"};

    private final boolean rook; // the black one, for Sable Rook

    public ContractItem(String name, boolean rook, Properties properties) {
        super(name, properties);
        this.rook = rook;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer hunter)) return InteractionResult.SUCCESS;
        String problem = server.getDifficulty() == Difficulty.PEACEFUL ? "peaceful" : !server.canSeeSky(player.blockPosition()) ? "inside"
                : !server.getEntitiesOfClass(Cyberpsycho.class, player.getBoundingBox().inflate(96), other -> !other.hasHome()).isEmpty() ? "already" : null;
        BlockPos at = problem != null ? null : Spots.near(server, player.blockPosition(), 20, 28, rook ? ModEntities.ROOK.get() : ModEntities.CYBERPSYCHO.get());
        if (at == null) {
            hunter.sendOverlayMessage(Component.translatable("item.chromeneon.contract." + (problem == null ? "no_room" : problem)).withColor(0xFF4D5E));
            return InteractionResult.FAIL;
        }
        Cyberpsycho target = rook ? new com.chromeneon.mob.Rook(ModEntities.ROOK.get(), server) : Cyberpsycho.anyone(server);
        if (target instanceof com.chromeneon.mob.Rook boss) boss.measure((int) server.players().stream().filter(p -> !p.isSpectator() && p.distanceToSqr(player) < 48 * 48).count());
        Vec3 way = player.position().subtract(Vec3.atBottomCenterOf(at));
        target.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, (float) (net.minecraft.util.Mth.atan2(-way.x, way.z) * net.minecraft.util.Mth.RAD_TO_DEG), 0);
        server.addFreshEntity(target);
        target.setTarget(player);
        level.playSound(null, target.getX(), target.getEyeY(), target.getZ(), rook ? ModSounds.ROOK_ARRIVES.get() : ModSounds.PSYCHO_ROAR.get(), SoundSource.HOSTILE, 3, 1);
        int side = Math.floorMod(Math.round((float) (net.minecraft.util.Mth.atan2(way.x, -way.z) * net.minecraft.util.Mth.RAD_TO_DEG) / 90), 4);
        hunter.sendOverlayMessage(Component.translatable(rook ? "item.chromeneon.black_contract.found" : "item.chromeneon.contract.found", Component.translatable("way.chromeneon." + WAYS[side])).withColor(0xFF4D5E));
        player.getItemInHand(hand).consume(1, player);
        return InteractionResult.SUCCESS_SERVER;
    }
}
