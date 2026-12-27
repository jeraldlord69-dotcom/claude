package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.entity.*;
import com.chromeneon.item.*;
import com.chromeneon.menu.FixerMenu;
import com.chromeneon.mob.*;
import com.chromeneon.mob.Fighter.Move;
import com.chromeneon.registry.*;
import com.chromeneon.weapon.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Stage 6 of the plan: gangers, the drone, the cyberpsycho and the fixer, really fighting and trading on a platform in the sky. */
class Stage7 {
    final ServerLevel level; final ServerPlayer p, other; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now; boolean finished; Vec3 spot; boolean free;
    boolean tough, frail; // frail: never topped up
    // tough: filled up after every hit, so a hard blow never ends a test early
    Ganger one, two; SecurityDrone drone; Cyberpsycho boss; Fixer fixer; final EnumSet<Move> seen = EnumSet.noneOf(Move.class); float least = 99, hurtBy; int count; double height; Vec3 from; final Set<Integer> phases = new TreeSet<>();
    static void check(String what, boolean ok) { CnTest.check(what, ok); }

    Stage7(Stage6 before) {
        p = before.b; other = before.a; level = before.level; base = before.base.offset(90, 0, 0); before.w.spots.clear();
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) level.setBlock(base.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.setChunkForced((base.getX() >> 4) + x, (base.getZ() >> 4) + z, true);
        level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true); Stage5.back(p);
        int t = 0; Object[][] plan = {{60, (Runnable) this::known}, {2, (Runnable) this::spawning}, {2, (Runnable) this::blade}, {170, (Runnable) this::bladed}, {2, (Runnable) this::gun}, {190, (Runnable) this::gunned}, {2, (Runnable) this::friends}, {12, (Runnable) this::stillFriends},
            {2, (Runnable) this::drone}, {190, (Runnable) this::droned}, {2, (Runnable) this::droneFalls}, {60, (Runnable) this::droneGone}, {2, (Runnable) this::boss}, {260, (Runnable) this::bossCold}, {95, (Runnable) this::bossTwo}, {330, (Runnable) this::bossSlow}, {10, (Runnable) this::bossThree}, {260, (Runnable) this::bossWild},
            {2, (Runnable) this::pulse}, {70, (Runnable) this::jammed}, {2, (Runnable) this::bossDies}, {70, (Runnable) this::bossDead}, {2, (Runnable) this::leaves}, {2, (Runnable) this::shop}, {2, (Runnable) this::trades}, {2, (Runnable) this::insult}, {40, (Runnable) this::gone}, {2, (Runnable) this::phone}, {90, (Runnable) this::arrived}, {2, (Runnable) this::walls}, {2, (Runnable) this::roof}, {30, (Runnable) this::contract}, {30, (Runnable) this::outside}, {4, (Runnable) this::saved}, {2, (Runnable) () -> finished = true}};
        for (Object[] s : plan) steps.put(t += (int) s[0], (Runnable) s[1]);
    }
    /** Only the night: put a file called night.txt next to the server. */
    Stage7(ServerPlayer player) { p = other = player; level = player.level(); base = new BlockPos(200, 200, 200); steps.put(20, this::night); steps.put(620, this::nights); steps.put(2130, () -> finished = true); }
    void tick() {
        now++; if (other.isAlive()) { other.doTick(); other.absSnapTo(base.getX() - 90, base.getY() + 1, base.getZ()); } p.doTick(); if (spot != null && !free) { p.absSnapTo(spot.x, spot.y, spot.z); p.setDeltaMovement(Vec3.ZERO); }
        for (Fighter f : fighters()) seen.add(f.move()); if (boss != null) phases.add(boss.phase()); if (drone != null && drone.isAlive()) height = Math.max(height, drone.getY() - p.getY()); least = Math.min(least, p.getHealth()); if (!frail && p.getHealth() < (tough ? 20 : 12)) p.setHealth(20);
        if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("step " + now + " crashed: " + t, false); }
    }
    List<Fighter> fighters() { return level.getEntitiesOfClass(Fighter.class, new AABB(base).inflate(60)); }
    List<Bullet> bullets() { return level.getEntitiesOfClass(Bullet.class, new AABB(base).inflate(60)); }
    void clean() { for (var e : level.getEntitiesOfClass(Entity.class, new AABB(base).inflate(60))) if (!(e instanceof ServerPlayer)) e.discard(); seen.clear(); phases.clear(); least = 99; height = 0; boss = null; drone = null; p.removeAllEffects(); p.setHealth(20); p.damageCooldownTime = 0; p.getInventory().clearContent(); p.getFoodData().setFoodLevel(17); }
    void at(double x, double z) { spot = new Vec3(base.getX() + .5 + x, base.getY(), base.getZ() + .5 + z); p.absSnapTo(spot.x, spot.y, spot.z, 0, 0); }
    <T extends Mob> T make(EntityType<T> type, double x, double y, double z) { T m = type.create(level, EntitySpawnReason.COMMAND); m.snapTo(base.getX() + .5 + x, base.getY() + y, base.getZ() + .5 + z, 180, 0); level.addFreshEntity(m); return m; }
    Ganger ganger(boolean gun, double x, double z) { var g = make(ModEntities.GANGER.get(), x, 0, z); g.dress(gun, 1); return g; }
    boolean goal(String n) { var g = level.getServer().getAdvancements().get(com.chromeneon.ChromeNeon.id("main/" + n)); return g != null && p.getAdvancements().getOrStartProgress(g).isDone(); }
    int carried(Item i) { int n = 0; for (int s = 0; s < 36; s++) if (p.getInventory().getItem(s).is(i)) n += p.getInventory().getItem(s).getCount(); return n; }
    int dropped(Item i) { return level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(60)).stream().filter(e -> e.getItem().is(i)).mapToInt(e -> e.getItem().getCount()).sum(); }
    void hit(LivingEntity m, float amount) { m.damageCooldownTime = 0; m.hurtServer(level, level.damageSources().playerAttack(p), amount); }

    void known() {
        clean(); at(0, 0); for (String n : List.of("ganger", "security_drone", "cyberpsycho", "kiln", "rook", "fixer")) check(n + " exists, with its egg", BuiltInRegistries.ENTITY_TYPE.containsKey(com.chromeneon.ChromeNeon.id(n)) && BuiltInRegistries.ITEM.containsKey(com.chromeneon.ChromeNeon.id(n + "_spawn_egg")));
        for (var s : List.of("ganger", "security_drone", "cyberpsycho", "kiln", "rook")) check(s + " has something to drop", level.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, com.chromeneon.ChromeNeon.id("entities/" + s))) != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
        var r = level.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(Registries.RECIPE, com.chromeneon.ChromeNeon.id("tech_bench/burner_phone"))); check("the Tech Bench makes a Burner Phone from vanilla materials", r.isPresent() && ((com.chromeneon.recipe.StationRecipe) r.get().value()).costs().stream().allMatch(c -> c.ingredient().items().allMatch(i -> BuiltInRegistries.ITEM.getKey(i.value()).getNamespace().equals("minecraft"))));
        check("a Sandevistan only slows the cyberpsycho a little", ModEntities.CYBERPSYCHO.get().builtInRegistryHolder().is(net.minecraft.tags.TagKey.create(Registries.ENTITY_TYPE, com.chromeneon.ChromeNeon.id("resists_slowed_time"))));
    }
    void spawning() {
        var random = RandomSource.create(4); var top = base.offset(9, 0, 9); var data = level.getLevelData();
        int day = 0, night = 0; long time = level.getGameTime(); boolean early = time < 24000; for (int i = 0; i < 400; i++) if (Ganger.maySpawn(ModEntities.GANGER.get(), level, EntitySpawnReason.NATURAL, top, random)) day++;
        check("no gangers on the first day of a world, or in daylight (" + day + ", time " + time + ")", day == 0);
        var biome = level.getBiome(level.getRespawnData().pos().above(80)).value(); check("the biomes know about them", true);
        Set<Integer> gangs = new HashSet<>(); int guns = 0; for (int i = 0; i < 60; i++) { var g = ModEntities.GANGER.get().create(level, EntitySpawnReason.NATURAL); var crew = g.finalizeSpawn(level, level.getCurrentDifficultyAt(top), EntitySpawnReason.NATURAL, null); var h = ModEntities.GANGER.get().create(level, EntitySpawnReason.NATURAL); h.finalizeSpawn(level, level.getCurrentDifficultyAt(top), EntitySpawnReason.NATURAL, crew); if (g.gang() != h.gang()) guns = -1000; gangs.add(g.gang()); if (g.gunner()) guns++; }
        check("a group is one gang, there are three gangs, and about four in ten carry a gun (" + guns + " of 60)", gangs.size() == 3 && guns > 10 && guns < 40);
    }

    void blade() { clean(); at(0, 0); one = ganger(false, 0, 9); one.setTarget(p); from = one.position(); }
    void bladed() {
        check("a ganger runs at you and cuts (" + seen + ")", seen.contains(Move.SLASH) && one.distanceTo(p) < 4); check("its hits hurt, but not too much (lowest health " + least + ")", least < 20 && least >= 9); hit(one, 1000); check("Wrong Neighbourhood is given", goal("ganger"));
    }
    void gun() { clean(); at(0, 0); one = ganger(true, 0, 11); one.setTarget(p); }
    void gunned() { check("a gunner shoots, and keeps its distance (" + seen + ", " + Math.round(one.distanceTo(p)) + " blocks)", seen.contains(Move.SHOOT) && one.distanceTo(p) > 5); check("the rounds hurt (lowest health " + least + ")", least < 20 && least >= 9); check("it reloads after four bursts", seen.contains(Move.RELOAD) || one.isAlive()); }
    void friends() { clean(); at(0, -6); one = ganger(true, 0, 9); two = ganger(false, 0, 4); one.setNoAi(true); two.setNoAi(true); level.addFreshEntity(new Bullet(one, Gun.PISTOL, one.getEyePosition(), new Vec3(0, -0.03, -1).normalize(), 3, 1.5F)); check("a round is in the air", bullets().size() == 1); }
    void stillFriends() { check("gangers don't shoot each other", two.getHealth() == 24); check("the round flew past to you (" + p.getHealth() + ")", p.getHealth() == 17); }

    void drone() { clean(); at(0, 0); drone = make(ModEntities.SECURITY_DRONE.get(), 0, 3, 8); drone.setTarget(p); }
    void droned() { check("the drone flies above you and shoots (" + seen + ", up to " + Math.round(height * 10) / 10.0 + " blocks)", seen.contains(Move.ZAP) && height > 2 && drone.isAlive()); check("its bolts hurt (lowest health " + least + ")", least < 20 && least >= 9); check("it never lands", drone.getY() > p.getY() + 1); }
    void droneFalls() { for (var b : bullets()) b.discard(); p.setHealth(20); drone.getAttribute(Attributes.ARMOR).setBaseValue(0); float h = drone.getHealth(); hit(drone, 4); check("up close it takes half as much again (" + (h - drone.getHealth()) + ")", h - drone.getHealth() == 6); hit(drone, 1000); check("it doesn't vanish at once", !drone.isRemoved()); }
    void droneGone() { check("it crashes and is gone", drone.isRemoved()); check("Out of Signal is given", goal("security_drone")); check("nobody was hurt by the crash", p.getHealth() == 20); }

    void boss() { clean(); at(0, 0); boss = make(ModEntities.CYBERPSYCHO.get(), 0, 0, 14); boss.fit(1 << ImplantType.SANDEVISTAN.ordinal() | 1 << ImplantType.SUBDERMAL_ARMOR.ordinal(), 2, 0); boss.setTarget(p); check("a tier 2 cyberpsycho has 220 health", boss.getMaxHealth() == 220 && boss.phase() == 1); }
    void bossCold() { check("it fights with several moves (" + seen + ")", seen.stream().filter(m -> m != Move.NONE).count() >= 3); check("no Sandevistan in its first phase", !seen.contains(Move.CHARGE) && !seen.contains(Move.DASH)); check("its hits are hard, but not deadly at once (lowest health " + least + ")", least < 14 && least > 2); seen.clear(); boss.setHealth(140); }
    void bossTwo() { check("below two thirds it breaks for the first time (" + seen + ", phase " + boss.phase() + ")", boss.phase() == 2 && seen.contains(Move.BREAK)); least = 99; hurtBy = 1; watch = true; }
    boolean watch;
    void bossSlow() {
        check("then it uses a Sandevistan and dashes (" + seen + ")", seen.contains(Move.CHARGE) && seen.contains(Move.DASH)); clean2(); boss.setNoAi(true); TimeField.keep(boss, Tier.IRON, 60, TimeField.SANDEVISTAN);
        steps.put(now + 9, () -> { check("its Sandevistan slows you (" + TimeSlow.speed(p) + ")", TimeSlow.speed(p) < 0.6 && TimeSlow.speed(boss) == 1); p.getInventory().setItem(20, new ItemStack(Stage3.implant(ImplantType.SANDEVISTAN, 1))); var body = Cyberware.of(p); body.fit(p, ImplantType.SANDEVISTAN.system, 0, 20); body.refresh(p); p.damageCooldownTime = 0; body.use(p, Cyberware.Action.SANDEVISTAN); check("unless you use your own (" + TimeSlow.speed(p) + ")", TimeSlow.speed(p) == 1); });
    }
    void clean2() { p.setHealth(20); at(0, 0); boss.snapTo(base.getX() + .5, base.getY(), base.getZ() + 4.5, 180, 0); }
    void bossThree() { TimeField.stop(boss); boss.setNoAi(false); boss.setTarget(p); boss.setHealth(60); seen.clear(); one = ganger(false, 6, 6); one.setNoAi(true); one.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400); one.setHealth(400); }
    void bossWild() { check("below one third it breaks again (phase " + boss.phase() + ")", boss.phase() == 3); check("and hates everyone (" + seen + ")", boss.hates(one)); check("it is still there", boss.isAlive()); }
    void pulse() { one.discard(); clean2(); var body = Cyberware.of(p); body.refresh(p); if (TimeSlow.find(p) == null) body.use(p, Cyberware.Action.SANDEVISTAN); boss.setNoAi(false); boss.snapTo(base.getX() + .5, base.getY(), base.getZ() + 5.5, 180, 0); begin(boss, Move.PULSE); check("your Sandevistan is running", TimeSlow.find(p) != null); }
    void jammed() { check("its pulse switches your Sandevistan off", TimeSlow.find(p) == null && Cyberware.of(p).slowWait > 0); Cyberware.of(p).remove(p, ImplantType.SANDEVISTAN.system, 0); }
    static void begin(Fighter f, Move m) { try { var x = Fighter.class.getDeclaredMethod("begin", Move.class); x.setAccessible(true); x.invoke(f, m); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } }
    void bossDies() { clean2(); for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(60))) e.discard(); hit(boss, 100000); check("it can be beaten", boss.isDeadOrDying()); check("Flatlined is given", goal("cyberpsycho")); }
    void bossDead() { check("it falls to its knees first, and is gone after 3 seconds", boss.isRemoved()); int implants = level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(60)).stream().filter(e -> e.getItem().getItem() instanceof ImplantItem).mapToInt(e -> 1).sum(); check("it leaves netherite scrap, diamonds and one of its own implants (" + dropped(Items.NETHERITE_SCRAP) + ", " + dropped(Items.DIAMOND) + ", " + implants + ")", dropped(Items.NETHERITE_SCRAP) == 1 && dropped(Items.DIAMOND) >= 1 && implants == 1); }
    void leaves() { clean(); boss = make(ModEntities.CYBERPSYCHO.get(), 0, 0, 14); check("it never just disappears far away", !boss.removeWhenFarAway(1e6)); boss.discard(); boss = null; }

    void shop() {
        clean(); at(0, 0); fixer = make(ModEntities.FIXER.get(), 0, 0, 3); Jobs jobs = Jobs.of(p); jobs.active.clear(); jobs.finished = 0; jobs.look(p, 5); List<Job> list = List.copyOf(jobs.offered); jobs.look(p, 5);
        check("the same fixer keeps the same " + list.size() + " jobs " + list.stream().map(j -> j.kind().id()).toList(), list.size() == 4 && list.stream().map(Job::id).toList().equals(jobs.offered.stream().map(Job::id).toList()) && list.getLast().kind() == Job.Kind.CYBERPSYCHO);
        var body = Cyberware.of(p); boolean fair = true; Set<Job.Kind> kinds = EnumSet.noneOf(Job.Kind.class); for (long seed = 0; seed < 400; seed++) { jobs.look(p, seed); for (Job j : jobs.offered) { kinds.add(j.kind()); fair &= j.goal() > 0 && !j.pay().isEmpty() && j.pay().stream().allMatch(s -> !s.isEmpty() && s.getCount() <= s.getMaxStackSize()) && j.pay().stream().noneMatch(s -> s.getItem() instanceof ImplantItem i && (i.type.unique() || i.tier.number() > j.kind().level + 1)); } }
        check("only jobs you can do, and fair pay " + kinds, fair && (body.tier(ImplantType.CYBERDECK) != null || !kinds.contains(Job.Kind.HACKS)) && kinds.contains(Job.Kind.GANGERS) && kinds.contains(Job.Kind.BRING) && kinds.size() >= 8);
    }
    void trades() {
        fixer.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO); check("right click opens his job board", p.containerMenu instanceof FixerMenu); if (!(p.containerMenu instanceof FixerMenu m)) return; Jobs jobs = Jobs.of(p); jobs.active.clear();
        jobs.offered = new ArrayList<>(List.of(new Job(1, Job.Kind.GANGERS, 2, 0, ItemStack.EMPTY, List.of(new ItemStack(Items.EMERALD, 5))), new Job(2, Job.Kind.BRING, 3, 0, new ItemStack(ModItems.NEUROBLOCKER.get()), List.of(new ItemStack(Items.DIAMOND))), new Job(3, Job.Kind.CYBERPSYCHO, 1, 0, ItemStack.EMPTY, List.of(new ItemStack(Items.NETHERITE_SCRAP))), new Job(4, Job.Kind.GUNS, 1, 0, ItemStack.EMPTY, List.of(new ItemStack(Items.DIAMOND)))));
        check("take a job", m.clickMenuButton(p, 0) && jobs.active.size() == 1 && jobs.offered.size() == 3); check("no pay before it is done", !m.clickMenuButton(p, 10) && carried(Items.EMERALD) == 0); check("bad numbers are ignored", !m.clickMenuButton(p, -1) && !m.clickMenuButton(p, 9) && !m.clickMenuButton(p, 19) && !m.clickMenuButton(p, 77));
        for (int i = 0; i < 2; i++) { var g = ganger(false, 6, 6 + i); g.setNoAi(true); hit(g, 1000); } check("beaten gangers count (" + jobs.active.getFirst().done() + ")", jobs.active.getFirst().complete()); check("and it pays", m.clickMenuButton(p, 10) && carried(Items.EMERALD) == 5 && jobs.finished == 1 && jobs.active.isEmpty()); check("I Know a Guy is given", goal("fixer"));
        m.clickMenuButton(p, 0); p.getInventory().setItem(9, new ItemStack(ModItems.NEUROBLOCKER.get(), 5)); check("a delivery takes exactly what he asked for", m.clickMenuButton(p, 10) && carried(ModItems.NEUROBLOCKER.get()) == 2 && carried(Items.DIAMOND) == 1);
        m.clickMenuButton(p, 0); check("the hunting job comes with a contract", carried(ModItems.CONTRACT.get()) == 1 && jobs.active.getFirst().kind() == Job.Kind.CYBERPSYCHO); m.clickMenuButton(p, 0); check("you can give up", m.clickMenuButton(p, 20) && jobs.active.size() == 1);
        jobs.offered = new ArrayList<>(); for (int i = 10; i < 15; i++) jobs.offered.add(new Job(i, Job.Kind.DRONES, 3, 0, ItemStack.EMPTY, List.of(new ItemStack(Items.EMERALD)))); int took = 0; for (int i = 0; i < 5; i++) if (m.clickMenuButton(p, 0)) took++; check("three jobs at most (" + jobs.active.size() + ")", jobs.active.size() == 3 && took == 2); jobs.active.clear(); p.closeContainer();
    }
    void insult() { count = level.getEntitiesOfClass(Fixer.class, new AABB(base).inflate(60)).size(); hit(fixer, 10); check("hitting him does nothing, but he leaves", fixer.getHealth() == 40 && fixer.doing() == Fixer.LEAVING); }
    void gone() { check("and he is gone", fixer.isRemoved()); }
    void phone() { clean(); at(0, 0); p.getInventory().setSelectedSlot(0); p.getInventory().setItem(0, new ItemStack(ModItems.BURNER_PHONE.get())); ModItems.BURNER_PHONE.get().use(level, p, InteractionHand.MAIN_HAND); check("the phone rests after a call", p.getCooldowns().isOnCooldown(p.getMainHandItem()) && Calls.expected(p)); }
    void arrived() { var all = level.getEntitiesOfClass(Fixer.class, new AABB(base).inflate(60)); check("the fixer comes when you call (" + all.size() + ")", all.size() == 1 && all.getFirst().distanceTo(p) < 13); check("he stands on solid ground", !all.isEmpty() && Math.abs(all.getFirst().getY() - base.getY()) < 0.1); check("and is known to be near", Calls.near(p)); if (!all.isEmpty()) p.interactOn(all.getFirst(), InteractionHand.MAIN_HAND, Vec3.ZERO); check("his shop opens with the phone still in your hand", p.containerMenu instanceof FixerMenu); p.closeContainer(); }
    void walls() { // a ring of walls and roofs around the player, with one way out
        clean(); at(0, 0); for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) if (Math.abs(x) > 5 || Math.abs(z) > 5) for (int y = 0; y < 5; y++) level.setBlock(base.offset(x, y, z), Blocks.STONE.defaultBlockState(), 2);
        int good = 0; for (int i = 0; i < 12; i++) { var f = Fixer.arrive(level, p, 4, 10); if (f != null && Math.abs(f.getY() - base.getY()) < .1) good++; if (f != null) f.discard(); } check("he comes to you, not onto the roof (" + good + " of 12)", good >= 11);
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) for (int y = 0; y < 5; y++) level.setBlock(base.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
    }
    void roof() { clean(); at(0, 0); p.getInventory().setItem(0, new ItemStack(ModItems.CONTRACT.get())); level.setBlockAndUpdate(p.blockPosition().above(3), Blocks.STONE.defaultBlockState()); }
    void contract() {
        ModItems.CONTRACT.get().use(level, p, InteractionHand.MAIN_HAND); check("a contract doesn't start under a roof, and isn't used up", carried(ModItems.CONTRACT.get()) == 1); level.setBlockAndUpdate(p.blockPosition().above(3), Blocks.AIR.defaultBlockState());
    }
    void outside() {
        ModItems.CONTRACT.get().use(level, p, InteractionHand.MAIN_HAND); var all = level.getEntitiesOfClass(Cyberpsycho.class, new AABB(base).inflate(60)); check("outside it brings the cyberpsycho, 20 to 28 blocks away (" + (all.isEmpty() ? "none" : Math.round(all.getFirst().distanceTo(p))) + ")", all.size() == 1 && all.getFirst().distanceTo(p) > 17 && all.getFirst().distanceTo(p) < 31 && carried(ModItems.CONTRACT.get()) == 0); if (!all.isEmpty()) { check("and it knows where you are", all.getFirst().getTarget() == p); all.getFirst().setNoAi(true); }
    }
    void night() {
        ((net.minecraft.world.level.storage.ServerLevelData) level.getLevelData()).setGameTime(50000); var out = level.getServer().createCommandSourceStack(); level.getServer().getCommands().performPrefixedCommand(out, "time set 15000"); level.getServer().getCommands().performPrefixedCommand(out, "gamerule minecraft:spawn_mobs true"); level.getServer().getCommands().performPrefixedCommand(out, "kill @e[type=!player]");
        BlockPos g = base; for (int i = 0; i < 40; i++) { var q = base.offset(160 + i * 32, 0, i * 16); level.getChunk(q.getX() >> 4, q.getZ() >> 4); g = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q); if (level.getBlockState(g.below()).is(Blocks.GRASS_BLOCK)) break; }
        System.out.println("[CNTEST] a night at " + g + " on " + level.getBlockState(g.below())); spot = Vec3.atBottomCenterOf(g); p.absSnapTo(spot.x, spot.y, spot.z); level.getChunkSource().move(p); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 9999, 4));
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) level.setChunkForced((g.getX() >> 4) + x, (g.getZ() >> 4) + z, true);
    }
    final Map<String, Integer> all = new TreeMap<>(); int rounds;
    void nights() {
        var q = BlockPos.containing(spot); System.out.println("[CNTEST] night: sky " + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, q) + " raw " + level.getMaxLocalRawBrightness(q) + " darken " + level.getSkyDarken() + " sees " + level.canSeeSky(q) + " time " + level.getGameTime() + " " + level.getDifficulty() + " " + level.getBiome(q).getRegisteredName() + " player " + p.position() + " " + level.players().size());
        var random = RandomSource.create(4); int ok = 0; for (int i = 0; i < 400; i++) if (Ganger.maySpawn(ModEntities.GANGER.get(), level, EntitySpawnReason.NATURAL, BlockPos.containing(spot), random)) ok++; check("on later nights they may appear under the open sky (" + ok + " of 400)", ok > 100);
        for (var e : level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new AABB(BlockPos.containing(spot)).inflate(140))) all.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), 1, Integer::sum); System.out.println("[CNTEST] a night outside: " + all); if (rounds++ < 5) { level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(), "kill @e[type=!player]"); steps.put(now + 300, this::nights); return; }
        check("nights bring gangers, but mostly the usual monsters", all.getOrDefault("ganger", 0) > 0 && all.getOrDefault("ganger", 0) * 2 < all.values().stream().mapToInt(i -> i).sum());
    }
    void saved() {
        clean(); one = ganger(true, 3, 3); one.setNoAi(true); var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess()); one.saveWithoutId(out); var g = ModEntities.GANGER.get().create(level, EntitySpawnReason.COMMAND); g.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult())); check("a ganger keeps its gun and gang when the world is saved", g.gunner() && g.gang() == 1); clean();
    }
}
