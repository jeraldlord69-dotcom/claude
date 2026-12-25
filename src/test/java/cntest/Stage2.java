package cntest;

import com.chromeneon.block.*;
import com.chromeneon.entity.ChairSeat;
import com.chromeneon.menu.*;
import com.chromeneon.recipe.StationRecipe;
import com.chromeneon.registry.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.*;

/** Test only: checks ores, loot, the Tech Bench and the Ripperdoc Chair on a real server. */
class Stage2 {
    final ServerLevel level; final ServerPlayer player; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now; boolean finished;
    BlockPos bench, chair;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    static Item item(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.parse(id)); }
    static Block block(String id) { return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)); }

    Stage2(ServerPlayer p) {
        player = p; level = p.level();
        BlockPos base = new BlockPos(p.blockPosition().getX(), 200, p.blockPosition().getZ());
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        p.teleportTo(base.getX() + 0.5, 200, base.getZ() + 0.5); bench = base.offset(2, 0, 2); chair = base.offset(-3, 0, 2);
        steps.put(1, this::recipes); steps.put(2, this::ores); steps.put(3, this::drops); steps.put(4, this::loot); steps.put(10, this::benchStart);
        steps.put(40, this::benchSave); steps.put(140, this::benchDone); steps.put(145, this::benchBreak); steps.put(150, this::chairPlace); steps.put(154, this::chairSit);
        steps.put(200, this::chairScreen); steps.put(210, this::chairLeft); steps.put(220, this::chairBreak); steps.put(221, () -> { placeChair(); ChairSeat.setOccupied(level, chair, true); }); steps.put(265, () -> { check("a stuck chair frees itself", !level.getBlockState(chair).getValue(RipperdocChairBlock.OCCUPIED)); finished = true; });
    }
    void tick() { now++; if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("no crash in step " + now + ": " + t, false); } }

    ItemStack craft(String... ids) { var grid = new ArrayList<ItemStack>(); for (String s : ids) grid.add(new ItemStack(item(s))); var in = CraftingInput.of(3, 3, grid);
        return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, level).map(r -> r.value().assemble(in)).orElse(ItemStack.EMPTY); }
    void recipes() {
        String I = "iron_ingot", R = "redstone";
        check("tech bench crafts from vanilla items", craft("copper_ingot", R, "copper_ingot", I, "crafting_table", I, I, I, I).is(ModItems.TECH_BENCH.get()));
        check("neuroblocker crafts from vanilla items", craft("air", "amethyst_shard", "air", R, "golden_carrot", R, "air", "glass_bottle", "air").is(ModItems.NEUROBLOCKER.get()));
        var in = new SingleRecipeInput(new ItemStack(ModItems.RAW_CHROME.get()));
        check("raw chrome smelts", level.getServer().getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, level).map(r -> r.value().assemble(in).is(ModItems.CHROME_INGOT.get())).orElse(false));
        var list = StationRecipe.forStation(level, TechBenchEntity.STATION);
        check("124 blueprints in order " + list.stream().map(h -> h.id().identifier().getPath().replace("tech_bench/", "")).toList(), list.size() == 124 && list.getFirst().value().result().item().value() == ModItems.RIPPERDOC_CHAIR.get());
        List<String> odd = new ArrayList<>(); for (var h : list) for (var cost : h.value().costs()) cost.ingredient().items().forEach(i -> { var id = i.unwrapKey().orElseThrow().identifier(); if (!id.getNamespace().equals("minecraft") && !h.value().tab().equals("recycle") && !(i.value() instanceof com.chromeneon.item.ImplantItem)) odd.add(id + " in " + h.id().identifier()); });
        check("only vanilla materials in what you build " + odd, odd.isEmpty());
        for (String g : List.of("root", "tech_bench", "kiroshi", "ripperdoc_chair", "sandevistan", "reinforced_tendons", "gorilla_arms", "mantis_blades", "neuroblocker", "best_implant", "raw_chrome", "berserk", "monowire", "optical_camo", "second_heart", "full_body")) check("goal " + g, level.getServer().getAdvancements().get(Identifier.parse("chromeneon:main/" + g)) != null);
    }
    void ores() {
        Map<String, int[]> found = new TreeMap<>(); int chunks = 0; int cx = player.chunkPosition().x() + 12, cz = player.chunkPosition().z() + 12;
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) { var chunk = level.getChunk(cx + x, cz + z); chunks++; var pos = new BlockPos.MutableBlockPos();
            for (int y = level.getMinY(); y < 100; y++) for (int a = 0; a < 16; a++) for (int b = 0; b < 16; b++) { String id = BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(pos.set(a, y, b)).getBlock()).getPath();
                if (id.endsWith("_ore")) { int[] v = found.computeIfAbsent(id.replace("deepslate_", ""), k -> new int[]{0, 999, -999}); v[0]++; v[1] = Math.min(v[1], y); v[2] = Math.max(v[2], y); } } }
        for (var e : found.entrySet()) System.out.printf("[CNTEST] INFO %-14s %.2f per chunk, y %d to %d%n", e.getKey(), e.getValue()[0] / (double) chunks, e.getValue()[1], e.getValue()[2]);
        int s = found.getOrDefault("scrap_ore", new int[1])[0], c = found.getOrDefault("chrome_ore", new int[1])[0], d = found.getOrDefault("diamond_ore", new int[1])[0], i = found.getOrDefault("iron_ore", new int[1])[0];
        check("scrap ore generates, less than iron", s > 0 && s < i); check("chrome ore generates, rarer than diamond", c > 0 && c < d);
    }
    int count(List<ItemStack> l, Item i) { return l.stream().filter(s -> s.is(i)).mapToInt(ItemStack::getCount).sum(); }
    void drops() {
        BlockState scrap = ModBlocks.SCRAP_ORE.get().defaultBlockState(), chrome = ModBlocks.DEEPSLATE_CHROME_ORE.get().defaultBlockState();
        ItemStack stone = new ItemStack(item("stone_pickaxe")), wood = new ItemStack(item("wooden_pickaxe")), iron = new ItemStack(item("iron_pickaxe")), diamond = new ItemStack(item("diamond_pickaxe"));
        check("scrap ore needs a stone pickaxe", stone.isCorrectToolForDrops(scrap) && !wood.isCorrectToolForDrops(scrap)); check("chrome ore needs a diamond pickaxe", diamond.isCorrectToolForDrops(chrome) && !iron.isCorrectToolForDrops(chrome));
        int total = 0, max = 0; for (int i = 0; i < 300; i++) { int n = count(Block.getDrops(scrap, level, bench, null, player, stone), ModItems.SCRAP.get()); total += n; max = Math.max(max, n); }
        check("scrap ore drops 1 to 3 (average " + total / 300.0 + ")", max == 3 && total > 450 && total < 750); check("chrome ore drops raw chrome", count(Block.getDrops(chrome, level, bench, null, player, diamond), ModItems.RAW_CHROME.get()) == 1);
    }
    void loot() {
        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("chests/simple_dungeon")));
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST); int with = 0, circuits = 0, chrome = 0;
        for (int i = 0; i < 1000; i++) { var l = table.getRandomItems(params); if (count(l, ModItems.SCRAP.get()) > 0) with++; if (count(l, ModItems.CIRCUIT.get()) > 0) circuits++; chrome += count(l, ModItems.RAW_CHROME.get()); }
        check("dungeon chests: scrap in " + with / 10.0 + "%, circuits in " + circuits / 10.0 + "%, no chrome", with > 540 && with < 660 && circuits > 240 && circuits < 360 && chrome == 0);
        var city = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("chests/ancient_city"))); int c = 0; for (int i = 0; i < 1000; i++) if (count(city.getRandomItems(params), ModItems.RAW_CHROME.get()) > 0) c++;
        check("ancient city chests: raw chrome in " + c / 10.0 + "%", c > 150 && c < 260);
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("minecraft:zombie")); int got = 0, free = 0;
        for (int i = 0; i < 400; i++) { var z = (LivingEntity) type.create(level, EntitySpawnReason.COMMAND); z.setPos(player.getX(), 200, player.getZ() + 3); level.addFreshEntity(z); boolean mine = i % 2 == 0; z.hurtServer(level, mine ? level.damageSources().playerAttack(player) : level.damageSources().generic(), 1000);
            for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(8))) { if (e.getItem().is(ModItems.SCRAP.get())) { if (mine) got++; else free++; } e.discard(); } }
        check("zombies you kill drop scrap " + got / 2.0 + "% of the time, others never", got > 14 && got < 50 && free == 0);
    }
    int carried(Item i) { return count(player.getInventory().getNonEquipmentItems(), i); }
    void give(Item i, int n) { player.getInventory().add(new ItemStack(i, n)); }
    TechBenchEntity be() { return (TechBenchEntity) level.getBlockEntity(bench); }
    void benchStart() {
        level.setBlockAndUpdate(bench, ModBlocks.TECH_BENCH.get().defaultBlockState().setValue(TechBenchBlock.FACING, Direction.SOUTH)); player.getInventory().clearContent(); be().open(player);
        var menu = (TechBenchMenu) player.containerMenu; check("bench screen opens with every blueprint", menu.blueprints.size() == 124 && menu.stillValid(player)); Item red = item("redstone"), carrot = item("golden_carrot");
        check("can't make anything with nothing", !menu.clickMenuButton(player, 1)); give(item("glass_bottle"), 3); give(carrot, 2); give(red, 9);
        check("one ingredient short takes nothing", !menu.clickMenuButton(player, 1) && carried(red) == 9 && carried(carrot) == 2); give(item("amethyst_shard"), 2); give(ModItems.SCRAP.get(), 12);
        check("bad button numbers are ignored", !menu.clickMenuButton(player, 999) && !menu.clickMenuButton(player, -1));
        check("job starts and takes the exact price", menu.clickMenuButton(player, 1) && carried(red) == 5 && carried(carrot) == 0 && carried(item("glass_bottle")) == 0);
        check("busy bench refuses a second job", !menu.clickMenuButton(player, 119) && carried(ModItems.SCRAP.get()) == 12); check("bench shows it is working", level.getBlockState(bench).getValue(TechBenchBlock.WORKING));
    }
    void benchSave() {
        var tag = be().saveWithFullMetadata(level.registryAccess()); var copy = (TechBenchEntity) BlockEntity.loadStatic(bench, level.getBlockState(bench), tag, level.registryAccess());
        check("half-done work survives saving (" + copy.data.get(0) + "/" + copy.data.get(1) + ")", copy.data.get(0) > 5 && copy.data.get(1) == 120 && copy.making().is(ModItems.NEUROBLOCKER.get()));
        check("nothing in the output early", be().output.getItem(0).isEmpty());
    }
    void benchDone() {
        var menu = (TechBenchMenu) player.containerMenu; check("3 neuroblockers after 6 seconds", be().output.getItem(0).is(ModItems.NEUROBLOCKER.get()) && be().output.getItem(0).getCount() == 3 && !level.getBlockState(bench).getValue(TechBenchBlock.WORKING));
        check("a different item can't start while the output is full", !menu.clickMenuButton(player, 119) && carried(ModItems.SCRAP.get()) == 12);
        menu.quickMoveStack(player, 0); check("shift-click takes them once", carried(ModItems.NEUROBLOCKER.get()) == 3 && be().output.getItem(0).isEmpty());
        check("scrap recycles into iron", menu.clickMenuButton(player, 119) && carried(ModItems.SCRAP.get()) == 7);
    }
    List<ItemStack> ground() { var l = new ArrayList<ItemStack>(); for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(9))) { l.add(e.getItem().copy()); e.discard(); } return l; }
    void benchBreak() {
        ground(); player.closeContainer(); player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("diamond_pickaxe"))); player.gameMode.destroyBlock(bench); var l = ground();
        check("breaking a working bench drops it and refunds the job " + l, count(l, ModItems.TECH_BENCH.get()) == 1 && count(l, ModItems.SCRAP.get()) == 5 && count(l, item("iron_ingot")) == 0);
    }
    void placeChair() { BlockState s = ModBlocks.RIPPERDOC_CHAIR.get().defaultBlockState().setValue(RipperdocChairBlock.FACING, Direction.NORTH); level.setBlockAndUpdate(chair, s); s.getBlock().setPlacedBy(level, chair, s, player, ItemStack.EMPTY); }
    boolean chairWhole() { return level.getBlockState(chair).getBlock() instanceof RipperdocChairBlock && level.getBlockState(chair.north()).getBlock() instanceof RipperdocChairBlock && level.getBlockState(chair.north()).getValue(RipperdocChairBlock.PART) == BedPart.HEAD; }
    boolean chairGone() { return level.getBlockState(chair).isAir() && level.getBlockState(chair.north()).isAir(); }
    void chairPlace() {
        player.teleportTo(chair.getX() + 0.5, 200, chair.getZ() + 2.5); player.setYRot(180); player.setXRot(60); var stack = new ItemStack(ModItems.RIPPERDOC_CHAIR.get()); player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(chair.below()).add(0, 0.5, 0), Direction.UP, chair.below(), false); level.setBlockAndUpdate(chair.north(), Blocks.STONE.defaultBlockState());
        player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit); check("chair won't fit in a one-block gap", level.getBlockState(chair).isAir() && stack.getCount() == 1);
        level.setBlockAndUpdate(chair.north(), Blocks.AIR.defaultBlockState()); player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit); check("chair places both halves from your hand", chairWhole() && stack.isEmpty());
    }
    boolean chromed() { return player.getAdvancements().getOrStartProgress(level.getServer().getAdvancements().get(Identifier.parse("chromeneon:main/ripperdoc_chair"))).isDone(); }
    void chairSit() {
        player.getInventory().add(new ItemStack(ModItems.RIPPERDOC_CHAIR.get())); player.containerMenu.broadcastChanges(); check("owning a chair is not enough for the goal", !chromed());
        var hit = new BlockHitResult(Vec3.atCenterOf(chair), Direction.UP, chair, false); player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        check("right click sits you down", player.getVehicle() instanceof ChairSeat); check("sitting down earns the goal", chromed()); check("both halves show occupied", level.getBlockState(chair).getValue(RipperdocChairBlock.OCCUPIED) && level.getBlockState(chair.north()).getValue(RipperdocChairBlock.OCCUPIED));
        check("seat counts as taken", ChairSeat.isTaken(level, chair));
    }
    void chairScreen() { check("body screen opens by itself", player.containerMenu instanceof ChairMenu && player.containerMenu.stillValid(player)); player.closeContainer(); player.stopRiding(); }
    void chairLeft() { check("standing up frees the chair", !level.getBlockState(chair).getValue(RipperdocChairBlock.OCCUPIED) && !ChairSeat.isTaken(level, chair) && level.getEntitiesOfClass(ChairSeat.class, new AABB(chair).inflate(3)).isEmpty() && !player.isPassenger());
        System.out.println("[CNTEST] INFO stood up at " + player.position().subtract(Vec3.atLowerCornerOf(chair))); check("you are not stuck inside it", level.noCollision(player)); }
    void chairBreak() {
        Item it = ModItems.RIPPERDOC_CHAIR.get(); var pick = new ItemStack(item("diamond_pickaxe"));
        ground(); player.setItemInHand(InteractionHand.MAIN_HAND, pick); player.gameMode.destroyBlock(chair); var l = ground(); check("breaking the foot drops one chair " + l, chairGone() && count(l, it) == 1);
        placeChair(); player.gameMode.destroyBlock(chair.north()); l = ground(); check("breaking the head drops one chair " + l, chairGone() && count(l, it) == 1);
        player.setGameMode(GameType.CREATIVE); placeChair(); player.gameMode.destroyBlock(chair.north()); l = ground(); check("creative gives no free chair (head) " + l, chairGone() && l.isEmpty());
        placeChair(); player.gameMode.destroyBlock(chair); l = ground(); check("creative gives no free chair (foot) " + l, chairGone() && l.isEmpty()); player.setGameMode(GameType.SURVIVAL);
    }
}
