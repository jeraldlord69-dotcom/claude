package cntest;

import com.chromeneon.ChromeNeon;
import com.chromeneon.block.*;
import com.chromeneon.mob.*;
import com.chromeneon.registry.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.*;

/** 0.15.0: the city. Its blocks, its buildings, who guards them, what is in their chests, and whether the world really has them. */
class Stage12 {
    static final String[] PLACES = {"noodle_bar", "street_corner", "clinic", "relay", "hideout", "flats", "crossroad", "street_1", "street_2", "avenue", "end_1", "end_2", "club", "market", "parking", "warehouse", "tower"}; static final int[] GUARDS = {0, 0, 3, 3, 5, 4, 0, 1, 1, 1, 1, 1, 4, 0, 1, 3, 23};
    final Stage7 w; final ServerPlayer p; final ServerLevel level; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now, at; boolean finished; BlockPos sky;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    Stage12(Stage11 done) {
        w = done.w; p = done.p; level = done.level; base = done.base; sky = base.atY(180);
        then(2, () -> { w.clean(); w.at(0, 0); blocks(); }); then(2, this::uses); then(2, this::digging); then(4, this::dug);
        for (int i = 0; i < PLACES.length; i++) { int n = i; then(2, () -> place(n)); then(3, () -> placed(n)); }
        then(2, this::chests); then(2, this::settle); then(200, this::settled); for (int i = 0; i < 6; i++) { String name = PLACES[i]; then(2, () -> found(name)); } then(2, () -> found("downtown")); then(2, this::downtown); then(2, this::often); then(2, this::hard); then(8, this::harder);
        then(4, () -> { w.clean(); finished = true; });
    }
    void then(int wait, Runnable what) { steps.put(at += wait, what); }
    void tick() { now++; w.tick(); if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("city step " + now + " crashed: " + t, false); } }
    static Block block(String name) { return ModBlocks.CITY.get(name).get(); }
    InteractionResult use(BlockPos at, boolean sneak) { p.setShiftKeyDown(sneak); var hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false); var out = p.gameMode.useItemOn(p, level, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit); p.setShiftKeyDown(false); return out; }

    void blocks() {
        check("32 city blocks, each with an item (" + ModBlocks.CITY.size() + ")", ModBlocks.CITY.size() == 32 && ModBlocks.CITY.values().stream().allMatch(b -> b.get().asItem() instanceof BlockItem));
        var recipes = level.getServer().getRecipeManager(); List<String> none = new ArrayList<>(); for (String n : ModBlocks.CITY.keySet()) if (recipes.byKey(ResourceKey.create(Registries.RECIPE, ChromeNeon.id(n))).isEmpty()) none.add(n); check("each can be crafted " + none, none.isEmpty());
        int cut = 0; for (String n : ModBlocks.CITY.keySet()) if (recipes.byKey(ResourceKey.create(Registries.RECIPE, ChromeNeon.id(n + "_cut"))).isPresent()) cut++; check("and 8 can be cut in a stonecutter (" + cut + ")", cut == 8);
        check("they glow: tubes 12, signs 10, windows 9", block("cyan_neon_tube").defaultBlockState().getLightEmission() == 12 && block("violet_neon_sign").defaultBlockState().getLightEmission() == 10 && block("warm_window").defaultBlockState().getLightEmission() == 9 && block("warm_window").defaultBlockState().setValue(CityWindowBlock.LIT, false).getLightEmission() == 0);
        BlockState tube = block("cyan_neon_tube").defaultBlockState(); int wrong = 0; for (Direction d : Direction.values()) for (boolean across : new boolean[] {false, true}) for (Rotation r : Rotation.values()) { BlockState s = tube.setValue(NeonTubeBlock.FACING, d).setValue(NeonTubeBlock.ACROSS, across), t = s.rotate(r); Direction.Axis before = NeonTubeBlock.along(s), want = before == Direction.Axis.Y ? before : r.rotate(Direction.get(Direction.AxisDirection.POSITIVE, before)).getAxis(); if (NeonTubeBlock.along(t) != want) wrong++; } check("a turned building turns its tubes too (" + wrong + " wrong)", wrong == 0);
    }
    void uses() {
        BlockPos s = base.offset(2, 1, 2), back = s.south(); level.setBlockAndUpdate(back, block("dark_panel").defaultBlockState()); level.setBlockAndUpdate(s, block("cyan_neon_sign").defaultBlockState()); p.getInventory().clearContent();
        use(s, false); use(s, false); check("a click shows the next picture", level.getBlockState(s).getValue(NeonSignBlock.PICTURE) == 2); use(s, true); check("sneaking goes back", level.getBlockState(s).getValue(NeonSignBlock.PICTURE) == 1); for (int i = 0; i < 11; i++) use(s, false); check("and it goes round", level.getBlockState(s).getValue(NeonSignBlock.PICTURE) == 0);
        level.removeBlock(back, false); check("without a wall the sign falls", level.getBlockState(s).isAir());
        BlockPos t = base.offset(3, 1, 2); level.setBlockAndUpdate(t, block("cyan_neon_tube").defaultBlockState()); use(t, false); check("a click turns a tube", level.getBlockState(t).getValue(NeonTubeBlock.ACROSS)); level.setBlockAndUpdate(t, block("cold_window").defaultBlockState()); use(t, false); check("a click puts a window's light out", !level.getBlockState(t).getValue(CityWindowBlock.LIT)); level.removeBlock(t, false);
        for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(12))) e.discard(); level.setBlockAndUpdate(s, block("snack_machine").defaultBlockState()); use(s, false); check("a snack machine wants an emerald", things() == 0); p.getInventory().setItem(0, new ItemStack(Items.EMERALD, 3)); p.getInventory().setSelectedSlot(0); use(s, false); check("one emerald, one snack (" + things() + ")", p.getInventory().getItem(0).getCount() == 2 && things() == 1); check("goal: Dinner Is Served", w.goal("snack")); level.removeBlock(s, false); p.getInventory().clearContent();
    }
    int things() { return level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(12)).size(); }
    void digging() { w.clean(); for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(60))) e.discard(); p.getInventory().clearContent(); p.getInventory().setItem(0, new ItemStack(Items.IRON_PICKAXE)); p.getInventory().setSelectedSlot(0);
        List<String> bad = new ArrayList<>(); for (var e : ModBlocks.CITY.entrySet()) { BlockState s = e.getValue().get().defaultBlockState(); if (!new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(s) && s.requiresCorrectToolForDrops()) bad.add(e.getKey()); var drops = Block.getDrops(s, level, base.above(), null, p, p.getMainHandItem()); if (drops.size() != 1 || !drops.getFirst().is(e.getValue().get().asItem())) bad.add(e.getKey() + drops); } check("a pickaxe gets every block back " + bad, bad.isEmpty());
        BlockPos b = base.offset(0, 1, 2); level.setBlockAndUpdate(b, block("concrete_panel_slab").defaultBlockState().setValue(SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.DOUBLE)); var two = Block.getDrops(level.getBlockState(b), level, b, null, p, p.getMainHandItem()); check("a double slab gives two", two.size() == 1 && two.getFirst().getCount() == 2); level.removeBlock(b, false); }
    void dug() { p.getInventory().clearContent(); }

    AABB around(int n) { StructureTemplate t = level.getServer().getStructureTemplateManager().get(ChromeNeon.id(PLACES[n])).orElseThrow(); return new AABB(Vec3.atLowerCornerOf(sky), Vec3.atLowerCornerOf(sky.offset(t.getSize()))).inflate(3); }
    void place(int n) {
        level.getServer().getStructureTemplateManager(); StructureTemplate t = level.getServer().getStructureTemplateManager().get(ChromeNeon.id(PLACES[n])).orElseThrow(); level.getServer().setDifficulty(Difficulty.NORMAL, true);
        t.placeInWorld(level, sky, sky, new StructurePlaceSettings().setKnownShape(true).setFinalizeEntities(true), RandomSource.create(n), 2);
        int count = 0, ours = 0, falls = 0, wrong = 0; for (BlockPos at : BlockPos.betweenClosed(sky, sky.offset(t.getSize()).offset(-1, -1, -1))) { BlockState s = level.getBlockState(at); if (s.isAir()) continue; count++; if (ModBlocks.CITY.containsValue(null)) wrong++; if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals(ChromeNeon.MOD_ID)) ours++; if (!s.canSurvive(level, at)) { falls++; System.out.println("[CNTEST] cannot stay: " + PLACES[n] + " " + at.subtract(sky) + " " + s); } if (s.getBlock() instanceof IronBarsBlock || s.getBlock() instanceof WallBlock) { BlockState better = Block.updateFromNeighbourShapes(s, level, at); if (better != s) { wrong++; if (wrong < 4) System.out.println("[CNTEST] would change: " + PLACES[n] + " " + at.subtract(sky) + " " + s + " -> " + better); } } }
        check(PLACES[n] + " stands (" + count + " blocks, " + ours + " of the mod)", count > 200 && ours > count / 2); check("nothing in it would fall off (" + falls + ")", falls == 0); check("its bars and walls join up (" + wrong + ")", wrong == 0);
    }
    void placed(int n) {
        var guards = level.getEntitiesOfClass(Fighter.class, around(n)); check(PLACES[n] + " has " + guards.size() + " guards", guards.size() == GUARDS[n] && guards.stream().allMatch(g -> g.isPersistenceRequired())); var gang = guards.stream().filter(g -> g instanceof Ganger).map(g -> ((Ganger) g).gang()).distinct().toList(); check("of one gang, who stay close to home " + gang, gang.size() <= 1 && guards.stream().filter(g -> g instanceof Ganger).allMatch(g -> g.hasHome()));
        if (PLACES[n].equals("tower")) tower();
        if (n == 0) check("a fixer works at the noodle bar", level.getEntitiesOfClass(Fixer.class, around(n)).size() == 1);
        for (var e : level.getEntitiesOfClass(Entity.class, around(n), e -> !(e instanceof ServerPlayer))) e.discard(); AABB box = around(n); for (BlockPos at : BlockPos.betweenClosed(BlockPos.containing(box.getMinPosition()), BlockPos.containing(box.getMaxPosition()))) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16); for (var e : level.getEntitiesOfClass(ItemEntity.class, box.inflate(4))) e.discard();
    }
    void chests() {
        var tables = level.getServer().reloadableRegistries(); for (String name : new String[] {"noodle_bar", "street", "clinic", "relay", "hideout_garage", "hideout", "flat", "flat_top", "club", "tower_office", "tower_servers", "tower_lab", "tower_armoury", "tower_vault"}) {
            LootTable table = tables.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ChromeNeon.id("chests/" + name))); var with = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(base)).create(LootContextParamSets.CHEST); int stacks = 0, implants = 0, hacks = 0, least = 99; double diamonds = 0; for (int i = 0; i < 400; i++) { var got = table.getRandomItems(with, i); stacks += got.size(); least = Math.min(least, got.size()); for (ItemStack s : got) { if (s.getItem() instanceof com.chromeneon.item.ImplantItem) implants++; if (s.getItem() instanceof com.chromeneon.item.QuickhackItem) hacks++; if (s.is(Items.DIAMOND)) diamonds += s.getCount(); } }
            check(name + " holds " + stacks / 400F + " things, " + implants / 400F + " implants, " + hacks / 400F + " quickhacks, " + diamonds / 400 + " diamonds", least >= 1 && stacks / 400F > 2 && stacks / 400F < 14 && implants < (name.equals("tower_lab") || name.equals("tower_vault") ? 401 : 260)); } }
    void tower() {
        StructureTemplate t = level.getServer().getStructureTemplateManager().get(ChromeNeon.id("tower")).orElseThrow(); int rungs = 0, y = 1; while (level.getBlockState(sky.offset(9, y, 16)).is(Blocks.LADDER)) { rungs++; y++; } check("the tower's ladder goes from the ground to the roof (" + rungs + " rungs, then " + level.getBlockState(sky.offset(9, y, 16)) + ")", rungs == 48 && level.getBlockState(sky.offset(9, y, 16)).isAir()); int blocked = 0; for (int i = 1; i < 49; i++) if (level.getBlockState(sky.offset(9, i, 15)).isSolidRender()) blocked++; check("and you can step off on every floor (" + blocked + " floors in between)", blocked == 9);
        var guards = level.getEntitiesOfClass(Ganger.class, around(16)); check("its guards are tougher (" + guards.getFirst().getMaxHealth() + ", " + guards.getFirst().getDisplayName().getString() + ")", guards.stream().allMatch(g -> g.corporate() && g.getMaxHealth() == 44 && g.getHealth() == 44 && g.getArmorValue() == 9)); check("a cyberpsycho waits at the top", level.getEntitiesOfClass(Cyberpsycho.class, around(16)).stream().anyMatch(c -> c.getY() > sky.getY() + 38 && c.hasHome()));
        int stuck = 0; for (var g : level.getEntitiesOfClass(Fighter.class, around(16))) if (!level.noCollision(g)) { stuck++; System.out.println("[CNTEST] stuck: " + g.getType() + " " + g.position().subtract(Vec3.atLowerCornerOf(sky))); } check("nobody stands in a wall (" + stuck + ")", stuck == 0);
    }
    void often() {
        var state = level.getChunkSource().getGeneratorState(); var sets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET); var all = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (String name : new String[] {"city", "downtown"}) { var set = sets.getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, ChromeNeon.id(name))).value(); var placed = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement(); int grid = placed.spacing(), tried = 0, made = 0; int reach = name.equals("city") ? 6 : 5; long start = System.nanoTime();
            for (int gx = -reach; gx <= reach; gx++) for (int gz = -reach; gz <= reach; gz++) { var chunk = placed.getPotentialStructureChunk(state.getLevelSeed(), gx * grid, gz * grid); tried++; boolean any = false; for (var entry : set.structures()) { var begun = entry.structure().value().generate(entry.structure(), level.dimension(), level.registryAccess(), level.getChunkSource().getGenerator(), level.getChunkSource().getGenerator().getBiomeSource(), level.getChunkSource().randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.builder().enableCaches().build()), level.getChunkSource().randomState(), level.getServer().getStructureTemplateManager(), level.getSeed(), chunk, level, entry.structure().value().biomes()::contains); if (begun != null && !begun.getPieces().isEmpty()) { any = true; break; } } if (any) made++; }
            double apart = made == 0 ? 0 : 16 * grid * Math.sqrt(tried / (double) made); check(name + ": " + made + " of " + tried + " places are flat enough, so one every " + Math.round(apart) + " blocks or so. " + (System.nanoTime() - start) / 1000000 / tried + " ms for each", made > 2 && apart < (name.equals("city") ? 900 : 2200)); }
    }
    BlockPos city;
    void downtown() {
        var one = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, ChromeNeon.id("downtown"))); var near = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(one), base, 100, false); if (near == null) return; StructureStart made = level.structureManager().getStartForStructure(one.value(), level.getChunk(near.getFirst())); List<String> kinds = new ArrayList<>(); for (var piece : made.getPieces()) if (piece instanceof PoolElementStructurePiece x) kinds.add(x.getElement().toString().replaceAll(".*chromeneon:([a-z_0-9]+).*", "$1")); check("the city has " + kinds.size() + " pieces, one tower and its streets " + kinds, kinds.size() >= 13 && kinds.stream().filter(k -> k.startsWith("end")).count() == 3 && Collections.frequency(kinds, "tower") == 1 && Collections.frequency(kinds, "avenue") == 1);
        BoundingBox b = made.getBoundingBox(); int lowest = made.getPieces().stream().mapToInt(x -> x.getBoundingBox().minY()).min().orElse(0), highest = made.getPieces().stream().mapToInt(x -> x.getBoundingBox().minY()).max().orElse(0); check("all of it on one level", lowest == highest); int under = 0; for (var piece : made.getPieces()) { BoundingBox c = piece.getBoundingBox(); for (int[] q : new int[][] {{c.minX(), c.minZ()}, {c.maxX(), c.minZ()}, {c.minX(), c.maxZ()}, {c.maxX(), c.maxZ()}}) { level.getChunk(q[0] >> 4, q[1] >> 4); if (level.getBlockState(new BlockPos(q[0], c.minY() - 1, q[1])).isAir()) under++; } } check("every corner stands on something (" + under + " don't)", under == 0); int left = 0; for (BlockPos at : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.minY(), b.maxZ())) if (level.getBlockState(at).is(Blocks.JIGSAW)) left++; check("no connectors are left over (" + left + ")", left == 0);
        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ChromeNeon.id("chests/noodle_bar"))); ItemStack map = ItemStack.EMPTY; for (int i = 0; i < 12 && map.isEmpty(); i++) for (ItemStack s : table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(base)).create(LootContextParamSets.CHEST), i)) if (s.is(Items.FILLED_MAP)) map = s; check("a noodle bar can hold a map to it (" + map.getHoverName().getString() + ")", !map.isEmpty() && map.getHoverName().getString().equals("City Map"));
    }
    float byGanger, toGanger;
    void hard() { w.clean(); w.at(0, 0); p.setHealth(20); p.damageCooldownTime = 0; var g = w.make(ModEntities.GANGER.get(), 0, 0, 3); g.setNoAi(true); byGanger = strike(g); toGanger = struck(g); com.chromeneon.config.WorldConfig.set(com.chromeneon.config.WorldConfig.Enemies.HARD); }
    void harder() { var g = w.make(ModEntities.GANGER.get(), 0, 0, 3); g.setNoAi(true); float by = strike(g), to = struck(g); com.chromeneon.config.WorldConfig.set(com.chromeneon.config.WorldConfig.Enemies.NORMAL); check("Hard: they hit 30% harder (" + byGanger + ", " + by + ") and take 25% less (" + toGanger + ", " + to + ")", Math.abs(by / byGanger - 1.3F) < 0.02 && Math.abs(to / toGanger - 0.75F) < 0.08); com.chromeneon.config.WorldConfig.set(com.chromeneon.config.WorldConfig.Nights.OFF); int came = 0; w.clean(); for (int i = 0; i < 200; i++) if (Ganger.maySpawn(ModEntities.GANGER.get(), level, EntitySpawnReason.NATURAL, base, RandomSource.create(i))) came++; check("Nights off: no gangers come (" + came + ")", came == 0); com.chromeneon.config.WorldConfig.set(com.chromeneon.config.WorldConfig.Nights.NORMAL); }
    float strike(Fighter g) { p.setHealth(20); p.damageCooldownTime = 0; try { var m = Fighter.class.getDeclaredMethod("strike", ServerLevel.class, LivingEntity.class, float.class, double.class); m.setAccessible(true); m.invoke(g, level, p, 5F, 0D); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } float lost = 20 - p.getHealth(); p.setHealth(20); return lost; }
    float struck(Fighter g) { float before = g.getHealth(); g.damageCooldownTime = 0; w.hit(g, 8); return before - g.getHealth(); }
    Ganger guard; BlockPos post;
    void settle() { w.clean(); for (int x = -6; x <= 6; x++) for (int z = -20; z <= 20; z++) level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState()); w.at(0, 90); level.getServer().setDifficulty(Difficulty.NORMAL, true); guard = ModEntities.GANGER.get().create(level, EntitySpawnReason.STRUCTURE); guard.snapTo(base.getX() + .5, base.getY(), base.getZ() - 9.5, 0, 0); guard.finalizeSpawn(level, level.getCurrentDifficultyAt(base), EntitySpawnReason.STRUCTURE, null); level.addFreshEntity(guard); guard.snapTo(base.getX() + .5, base.getY(), base.getZ() + 9.5, 0, 0); post = base.north(10); }
    void settled() { check("a guard who got away walks back to his post (" + Math.sqrt(guard.blockPosition().distSqr(post)) + " blocks, at " + guard.position().subtract(Vec3.atBottomCenterOf(post)) + ", after " + guard.getTarget() + ", home " + guard.getHomePosition().subtract(post) + " " + guard.getHomeRadius() + ")", guard.isAlive() && guard.blockPosition().distSqr(post) < 13 * 13); guard.discard(); }
    void found(String name) {
        ServerLevel world = level; var structures = world.registryAccess().lookupOrThrow(Registries.STRUCTURE); Holder<Structure> one = structures.getOrThrow(ResourceKey.create(Registries.STRUCTURE, ChromeNeon.id(name))); long start = System.nanoTime();
        var near = world.getChunkSource().getGenerator().findNearestMapStructure(world, HolderSet.direct(one), base, 100, false); double took = (System.nanoTime() - start) / 1e9; if (near == null) { check("the world has a " + name, false); return; }
        BlockPos at = near.getFirst(); world.getChunk(at); StructureStart made = world.structureManager().getStartForStructure(one.value(), world.getChunk(at)); if (made == null || made.getPieces().isEmpty()) { check(name + " really stands at " + at, false); return; }
        BoundingBox box = made.getPieces().getFirst().getBoundingBox(); for (int cx = box.minX() - 16 >> 4; cx <= box.maxX() + 16 >> 4; cx++) for (int cz = box.minZ() - 16 >> 4; cz <= box.maxZ() + 16 >> 4; cz++) world.getChunk(cx, cz); int ours = 0; for (BlockPos b : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) if (ModBlocks.CITY.values().stream().anyMatch(c -> world.getBlockState(b).is(c.get()))) ours++;
        int[] around = new int[4]; int i = 0; for (int[] c : new int[][] {{box.minX() - 2, box.minZ() - 2}, {box.maxX() + 2, box.minZ() - 2}, {box.minX() - 2, box.maxZ() + 2}, {box.maxX() + 2, box.maxZ() + 2}}) around[i++] = world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, c[0], c[1]) - 1 - box.minY(); Arrays.sort(around);
        check(name + " stands in the world at " + at.getX() + " " + at.getZ() + ", " + (int) Math.sqrt(near.getFirst().distSqr(base.atY(at.getY()))) + " blocks away, ground there " + Arrays.toString(around) + ", found in " + (int) (took * 10) / 10F + " s, " + ours + " blocks", ours > 100);
        if (name.equals("downtown")) System.out.println("[CNTEST] downtown is " + (box.maxX() - box.minX()) + " x " + (box.maxZ() - box.minZ()));
    }
}
