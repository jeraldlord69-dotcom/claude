package cntest;

import com.chromeneon.entity.ScanPulse;
import com.chromeneon.registry.ModItems;
import java.io.File;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;

/** Test only: opens a real world, uses the item and takes pictures at set moments. Steps come from -Dcn.script. */
public class CnClient {
    static int ticks; static boolean ready; static ScanPulse pulse;
    static String[] SETUP = {};
    static final TreeSet<Integer> SHOTS = new TreeSet<>();

    static void run(String c) { var s = Minecraft.getInstance().getSingleplayerServer(); if (!c.isBlank()) s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), c.trim())); }
    static void shot(String name) { var mc = Minecraft.getInstance(); Screenshot.grab(new File("."), name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> {}); System.out.println("[CNSHOT] " + name); }

    static void init() {
        try { SETUP = java.nio.file.Files.readString(java.nio.file.Path.of("setup.txt")).split("\n"); } catch (java.io.IOException e) {}
        for (String s : System.getProperty("cn.shots", "2,6,10,16,26,48").split(",")) SHOTS.add(Integer.parseInt(s.trim()));
        TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post e) -> {
            var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return;
            ticks++;
            if (ticks == 20) { run("gamemode creative @a"); run("give @a chromeneon:datashard"); for (String c : SETUP) run(c); }
            if (ticks == 100) { shot("a_before"); run("tick rate " + System.getProperty("cn.rate", "4")); }
            if (ticks == 104 && Boolean.getBoolean("cn.third")) mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            if (ticks == 106) { mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND); }
            if (pulse == null && ticks > 106) for (var en : mc.level.entitiesForRendering()) if (en instanceof ScanPulse p) { pulse = p; System.out.println("[CNCLIENT] pulse tiles=" + p.tiles.size() + " targets=" + p.targets.size()); }
            if (pulse != null && pulse.isRemoved() || ticks > 400) { System.out.println("[CNCLIENT] done"); mc.stop(); }
        });
        TickEvent.RenderTickEvent.Post.BUS.addListener((TickEvent.RenderTickEvent.Post e) -> {
            if (pulse != null && !SHOTS.isEmpty() && pulse.tickCount >= SHOTS.first()) { int n = SHOTS.pollFirst(); shot("b_age" + (n < 10 ? "0" : "") + n); }
        });
    }
}
