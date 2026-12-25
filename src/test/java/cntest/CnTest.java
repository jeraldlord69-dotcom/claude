package cntest;

import com.chromeneon.entity.ScanPulse;
import com.chromeneon.item.DatashardItem;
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
    static int fails; static int ticks = -1; static ServerPlayer player; static ItemStack shard; static Stage2 two;
    static void check(String what, boolean ok) { if (!ok) fails++; System.out.println("[CNTEST] " + (ok ? "PASS " : "FAIL ") + what); }

    public CnTest() {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) { CnClient.init(); return; }
        ServerStartedEvent.BUS.addListener((ServerStartedEvent e) -> { try { run(e.getServer()); ticks = 0; } catch (Throwable t) { t.printStackTrace(); check("no crash: " + t, false); end(e.getServer()); } });
        TickEvent.ServerTickEvent.Post.BUS.addListener((TickEvent.ServerTickEvent.Post e) -> { if (ticks < 0) return;
            player.getCooldowns().tick();
            int t = ++ticks - 80; // give the world time to load first
            if (t == 0) useIt((ServerLevel) player.level());
            if (t == 20) check("one scan wave exists for others to see", pulses(player) == 1);
            if (t == ScanPulse.LIFE + 5) check("the wave removes itself", pulses(player) == 0);
            if (t == DatashardItem.COOLDOWN_TICKS - 5) check("still cooling down just before 4 s", player.getCooldowns().isOnCooldown(shard));
            if (t == DatashardItem.COOLDOWN_TICKS + 5) { check("ready again after 4 s", !player.getCooldowns().isOnCooldown(shard)); two = new Stage2(player); }
            if (two != null) { two.tick(); if (two.finished) end(e.server()); } });
    }
    static void useIt(ServerLevel level) {
        InteractionResult first = player.gameMode.useItem(player, level, shard, InteractionHand.MAIN_HAND);
        check("right click works", first.consumesAction());
        check("cooldown starts", player.getCooldowns().isOnCooldown(shard));
        check("second click blocked by cooldown", !player.gameMode.useItem(player, level, shard, InteractionHand.MAIN_HAND).consumesAction());
        check("item is not used up", shard.getCount() == 1);
    }
    static int pulses(ServerPlayer p) { return ((ServerLevel) p.level()).getEntitiesOfClass(ScanPulse.class, p.getBoundingBox().inflate(4)).size(); }
    static void end(MinecraftServer s) { ticks = -1; System.out.println("[CNTEST] DONE fails=" + fails); s.halt(false); }

    static void run(MinecraftServer server) {
        ServerLevel level = server.overworld();
        Item item = ModItems.DATASHARD.get();
        shard = new ItemStack(item);
        check("item id", BuiltInRegistries.ITEM.getKey(item).toString().equals("chromeneon:datashard"));
        check("sound registered", BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.parse("chromeneon:item.datashard.scan")));
        check("creative tab registered", ModTabs.MAIN.get() != null);

        Item[] g = {Items.GLASS_PANE, Items.REDSTONE, Items.LAPIS_LAZULI, Items.GOLD_NUGGET};
        Item c = BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:copper_ingot"));
        List<ItemStack> grid = new ArrayList<>();
        for (Item i : new Item[]{c, g[0], c, g[1], g[2], g[1], c, g[3], c}) grid.add(new ItemStack(i));
        var input = CraftingInput.of(3, 3, grid);
        var recipe = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        check("recipe crafts a datashard", recipe.isPresent() && recipe.get().value().assemble(input).is(item));
        check("recipe unlock loaded", server.getAdvancements().get(Identifier.parse("chromeneon:recipes/datashard")) != null);

        var profile = new GameProfile(UUID.randomUUID(), "Tester");
        player = new ServerPlayer(server, level, profile, ClientInformation.createDefault());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
        player.setItemInHand(InteractionHand.MAIN_HAND, shard);
        float[] at = {0, 1, 3.5F, 8, 11.9F, 12};
        for (float d : at) check("wave reaches " + d + " blocks on time", Math.abs(ScanPulse.radius(ScanPulse.arrival(d)) - d) < 0.05F);

    }
}
