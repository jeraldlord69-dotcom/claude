package cntest;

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
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;

/** Test-only mod. It never ships: it plays through the stage on a real server and prints PASS or FAIL. */
@Mod("cntest")
public class CnTest {
    static int fails; static int ticks = -1; static ServerPlayer player; static ItemStack shard;
    static void check(String what, boolean ok) { if (!ok) fails++; System.out.println("[CNTEST] " + (ok ? "PASS " : "FAIL ") + what); }

    public CnTest() {
        ServerStartedEvent.BUS.addListener((ServerStartedEvent e) -> { try { run(e.getServer()); ticks = 0; } catch (Throwable t) { t.printStackTrace(); check("no crash: " + t, false); end(e.getServer()); } });
        TickEvent.ServerTickEvent.Post.BUS.addListener((TickEvent.ServerTickEvent.Post e) -> { if (ticks < 0) return;
            player.getCooldowns().tick();
            if (ticks == 20) { int n = DatashardItem.countHostiles((ServerLevel) player.level(), player); check("counts 3 nearby zombies, not the far one or the cow (got " + n + ")", n == 3); }
            if (++ticks == DatashardItem.COOLDOWN_TICKS - 5) check("still cooling down just before 4 s", player.getCooldowns().isOnCooldown(shard));
            if (ticks == DatashardItem.COOLDOWN_TICKS + 5) { check("ready again after 4 s", !player.getCooldowns().isOnCooldown(shard)); end(e.server()); } });
    }
    static void end(MinecraftServer s) { ticks = -1; System.out.println("[CNTEST] DONE fails=" + fails); s.halt(false); }

    static void run(MinecraftServer server) {
        ServerLevel level = server.overworld();
        Item item = ModItems.DATASHARD.get();
        shard = new ItemStack(item);
        check("item id", BuiltInRegistries.ITEM.getKey(item).toString().equals("chromeneon:datashard"));
        check("sound registered", BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.parse("chromeneon:item.datashard.ping")));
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
        check("no hostiles at first", DatashardItem.countHostiles(level, player) == 0);
        var zombieType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("minecraft:zombie"));
        var cowType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("minecraft:cow"));
        for (int i = 0; i < 3; i++) { Entity e = zombieType.create(level, EntitySpawnReason.COMMAND); ((Mob) e).setNoAi(true); e.setPos(player.getX() + 3 + i, player.getY(), player.getZ()); level.addFreshEntity(e); }
        Entity far = zombieType.create(level, EntitySpawnReason.COMMAND); far.setPos(player.getX() + 20, player.getY(), player.getZ()); level.addFreshEntity(far);
        Entity cow = cowType.create(level, EntitySpawnReason.COMMAND); cow.setPos(player.getX() - 2, player.getY(), player.getZ()); level.addFreshEntity(cow);
        System.out.println("[CNTEST] INFO same tick as joining: counted " + DatashardItem.countHostiles(level, player));
        for (Entity m : List.of(far, cow)) ((Mob) m).setNoAi(true);

        InteractionResult first = player.gameMode.useItem(player, level, shard, InteractionHand.MAIN_HAND);
        check("right click works", first.consumesAction());
        check("cooldown starts", player.getCooldowns().isOnCooldown(shard));
        check("second click blocked by cooldown", !player.gameMode.useItem(player, level, shard, InteractionHand.MAIN_HAND).consumesAction());
        check("item is not used up", shard.getCount() == 1);
    }
}
