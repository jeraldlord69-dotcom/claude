package com.chromeneon.network;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.Cyberware;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** The two messages the mod sends: "I pressed an implant key" to the server, and "this is your body now" back. */
public final class Network {
    private record Use(int action) {}
    private record Show(CompoundTag body) {}

    private static final SimpleChannel CHANNEL = ChannelBuilder.named(ChromeNeon.id("main")).networkProtocolVersion(1).simpleChannel()
            .messageBuilder(Use.class).direction(PacketFlow.SERVERBOUND)
            .encoder((Use message, FriendlyByteBuf out) -> out.writeVarInt(message.action)).decoder(in -> new Use(in.readVarInt()))
            .consumerMainThread((message, context) -> {
                ServerPlayer player = context.getSender();
                var actions = Cyberware.Action.values();
                if (player != null && message.action >= 0 && message.action < actions.length) Cyberware.of(player).use(player, actions[message.action]);
            }).add()
            .messageBuilder(Show.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Show message, FriendlyByteBuf out) -> out.writeNbt(message.body)).decoder(in -> new Show(in.readNbt()))
            .consumerMainThread((message, context) -> com.chromeneon.client.CyberHud.receive(message.body)).add()
            .build();

    /** Called once at start, so the channel exists before anyone joins. */
    public static void init() {}

    public static void use(Cyberware.Action action) {
        CHANNEL.send(new Use(action.ordinal()), PacketDistributor.SERVER.noArg());
    }

    public static void show(ServerPlayer player, CompoundTag body) {
        CHANNEL.send(new Show(body), PacketDistributor.PLAYER.with(player));
    }

    private Network() {}
}
