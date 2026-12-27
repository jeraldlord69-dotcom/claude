package cntest;

import com.chromeneon.registry.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;

/** Test-only mod. It never ships: it plays through the stage on a real server and prints PASS or FAIL. */
@Mod("cntest")
public class CnTest {
    static int fails; static int ticks = -1; static ServerPlayer player; static ItemStack shard; static Stage2 two; static Stage3 three; static Stage4 four; static Stage5 five; static Stage6 six; static Stage7 seven; static Stage8 eight; static Stage9 nine; static Stage10 ten; static Stage11 eleven; static Stage12 twelve; static Stage13 thirteen; static Stage14 fourteen; static Stage15 fifteen; static Stage16 sixteen; static Stage17 seventeen; static Stage18 eighteen;
    static void check(String what, boolean ok) { if (!ok) fails++; System.out.println("[CNTEST] " + (ok ? "PASS " : "FAIL ") + what); }

    public CnTest() {
        // /cnfit <type> <tier>: fits an implant without a chair, so pictures and two-player tests can start quickly
        net.minecraftforge.event.RegisterCommandsEvent.BUS.addListener((net.minecraftforge.event.RegisterCommandsEvent e) -> { var root = net.minecraft.commands.Commands.literal("cnfit");
            for (var type : com.chromeneon.cyberware.ImplantType.values()) root.then(net.minecraft.commands.Commands.literal(type.id()).then(net.minecraft.commands.Commands.argument("tier", net.minecraft.commands.arguments.IntegerArgument.integer(0, 5)).executes(c -> {
                var p = c.getSource().getPlayerOrException(); int tier = net.minecraft.commands.arguments.IntegerArgument.getInteger(c, "tier"); var body = com.chromeneon.cyberware.Cyberware.of(p);
                int slot = 0; for (int i = type.system.slots - 1; i >= 0; i--) if (body.get(type.system, i).isEmpty()) slot = i; // the first free slot, or the one that has it already
                for (int i = 0; i < type.system.slots; i++) if (body.get(type.system, i).getItem() instanceof com.chromeneon.item.ImplantItem old && old.type == type) slot = i;
                if (tier == 0) body.remove(p, type.system, slot); else { p.getInventory().setItem(30, new ItemStack(ModItems.IMPLANTS.get(type).get(tier - 1).get())); System.out.println("[CNCLIENT] fit " + type + " " + body.fit(p, type.system, slot, 30)); p.getInventory().setItem(30, ItemStack.EMPTY); } p.setHealth(20); return 1; })));
            e.getDispatcher().register(root);
            var more = net.minecraft.commands.Commands.literal("cnaug"); // slots an augment into the first implant that takes it
            for (var augment : com.chromeneon.cyberware.Augment.values()) more.then(net.minecraft.commands.Commands.literal(augment.id()).executes(c -> {
                var p = c.getSource().getPlayerOrException(); var body = com.chromeneon.cyberware.Cyberware.of(p); boolean done = false; p.getInventory().setItem(30, com.chromeneon.item.AugmentItem.of(augment));
                for (var system : com.chromeneon.cyberware.BodySystem.values()) for (int i = 0; i < system.slots && !done; i++) done = body.slotIn(p, system, i, com.chromeneon.cyberware.Augment.in(body.get(system, i)).size(), 30);
                p.getInventory().setItem(30, ItemStack.EMPTY); System.out.println("[CNCLIENT] augment " + augment + " " + done); return 1; }));
            e.getDispatcher().register(more);
            var chips = net.minecraft.commands.Commands.literal("cnhack"); // one more quickhack in the deck, or "none" to empty it
            chips.then(net.minecraft.commands.Commands.literal("none").executes(c -> { com.chromeneon.cyberware.Hack.put(com.chromeneon.cyberware.Cyberware.of(c.getSource().getPlayerOrException()).fitted(com.chromeneon.cyberware.ImplantType.CYBERDECK), java.util.List.of()); return 1; }));
            for (var hack : com.chromeneon.cyberware.Hack.values()) chips.then(net.minecraft.commands.Commands.literal(hack.id()).executes(c -> { var p = c.getSource().getPlayerOrException(); var body = com.chromeneon.cyberware.Cyberware.of(p); p.getInventory().setItem(30, com.chromeneon.item.QuickhackItem.of(hack)); System.out.println("[CNCLIENT] hack " + hack + " " + body.hackIn(p, 30, com.chromeneon.cyberware.Hack.in(body.fitted(com.chromeneon.cyberware.ImplantType.CYBERDECK)).size())); p.getInventory().setItem(30, ItemStack.EMPTY); return 1; }));
            e.getDispatcher().register(chips);
            var moves = net.minecraft.commands.Commands.literal("cnmove"); // makes every fighter begin this move now
            for (var move : com.chromeneon.mob.Fighter.Move.values()) moves.then(net.minecraft.commands.Commands.literal(move.name().toLowerCase()).executes(c -> { for (var f : c.getSource().getLevel().getEntitiesOfClass(com.chromeneon.mob.Fighter.class, new net.minecraft.world.phys.AABB(c.getSource().getLevel().getServer().getPlayerList().getPlayers().getFirst().blockPosition()).inflate(40))) { f.setTarget(c.getSource().getLevel().getServer().getPlayerList().getPlayers().getFirst()); Stage7.begin(f, move); System.out.println("[CNCLIENT] " + f + " begins " + move + " at " + f.getTarget() + " " + f.tickCount); } return 1; }));
            e.getDispatcher().register(moves); });
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) { CnClient.init(); return; }
        if (java.nio.file.Files.exists(java.nio.file.Path.of("play.txt"))) return; // a server to play on, without the tests
        ServerStartedEvent.BUS.addListener((ServerStartedEvent e) -> { try { Stage16.pause(true); run(e.getServer()); ticks = 0; } catch (Throwable t) { t.printStackTrace(); check("no crash: " + t, false); end(e.getServer()); } });
        TickEvent.ServerTickEvent.Post.BUS.addListener((TickEvent.ServerTickEvent.Post e) -> { if (ticks < 0) return;
            player.getCooldowns().tick();
            int t = ++ticks - 80; // give the world time to load first
            if (java.nio.file.Files.exists(java.nio.file.Path.of("night.txt"))) { if (t == 0) seven = new Stage7(player); if (seven != null) { seven.tick(); if (seven.finished) end(e.server()); } return; }
            if (t == 0) two = new Stage2(player);
            if (two != null && two.finished && three == null) three = new Stage3(player);
            if (three != null && nine == null && Integer.getInteger("cn.from", 0) == 9) { four = new Stage4(three.player); five = new Stage5(four); six = new Stage6(five); seven = new Stage7(six); eight = new Stage8(seven); nine = new Stage9(eight); return; }
            if (three != null && twelve == null && eleven == null && Integer.getInteger("cn.from", 0) > 10) { four = new Stage4(three.player); five = new Stage5(four); six = new Stage6(five); seven = new Stage7(six); eight = new Stage8(seven); nine = new Stage9(eight); ten = new Stage10(nine); eleven = new Stage11(ten); if (Integer.getInteger("cn.from") > 11) twelve = new Stage12(eleven); if (Integer.getInteger("cn.from") > 12) thirteen = new Stage13(twelve); if (Integer.getInteger("cn.from") > 13) fourteen = new Stage14(thirteen); if (Integer.getInteger("cn.from") > 14) fifteen = new Stage15(fourteen); if (Integer.getInteger("cn.from") > 15) sixteen = new Stage16(fifteen); if (Integer.getInteger("cn.from") > 16) seventeen = new Stage17(sixteen); if (Integer.getInteger("cn.from") > 17) eighteen = new Stage18(sixteen); return; }
            if (three != null && four == null) { three.tick(); if (three.finished) four = new Stage4(three.player); } else if (four != null && five == null) { four.tick(); if (four.finished) five = new Stage5(four); } else if (five != null) { if (eighteen != null) { eighteen.tick(); if (eighteen.finished) end(e.server()); } else if (seventeen != null) { seventeen.tick(); if (seventeen.finished) eighteen = new Stage18(sixteen); } else if (sixteen != null) { sixteen.tick(); if (sixteen.finished) seventeen = new Stage17(sixteen); } else if (fifteen != null) { fifteen.tick(); if (fifteen.finished) sixteen = new Stage16(fifteen); } else if (fourteen != null) { fourteen.tick(); if (fourteen.finished) fifteen = new Stage15(fourteen); } else if (thirteen != null) { thirteen.tick(); if (thirteen.finished) fourteen = new Stage14(thirteen); } else if (twelve != null) { twelve.tick(); if (twelve.finished) thirteen = new Stage13(twelve); } else if (eleven != null) { eleven.tick(); if (eleven.finished) twelve = new Stage12(eleven); } else if (ten != null) { ten.tick(); if (ten.finished) eleven = new Stage11(ten); } else if (nine != null) { nine.tick(); if (nine.finished) ten = new Stage10(nine); } else if (eight != null) { eight.tick(); if (eight.finished) nine = new Stage9(eight); } else if (seven != null) { seven.tick(); if (seven.finished) eight = new Stage8(seven); } else if (six != null) { six.tick(); if (six.finished) seven = new Stage7(six); } else { five.tick(); if (five.finished) six = new Stage6(five); } }
            else if (two != null) two.tick(); });
    }
    static void end(MinecraftServer s) { ticks = -1; System.out.println("[CNTEST] DONE fails=" + fails); s.halt(false); }

    static void run(MinecraftServer server) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamerule minecraft:spawn_mobs false"); // monsters would walk into the tests
        ServerLevel level = server.overworld();
        Item item = ModItems.DATASHARD.get();
        shard = new ItemStack(item);
        check("item id", BuiltInRegistries.ITEM.getKey(item).toString().equals("chromeneon:datashard"));
        check("sound registered", BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.parse("chromeneon:item.datashard.scan")));
        check("creative tab registered", ModTabs.MAIN.get() != null);

        var profile = new GameProfile(UUID.randomUUID(), "Tester");
        player = new ServerPlayer(server, level, profile, ClientInformation.createDefault());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
    }
}
