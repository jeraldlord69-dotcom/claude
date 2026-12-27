package com.chromeneon.network;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.Look;
import com.chromeneon.weapon.Gunner;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

/** The messages the mod sends. To the server: "I pressed an implant key" and "I leap at that one". Back: "this is your body now" and "this is what that player looks like". */
public final class Network {
    private record Use(int action) {}
    private record Leap(int target) {}
    private record Show(CompoundTag body) {}
    private record Seen(int player, Look look) {}
    private record Fire(float yaw, float pitch) {}
    private record Hands(int what) {}
    private record Acted(int player, int act, int count) {}
    private record Hit(int kind) {}
    private record Work(CompoundTag jobs) {}
    private record Damage(int target, float amount, int kind) {}
    private record Deck(int what, int a, int b) {}
    private record Fit(int what, int which) {}
    private record Learn(int perk) {}
    private record Hacked(int target, int hack, int time) {}
    private record Pinged(int[] who, int time) {}

    /** For the Deck message: slot a quickhack in from your bag, take one out, or choose the one to use. */
    public static final int SLOT_IN = 0, SLOT_OUT = 1, PICK = 2;

    /** For the Hands message: things you do with a gun besides shooting. */
    public static final int RELOAD = 0, AIM = 1, LOWER = 2;

    /** For the Learn message, in place of a perk: forget all of them. */
    public static final int FORGET = 999;

    private static final SimpleChannel CHANNEL = ChannelBuilder.named(ChromeNeon.id("main")).networkProtocolVersion(10).simpleChannel()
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
                for (int n : new int[] {message.player, look.spine(), look.legs(), look.gorilla(), look.mantis(), look.ankles(), look.wire(), look.launcher(), look.kiln()}) out.writeVarInt(n);
                out.writeBoolean(look.bladesOut()).writeBoolean(look.hidden()).writeBoolean(look.raging());
            }).decoder(in -> new Seen(in.readVarInt(), new Look(in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readVarInt(), in.readBoolean(), in.readBoolean(), in.readBoolean())))
            .consumerMainThread((message, context) -> com.chromeneon.client.body.Looks.receive(message.player, message.look)).add()
            .messageBuilder(Show.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Show message, FriendlyByteBuf out) -> out.writeNbt(message.body)).decoder(in -> new Show(in.readNbt()))
            .consumerMainThread((message, context) -> com.chromeneon.client.CyberHud.receive(message.body)).add()
            .messageBuilder(Work.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Work message, FriendlyByteBuf out) -> out.writeNbt(message.jobs)).decoder(in -> new Work(in.readNbt()))
            .consumerMainThread((message, context) -> com.chromeneon.client.CyberHud.receiveJobs(message.jobs)).add()
            .messageBuilder(Fire.class).direction(PacketFlow.SERVERBOUND)
            .encoder((Fire message, FriendlyByteBuf out) -> out.writeFloat(message.yaw).writeFloat(message.pitch)).decoder(in -> new Fire(in.readFloat(), in.readFloat()))
            .consumerMainThread((message, context) -> {
                ServerPlayer player = context.getSender();
                if (player != null) Gunner.of(player).fire(player, message.yaw, message.pitch);
            }).add()
            .messageBuilder(Hands.class).direction(PacketFlow.SERVERBOUND)
            .encoder((Hands message, FriendlyByteBuf out) -> out.writeVarInt(message.what)).decoder(in -> new Hands(in.readVarInt()))
            .consumerMainThread((message, context) -> {
                ServerPlayer player = context.getSender();
                if (player == null) return;
                if (message.what == RELOAD) Gunner.of(player).reload(player);
                else Gunner.of(player).aim(player, message.what == AIM);
            }).add()
            .messageBuilder(Acted.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Acted message, FriendlyByteBuf out) -> out.writeVarInt(message.player).writeVarInt(message.act).writeVarInt(message.count)).decoder(in -> new Acted(in.readVarInt(), in.readVarInt(), in.readVarInt()))
            .consumerMainThread((message, context) -> com.chromeneon.client.weapon.Holding.receive(message.player, Gunner.Act.values()[message.act], message.count)).add()
            .messageBuilder(Hit.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Hit message, FriendlyByteBuf out) -> out.writeVarInt(message.kind)).decoder(in -> new Hit(in.readVarInt()))
            .consumerMainThread((message, context) -> com.chromeneon.client.weapon.GunHud.hit(message.kind)).add()
            .messageBuilder(Damage.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Damage message, FriendlyByteBuf out) -> out.writeVarInt(message.target).writeFloat(message.amount).writeVarInt(message.kind)).decoder(in -> new Damage(in.readVarInt(), in.readFloat(), in.readVarInt()))
            .consumerMainThread((message, context) -> com.chromeneon.client.DamageHud.receive(message.target, message.amount, message.kind)).add()
            .messageBuilder(Deck.class).direction(PacketFlow.SERVERBOUND)
            .encoder((Deck message, FriendlyByteBuf out) -> out.writeVarInt(message.what).writeVarInt(message.a).writeVarInt(message.b)).decoder(in -> new Deck(in.readVarInt(), in.readVarInt(), in.readVarInt()))
            .consumerMainThread((message, context) -> {
                ServerPlayer player = context.getSender();
                if (player == null || !player.isAlive() || player.isSpectator()) return;
                Cyberware body = Cyberware.of(player);
                if (message.what == SLOT_IN) body.hackIn(player, message.a, message.b);
                else if (message.what == SLOT_OUT) body.hackOut(player, message.a);
                else body.pick(player, message.a);
            }).add()
            .messageBuilder(Fit.class).direction(PacketFlow.SERVERBOUND)
            .encoder((Fit message, FriendlyByteBuf out) -> out.writeVarInt(message.what).writeVarInt(message.which)).decoder(in -> new Fit(in.readVarInt(), in.readVarInt()))
            .consumerMainThread((message, context) -> {
                ServerPlayer player = context.getSender();
                if (player == null || !player.isAlive() || player.isSpectator()) return;
                if (message.what == SLOT_IN) Gunner.of(player).fit(player, message.which);
                else Gunner.of(player).takeOff(player, message.which);
            }).add()
            .messageBuilder(Learn.class).direction(PacketFlow.SERVERBOUND)
            .encoder((Learn message, FriendlyByteBuf out) -> out.writeVarInt(message.perk)).decoder(in -> new Learn(in.readVarInt()))
            .consumerMainThread((message, context) -> {
                ServerPlayer player = context.getSender();
                var perks = com.chromeneon.cyberware.Perk.values();
                if (player == null || !player.isAlive() || player.isSpectator()) return;
                if (message.perk == FORGET) Cyberware.of(player).skills.forget(player);
                else if (message.perk >= 0 && message.perk < perks.length) Cyberware.of(player).skills.take(player, perks[message.perk]);
            }).add()
            .messageBuilder(Hacked.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Hacked message, FriendlyByteBuf out) -> out.writeVarInt(message.target).writeVarInt(message.hack).writeVarInt(message.time)).decoder(in -> new Hacked(in.readVarInt(), in.readVarInt(), in.readVarInt()))
            .consumerMainThread((message, context) -> com.chromeneon.client.HackMarks.receive(message.target, message.hack, message.time)).add()
            .messageBuilder(Pinged.class).direction(PacketFlow.CLIENTBOUND)
            .encoder((Pinged message, FriendlyByteBuf out) -> out.writeVarIntArray(message.who).writeVarInt(message.time)).decoder(in -> new Pinged(in.readVarIntArray(128), in.readVarInt()))
            .consumerMainThread((message, context) -> com.chromeneon.client.HackMarks.pinged(message.who, message.time)).add()
            .build();

    /** Called once at start, so the channel exists before anyone joins. */
    public static void init() {}

    public static void use(Cyberware.Action action) {
        CHANNEL.send(new Use(action.ordinal()), PacketDistributor.SERVER.noArg());
    }

    public static void fire(float yaw, float pitch) { CHANNEL.send(new Fire(yaw, pitch), PacketDistributor.SERVER.noArg()); }
    public static void hands(int what) { CHANNEL.send(new Hands(what), PacketDistributor.SERVER.noArg()); }

    /** Shows everyone nearby what a player does with a weapon. Their own game already knows about most of it. */
    public static void act(ServerPlayer player, Gunner.Act act, int count, boolean self) {
        CHANNEL.send(new Acted(player.getId(), act.ordinal(), count), (self ? PacketDistributor.TRACKING_ENTITY_AND_SELF : PacketDistributor.TRACKING_ENTITY).with(player));
    }

    /** Tells a shooter that a round hit: 0 body, 1 head, 2 the last one it needed. */
    public static void hit(ServerPlayer shooter, int kind) { CHANNEL.send(new Hit(kind), PacketDistributor.PLAYER.with(shooter)); }

    /** Tells a player how much damage one of their hits did. */
    static void damage(ServerPlayer player, Entity target, float amount, int kind) { if (player.connection != null) CHANNEL.send(new Damage(target.getId(), amount, kind), PacketDistributor.PLAYER.with(player)); }

    /** Fits an attachment from this place in your bag to the gun you hold, or takes this one off. */
    public static void fit(int what, int which) { CHANNEL.send(new Fit(what, which), PacketDistributor.SERVER.noArg()); }

    /** Learns a perk, or forgets all of them. */
    public static void learn(int perk) { CHANNEL.send(new Learn(perk), PacketDistributor.SERVER.noArg()); }

    public static void deck(int what, int a, int b) { CHANNEL.send(new Deck(what, a, b), PacketDistributor.SERVER.noArg()); }

    /** Shows everyone nearby that a quickhack works on someone, or with a time of 0 that it stopped. */
    public static void hacked(Entity target, com.chromeneon.cyberware.Hack hack, int time) { CHANNEL.send(new Hacked(target.getId(), hack.ordinal(), time), PacketDistributor.TRACKING_ENTITY_AND_SELF.with(target)); }

    /** Tells a player where the enemies around them are. */
    public static void pinged(ServerPlayer player, int[] who, int time) { if (player.connection != null) CHANNEL.send(new Pinged(who, time), PacketDistributor.PLAYER.with(player)); }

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

    /** Tells a player which jobs they have. */
    public static void jobs(ServerPlayer player, CompoundTag jobs) { CHANNEL.send(new Work(jobs), PacketDistributor.PLAYER.with(player)); }

    private Network() {}
}
