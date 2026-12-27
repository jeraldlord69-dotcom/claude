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

    static void run(String c) { var s = Minecraft.getInstance().getSingleplayerServer(); if (s == null) { if (!c.isBlank()) Minecraft.getInstance().player.connection.sendCommand(c.trim()); return; } if (!c.isBlank()) s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), c.trim())); }
    static void shot(String name) { var mc = Minecraft.getInstance(); Screenshot.grab(new File("."), name + ".png", mc.gameRenderer.mainRenderTarget(), 1, m -> {}); System.out.println("[CNSHOT] " + name); }

    /** Runs a list of timed steps from script.txt: "tick action details". */
    static void script(java.nio.file.Path file) throws java.io.IOException {
        var steps = new java.util.TreeMap<Integer, List<String>>();
        for (String l : java.nio.file.Files.readAllLines(file)) if (!l.isBlank() && !l.startsWith("#")) { var p = l.trim().split(" ", 2); steps.computeIfAbsent(Integer.parseInt(p[0]), k -> new ArrayList<>()).add(p[1]); }
        TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post e) -> { var mc = Minecraft.getInstance(); hold(mc); if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) { mc.player.respawn(); mc.gui.setScreen(null); } if (idle++ % 200 == 0 && ticks == 0) System.out.println("[CNCLIENT] waiting, screen " + mc.gui.screen() + " overlay " + mc.gui.overlay()); skipWarning(mc); if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.DisconnectedScreen gone) { for (var f : gone.getClass().getDeclaredFields()) try { f.setAccessible(true); System.out.println("[CNCLIENT] no connection: " + f.getName() + " " + f.get(gone)); } catch (Exception x) {} mc.stop(); return; } if (mc.level == null || mc.player == null || ticks == 0 && (mc.gui.screen() != null || mc.gui.overlay() != null || mc.level.getGameTime() < Long.getLong("cn.start", 0))) return; ticks++; if (holdLeft > 0) { net.minecraft.client.KeyMapping.set(held.getKey(), true); net.minecraft.client.KeyMapping.click(held.getKey()); if (--holdLeft == 0) net.minecraft.client.KeyMapping.set(held.getKey(), false); } for (String a : steps.getOrDefault(ticks, List.of())) act(mc, a); });
        TickEvent.RenderTickEvent.Post.BUS.addListener((TickEvent.RenderTickEvent.Post e) -> { frames++; if (trace > 0 && Minecraft.getInstance().player != null) { trace--; var c = Minecraft.getInstance().gameRenderer.mainCamera().position(); System.out.printf("[CNCLIENT] frame %.1f %.4f %.4f %.4f%n", System.nanoTime() / 1e6, c.x, c.y, c.z); } if (pending != null) { shot(pending); pending = null; } });
    }
    static long benchAt, busy, frames;
    static long cpu() { return java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime(); }
    static int trace; static String pending; static int idle, warned, holdLeft; static net.minecraft.client.KeyMapping held;
    /** Clicks through the one-time warning about worlds with added generation. */
    static void skipWarning(Minecraft mc) {
        if (!(mc.gui.screen() instanceof net.minecraft.client.gui.screens.BackupConfirmScreen scr) || mc.gui.overlay() != null) return;
        if (++warned == 15) pending = "00_warning";
        if (warned == 25) { var b = scr.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.Button).map(c -> (net.minecraft.client.gui.components.Button) c).toList(); System.out.println("[CNCLIENT] warning buttons " + b.stream().map(x -> x.getMessage().getString()).toList()); b.get(1).onPress(new net.minecraft.client.input.MouseButtonInfo(1, 0)); }
    }
    static void act(Minecraft mc, String a) {
        String[] w = a.split(" ");
        switch (w[0]) {
            case "shot" -> pending = w[1];
            case "quiet" -> { mc.gui.toastManager().clear(); mc.gui.hud.getChat().clearMessages(false); }
            case "use" -> { var pos = new net.minecraft.core.BlockPos(Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]));
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false)); }
            case "press" -> { mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, Integer.parseInt(w[1])); }
            case "mouse" -> { var win = mc.getWindow(); double x = Double.parseDouble(w[1]), y = Double.parseDouble(w[2]); mc.gui.screen().mouseClicked(new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(1, 0)), false); }
            case "rmouse" -> { var win = mc.getWindow(); double x = Double.parseDouble(w[1]), y = Double.parseDouble(w[2]); mc.gui.screen().mouseClicked(new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(3, 0)), false); }
            case "release" -> { var win = mc.getWindow(); double x = Double.parseDouble(w[1]), y = Double.parseDouble(w[2]); mc.gui.screen().mouseReleased(new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(1, 0))); }
            case "scroll" -> mc.gui.screen().mouseScrolled(Double.parseDouble(w[1]), Double.parseDouble(w[2]), 0, Double.parseDouble(w[3]));
            case "drag" -> mc.gui.screen().mouseDragged(new net.minecraft.client.input.MouseButtonEvent(Double.parseDouble(w[1]), Double.parseDouble(w[2]), new net.minecraft.client.input.MouseButtonInfo(1, 0)), Double.parseDouble(w[3]), 0);
            case "key" -> { var k = switch (w[1]) { case "scan" -> com.chromeneon.client.CyberHud.SCAN; case "night" -> com.chromeneon.client.CyberHud.NIGHT; case "blades" -> com.chromeneon.client.CyberHud.BLADES; case "pump" -> com.chromeneon.client.CyberHud.PUMP; case "dodge" -> com.chromeneon.client.CyberHud.DODGE; case "camo" -> com.chromeneon.client.CyberHud.CAMO; default -> com.chromeneon.client.CyberHud.SANDEVISTAN; }; net.minecraft.client.KeyMapping.click(k.getKey()); }
            case "hold" -> { held = switch (w[1]) { case "scan" -> com.chromeneon.client.CyberHud.SCAN; case "night" -> com.chromeneon.client.CyberHud.NIGHT; case "blades" -> com.chromeneon.client.CyberHud.BLADES; case "pump" -> com.chromeneon.client.CyberHud.PUMP; case "dodge" -> com.chromeneon.client.CyberHud.DODGE; case "camo" -> com.chromeneon.client.CyberHud.CAMO; default -> com.chromeneon.client.CyberHud.SANDEVISTAN; }; holdLeft = Integer.parseInt(w[2]); }
            case "walk" -> { mc.options.keyUp.setDown(w[1].equals("on")); mc.options.keySprint.setDown(w[1].equals("on")); }
            case "strafe" -> mc.options.keyLeft.setDown(w[1].equals("on"));
            case "sneak" -> mc.options.keyShift.setDown(w[1].equals("on"));
            case "jump" -> mc.options.keyJump.setDown(w[1].equals("on"));
            case "attack" -> net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey());
            case "useitem" -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            case "holduse" -> mc.options.keyUse.setDown(w[1].equals("on"));
            case "leapkey" -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
            case "pos" -> System.out.printf("[CNCLIENT] pos %s time %d x %.3f y %.3f z %.3f speed %.2f fps %d%n", w.length > 1 ? w[1] : "", mc.level.getGameTime(), mc.player.getX(), mc.player.getY(), mc.player.getZ(), com.chromeneon.cyberware.TimeSlow.speed(mc.player), mc.getFps());
            case "others" -> mc.level.players().forEach(p -> { if (p != mc.player) System.out.printf("[CNCLIENT] sees %s time %d x %.3f z %.3f speed %.2f main %s%n", p.getPlainTextName(), mc.level.getGameTime(), p.getX(), p.getZ(), com.chromeneon.cyberware.TimeSlow.speed(p), p.getMainHandItem()); });
            case "trace" -> trace = Integer.parseInt(w[1]);
            case "say" -> System.out.println("[CNCLIENT] " + a.substring(4));
            case "slot" -> mc.player.getInventory().setSelectedSlot(Integer.parseInt(w[1]));
            case "calmoff" -> com.chromeneon.config.ClientConfig.REDUCE_FLASHING.set(false);
            case "body" -> System.out.println("[CNCLIENT] body humanity " + com.chromeneon.cyberware.Cyberware.shown.humanity + "/" + com.chromeneon.cyberware.Cyberware.shown.limit() + " slow " + com.chromeneon.cyberware.Cyberware.shown.slowLeft + " wait " + com.chromeneon.cyberware.Cyberware.shown.slowWait + " fps " + mc.getFps());
            case "keydown" -> { var o = mc.options; var k = switch (w[1]) { case "forward" -> o.keyUp; case "back" -> o.keyDown; case "left" -> o.keyLeft; case "right" -> o.keyRight; case "jump" -> o.keyJump; default -> o.keyShift; }; k.setDown(w[2].equals("on")); }
            case "where" -> { var v = mc.player.getVehicle(); System.out.println("[CNCLIENT] where " + mc.player.position() + " yaw " + mc.player.getYRot() + " on " + v + (v instanceof com.chromeneon.entity.Bike b ? " pace " + b.pace() + " charge " + b.charge() + " lean " + b.lean : "")); }
            case "benchon" -> { frames = 0; benchAt = System.nanoTime(); busy = cpu(); }
            case "benchoff" -> { double sec = (System.nanoTime() - benchAt) / 1e9; System.out.printf("[CNCLIENT] bench %-14s %6.1f fps, %6.2f ms of the main thread per frame, %d frames%n", w[1], frames / sec, (cpu() - busy) / 1e6 / Math.max(1, frames), frames); }
            case "hud" -> com.chromeneon.config.ClientConfig.HUD.set(w[1].equals("on"));
            case "fast" -> { mc.options.enableVsync().set(false); mc.options.framerateLimit().set(260); mc.options.renderDistance().set(5); }
            case "settings" -> mc.gui.setScreen(new com.chromeneon.client.screen.SettingsScreen(null));
            case "point" -> { double f = mc.getWindow().getGuiScale(); var h = mc.mouseHandler; try { for (var n : new String[] {"xpos", "ypos"}) { var fl = net.minecraft.client.MouseHandler.class.getDeclaredField(n); fl.setAccessible(true); fl.setDouble(h, Double.parseDouble(w[n.equals("xpos") ? 1 : 2]) * f); } } catch (ReflectiveOperationException e) { System.out.println("[CNCLIENT] " + e); } }
            case "guiscale" -> { mc.options.guiScale().set(Integer.parseInt(w[1])); mc.resizeGui(); }
            case "raise" -> { for (int i = 0; i < Integer.parseInt(w[2]); i++) com.chromeneon.network.Network.learn(com.chromeneon.network.Network.RAISE, com.chromeneon.cyberware.Trait.valueOf(w[1]).ordinal()); }
            case "take" -> { for (int i = 1; i < w.length; i++) com.chromeneon.network.Network.learn(com.chromeneon.network.Network.TAKE, com.chromeneon.cyberware.Perk.valueOf(w[i]).ordinal()); }
            case "page" -> { try { var f = com.chromeneon.client.screen.SkillScreen.class.getDeclaredField("page"); f.setAccessible(true); f.setInt(null, Integer.parseInt(w[1])); } catch (Exception e) { e.printStackTrace(); } mc.gui.setScreen(new com.chromeneon.client.screen.SkillScreen()); }
            case "strike" -> net.minecraft.client.KeyMapping.click(com.chromeneon.client.CyberHud.STRIKE.getKey());
            case "guest" -> { if (w.length > 1) com.chromeneon.network.Network.guest(com.chromeneon.network.Network.CALL, com.chromeneon.cyberware.Guest.Power.valueOf(w[1]).ordinal()); else net.minecraft.client.KeyMapping.click(com.chromeneon.client.GuestHud.MENU.getKey()); }
            case "dodge" -> net.minecraft.client.KeyMapping.click(com.chromeneon.client.CyberHud.DODGE.getKey());
            case "skills" -> mc.gui.setScreen(new com.chromeneon.client.screen.SkillScreen());
            case "parts" -> mc.gui.setScreen(new com.chromeneon.client.screen.GunScreen());
            case "hacks" -> net.minecraft.client.KeyMapping.click(com.chromeneon.client.CyberHud.HACKS.getKey());
            case "alt" -> com.chromeneon.client.CyberHud.HACK_WHEEL.setDown(w[1].equals("on"));
            case "wheel" -> System.out.println("[CNCLIENT] wheel used " + net.minecraftforge.client.event.InputEvent.MouseScrollingEvent.BUS.post(new net.minecraftforge.client.event.InputEvent.MouseScrollingEvent(0, Double.parseDouble(w[1]), false, false, false, 0, 0)) + " now " + com.chromeneon.cyberware.Cyberware.shown.chosen());
            case "close" -> mc.player.closeContainer();
            case "inventory" -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            case "goals" -> { mc.gui.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(mc.player.connection.getAdvancements())); }
            case "goaltab" -> { var a2 = mc.player.connection.getAdvancements(); var h = a2.get(net.minecraft.resources.Identifier.parse(w[1])); if (h == null) System.out.println("[CNCLIENT] no goal " + w[1]); else a2.setSelectedTab(h, true); }
            case "calm" -> com.chromeneon.config.ClientConfig.REDUCE_FLASHING.set(true);
            case "view" -> mc.options.setCameraType(net.minecraft.client.CameraType.valueOf(w[1]));
            case "cost" -> { // how long each model takes to hand to the graphics card, in thousandths of a second
                for (String name : java.util.List.of("block/ripperdoc_chair", "block/tech_bench", "item/smart_rifle", "item/shotgun", "item/pistol", "item/sandevistan", "item/second_heart")) try {
                    var mesh = com.chromeneon.client.mesh.Mesh.get(name); var parts = ((Map<?, ?>) field(mesh, mesh.getClass(), "parts")).values(); var pose = new com.mojang.blaze3d.vertex.PoseStack();
                    try (var bytes = new com.mojang.blaze3d.vertex.ByteBufferBuilder(1 << 24)) { double best = 1e9; for (int n = 0; n < 300; n++) { long t = System.nanoTime();
                        var out = new com.mojang.blaze3d.vertex.BufferBuilder(bytes, com.mojang.renderpearl.api.pipeline.PrimitiveTopology.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.ENTITY);
                        for (var p : parts) for (boolean glow : new boolean[] {false, true}) ((com.chromeneon.client.mesh.Mesh.Part) p).draw(pose.last(), out, glow, 1, 1, false, 0xF000F0, 0, -1);
                        out.buildOrThrow().close(); best = Math.min(best, (System.nanoTime() - t) / 1e6); }
                    System.out.printf("[CNCLIENT] cost %s %.3f ms%n", name, best); }
                } catch (Exception e) { e.printStackTrace(); } }
            case "stand" -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().stopRiding());
            case "screen" -> System.out.println("[CNCLIENT] screen " + mc.gui.screen() + " size " + mc.getWindow().getGuiScaledWidth() + "x" + mc.getWindow().getGuiScaledHeight());
            case "moves" -> { try { for (var e : ((Map<?, ?>) field(null, Class.forName("com.chromeneon.client.body.Looks"), "PLAYERS")).entrySet()) { var o = e.getValue(); System.out.println("[CNCLIENT] moves " + (w.length > 1 ? w[1] : "") + " player " + e.getKey() + (((Integer) e.getKey()) == mc.player.getId() ? " me" : "") + " " + Arrays.toString((float[]) field(o, o.getClass(), "now")) + " kind " + field(o, o.getClass(), "kind") + " right " + field(o, o.getClass(), "rightCuts")); } } catch (Exception x) { System.out.println("[CNCLIENT] " + x); } }
            case "tune" -> tune(w); // tune OWN_HOLD 0 10 -5 ...  or  tune OWN 2 through 30 ...
            case "freeze" -> frozen = w.length < 2 ? null : new float[] {Float.parseFloat(w[1]), Float.parseFloat(w[2]), w[3].equals("right") ? 1 : 0, w.length > 4 ? Float.parseFloat(w[4]) : 1, w.length > 5 ? Float.parseFloat(w[5]) : 0, w.length > 6 ? Float.parseFloat(w[6]) : 0}; // cut clock, kind, side, folded out, running, leaping
            case "pose" -> { if (w.length < 2) posed = null; else { posed = new HashMap<>(); for (int i = 1; i < w.length; i++) { var kv = w[i].split("="); posed.put(kv[0], Float.parseFloat(kv[1])); } } }
            case "lefty" -> { mc.options.mainHand().set(w[1].equals("on") ? net.minecraft.world.entity.HumanoidArm.LEFT : net.minecraft.world.entity.HumanoidArm.RIGHT); mc.options.broadcastOptions(); }
            case "trigger" -> mc.options.keyAttack.setDown(w[1].equals("on"));
            case "reload" -> net.minecraft.client.KeyMapping.click(com.chromeneon.client.CyberHud.RELOAD.getKey());
            case "gun" -> { try { for (var p : mc.level.players()) { var h = weapon(p.getId()); if (h == null) continue; var now = (float[]) field(h, h.getClass(), "now"); System.out.println("[CNCLIENT] gun " + (w.length > 1 ? w[1] : "") + " " + p.getPlainTextName() + " " + p.getMainHandItem().getItem() + " loaded " + com.chromeneon.weapon.GunItem.loaded(p.getMainHandItem()) + " health " + p.getHealth() + " " + Arrays.toString(now) + " shots " + field(h, h.getClass(), "shots") + " kind " + field(h, h.getClass(), "kind") + " bullets " + mc.level.getEntitiesOfClass(com.chromeneon.weapon.Bullet.class, p.getBoundingBox().inflate(30)).size()); } } catch (Exception e) { e.printStackTrace(); } }
            case "stop" -> { System.out.println("[CNCLIENT] done"); mc.stop(); }
            default -> run(a);
        }
    }

    static float[] frozen;
    /** Characters with a name like SLASH:8 stand still at that tick of that move, so one picture can show a whole animation. DEAD:10 shows how they fall. */
    static void hold(Minecraft mc) {
        if (mc.level == null) return;
        for (var e : mc.level.entitiesForRendering()) if (e instanceof com.chromeneon.mob.Fighter f && f.getCustomName() != null && f.getCustomName().getString().contains(":")) try {
            var w = f.getCustomName().getString().split(":"); int tick = Integer.parseInt(w[1]); f.setAggressive(!w[0].equals("CALM")); f.walkAnimation.stop();
            if (w[0].equals("DEAD")) { f.deathTime = tick; continue; }
            if (w[0].equals("WALK")) { f.walkAnimation.update(1, 1, 1); f.walkAnimation.setSpeed(0.8F); var p = net.minecraft.world.entity.WalkAnimationState.class.getDeclaredField("position"); p.setAccessible(true); p.setFloat(f.walkAnimation, tick); continue; }
            if (w[0].equals("CALM") || w[0].equals("ANGRY")) continue;
            var want = com.chromeneon.mob.Fighter.Move.valueOf(w[0]);
            if (f.move() != want) { var m = com.chromeneon.mob.Fighter.class.getDeclaredMethod("begin", com.chromeneon.mob.Fighter.Move.class); m.setAccessible(true); m.invoke(f, want); }
            var b = com.chromeneon.mob.Fighter.class.getDeclaredField("began"); b.setAccessible(true); b.setInt(f, f.tickCount - tick);
        } catch (Exception x) { x.printStackTrace(); }
    }
    static Object field(Object of, Class<?> in, String name) throws Exception { var f = in.getDeclaredField(name); f.setAccessible(true); return f.get(of); }
    static void tune(String[] w) {
        try {
            var moves = Class.forName("com.chromeneon.client.body.BladeMoves"); var f = moves.getDeclaredField(w[1]); f.setAccessible(true);
            if (f.getType() == float.class) { f.setFloat(null, Float.parseFloat(w[2])); return; }
            Object v = f.get(null); int at = 2; if (v instanceof Object[] all) { v = all[Integer.parseInt(w[2])]; v = field(v, v.getClass(), w[3]); at = 4; }
            for (int i = 0; at + i < w.length; i++) ((float[]) v)[i] = Float.parseFloat(w[at + i]);
        } catch (Exception e) { System.out.println("[CNCLIENT] " + e); }
    }
    /** Holds every blade still at one moment of a movement, to look at it. */
    static Map<String, Float> posed;
    static Object weapon(int id) throws Exception { return ((Map<?, ?>) field(null, Class.forName("com.chromeneon.client.weapon.Holding"), "PLAYERS")).get(id); }
    /** Holds a weapon still at one moment: fired, reload, cut, struck, out, aim, run and guard are its clocks. */
    static void holdWeapon() {
        var mc = net.minecraft.client.Minecraft.getInstance(); if (posed == null || mc.player == null) return;
        try { var h = weapon(mc.player.getId()); if (h == null) return; var names = List.of("fired", "reload", "cut", "struck", "out", "aim", "run", "guard");
            for (var arr : List.of("now", "before")) { var a = (float[]) field(h, h.getClass(), arr); for (int i = 0; i < 8; i++) a[i] = posed.getOrDefault(names.get(i), i == 1 ? -1F : i < 5 ? 500F : 0F); }
            for (var n : List.of("kind", "missing", "shots")) { var f = h.getClass().getDeclaredField(n); f.setAccessible(true); f.setInt(h, posed.getOrDefault(n, n.equals("missing") ? 5F : 0F).intValue()); } var l = h.getClass().getDeclaredField("empty"); l.setAccessible(true); l.setBoolean(h, posed.getOrDefault("empty", 0F) > 0);
        } catch (Exception e) { e.printStackTrace(); }
    }
    static void freeze() {
        if (frozen == null) return;
        try {
            for (Object shown : ((Map<?, ?>) field(null, Class.forName("com.chromeneon.client.body.Looks"), "PLAYERS")).values()) {
                var c = shown.getClass(); float[] now = (float[]) field(shown, c, "now"), before = (float[]) field(shown, c, "before");
                now[0] = before[0] = frozen[3]; now[1] = before[1] = frozen[0]; now[2] = before[2] = frozen[4]; now[3] = before[3] = frozen[5];
                var k = c.getDeclaredField("kind"); k.setAccessible(true); k.setInt(shown, (int) frozen[1]); k = c.getDeclaredField("rightCuts"); k.setAccessible(true); k.setBoolean(shown, frozen[2] == 1);
            }
        } catch (Exception e) { System.out.println("[CNCLIENT] " + e); }
    }

    static void init() {
        TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post e) -> { freeze(); holdWeapon(); });
        try { var f = java.nio.file.Path.of("script.txt"); if (java.nio.file.Files.exists(f)) { script(f); return; } } catch (java.io.IOException e) { throw new RuntimeException(e); }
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
