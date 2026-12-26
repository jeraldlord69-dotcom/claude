package com.chromeneon.mob;

import com.chromeneon.registry.ModEntities;
import com.chromeneon.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;

/** Brings the fixer: soon after you call him, and some mornings by himself. */
public final class Calls {
    private static final int ON_HIS_WAY = 70, DAY = 24000;
    private static final float VISIT = 0.2F; // chance each morning
    private record Call(UUID player, long due) {}
    private static final List<Call> WAITING = new ArrayList<>();

    /** Whether a fixer is already close to this player. */
    public static boolean near(ServerPlayer player) { return !player.level().getEntitiesOfClass(Fixer.class, player.getBoundingBox().inflate(64), f -> f.isAlive() && f.doing() != Fixer.LEAVING).isEmpty(); }
    public static boolean expected(ServerPlayer player) { return WAITING.stream().anyMatch(c -> c.player.equals(player.getUUID())); }
    public static void call(ServerPlayer player) { WAITING.add(new Call(player.getUUID(), player.level().getGameTime() + ON_HIS_WAY)); }

    public static void listen() {
        TickEvent.LevelTickEvent.Post.BUS.addListener((TickEvent.LevelTickEvent.Post event) -> {
            if (!(event.level() instanceof ServerLevel level)) return;
            long now = level.getGameTime();
            if (!WAITING.isEmpty()) for (Call call : List.copyOf(WAITING)) {
                ServerPlayer player = level.getServer().getPlayerList().getPlayer(call.player);
                if (player == null) WAITING.remove(call);
                if (player == null || player.level() != level || now < call.due && call.due - now < 2 * ON_HIS_WAY) continue; // the clocks of two worlds can differ
                WAITING.remove(call);
                Fixer fixer = Fixer.arrive(level, player, 4, 10);
                if (fixer == null) fixer = Fixer.arrive(level, player, 1, 5);
                player.sendOverlayMessage(Component.translatable(fixer == null ? "item.chromeneon.burner_phone.no_room" : "item.chromeneon.burner_phone.here").withColor(0xFFBA5C));
            }
            if (level.dimension() != Level.OVERWORLD || now % DAY != 1200 || now < 2 * DAY || level.players().isEmpty() || level.getRandom().nextFloat() >= VISIT) return;
            ServerPlayer host = level.getRandomPlayer();
            if (host != null && !host.isSpectator() && !near(host) && level.canSeeSky(host.blockPosition())) Fixer.arrive(level, host, 14, 30);
        });
    }

    private Calls() {}
}
