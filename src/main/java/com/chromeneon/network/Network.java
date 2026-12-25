package com.chromeneon.network;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Look;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** The messages the mod sends. To the server: "I pressed an implant key" and "I leap at that one". Back: "this is your body now" and "this is what that player looks like". */
public final class Network {
    private record Use(int action) {}
    private record Leap(int target) {}
    private record Show(CompoundTag body) {}
    private record Seen(int player, Look look) {}

    private static final SimpleChannel CHANNEL = ChannelBuilder.named(ChromeNeon.id("main")).networkProtocolVersion(2).simpleChannel()
            .messageBuilder(Use.class).direction(PacketFlow.SERVERBOUND)
            .encoder((Use message, FriendlyByteBuf out) -> out.writeVarInt(message.action)).decoder(in -> new Use(in.readVarInt()))
            .consumerMainThread((message, context) -> {
                ServerPlayer player = context.getSender();
                var actions = Cyberware.Action.values();
                if (player != null && message.action >= 0 && message.action < actions.length) Cyberware.of(player).use(player, actions[message.action]);
            }).add()
            .messageBuilder(Leap.class).direction(PacketFlow.SERVERBOUND)
            .encoder((Leap message, FriendlyByteBuf out) -> out.writeVarInt(message.target)).decoder(in -> new Leap(in.readVarInt()))
            .consumerMainThread((message, context) -> {
                ServerPlayer player = context.getSender();
                if (player != null) Cyberware.of(player).leap(player, message.target);
            }).add()
            .messageBuilder(Seen.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Seen message, FriendlyByteBuf out) -> {
                Look look = message.look;
                for (int n : new int[] {message.player, look.spine(), look.legs(), look.gorilla(), look.mantis()}) out.writeVarInt(n);
                out.writeBoolean(look.bladesOut());
            }).decoder(in -> new Seen(in.readVarInt(), new Look(in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readBoolean())))
            .consumerMainThread((message, context) -> com.chromeneon.client.body.Looks.receive(message.player, message.look)).add()
            .messageBuilder(Show.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Show message, FriendlyByteBuf out) -> out.writeNbt(message.body)).decoder(in -> new Show(in.readNbt()))
            .consumerMainThread((message, context) -> com.chromeneon.client.CyberHud.receive(message.body)).add()
            .build();

    /** Called once at start, so the channel exists before anyone joins. */
    public static void init() {}

    public static void use(Cyberware.Action action) {
        CHANNEL.send(new Use(action.ordinal()), PacketDistributor.SERVER.noArg());
    }

    public static void leap(int target) { CHANNEL.send(new Leap(target), PacketDistributor.SERVER.noArg()); }

    /** Tells a player, and everyone who can see them, what their implants look like now. */
    public static void look(ServerPlayer player, Look look) {
        CHANNEL.send(new Seen(player.getId(), look), PacketDistributor.TRACKING_ENTITY_AND_SELF.with(player));
    }

    public static void look(ServerPlayer viewer, ServerPlayer seen, Look look) {
        CHANNEL.send(new Seen(seen.getId(), look), PacketDistributor.PLAYER.with(viewer));
    }

    public static void show(ServerPlayer player, CompoundTag body) {
        CHANNEL.send(new Show(body), PacketDistributor.PLAYER.with(player));
    }

    private Network() {}
}
