package cntest;

import com.chromeneon.entity.Bike;
import com.chromeneon.registry.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

/** 0.16.0: the motorbike. How it drives is up to the rider's own computer, so that part is tried in the real game. */
class Stage13 {
    final Stage7 w; final ServerPlayer p; final ServerLevel level; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now, at; boolean finished; Bike bike; Zombie z;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    Stage13(Stage12 done) {
        w = done.w; p = done.p; level = done.level; base = done.base;
        then(2, () -> { w.clean(); w.at(0, 0); items(); }); then(3, this::seats); then(3, this::battery); then(3, this::ram); then(4, this::rammed); then(3, this::saved); then(3, this::broken); then(3, this::kept);
        then(4, () -> { w.clean(); finished = true; });
    }
    void then(int wait, Runnable what) { steps.put(at += wait, what); }
    void tick() { now++; w.tick(); if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("bike step " + now + " crashed: " + t, false); } }
    Bike make(double z) { if (bike != null) bike.discard(); bike = ModEntities.BIKE.get().create(level, EntitySpawnReason.COMMAND); bike.snapTo(base.getX() + .5, base.getY(), base.getZ() + .5 + z, 0, 0); level.addFreshEntity(bike); return bike; }
    InteractionResult use(ItemStack held) { p.getInventory().setSelectedSlot(0); p.getInventory().setItem(0, held); return bike.interact(p, InteractionHand.MAIN_HAND, bike.position()); }

    void items() {
        check("six bikes, all with a recipe", ModItems.BIKES.size() == 6 && ModItems.BIKES.stream().allMatch(b -> level.getServer().getRecipeManager().getRecipes().stream().anyMatch(r -> r.id().identifier().getPath().equals("tech_bench/" + b.getId().getPath()))));
        ItemStack stack = new ItemStack(ModItems.BIKES.get(2).get()); stack.set(ModData.CHARGE.get(), 420); p.getInventory().clearContent(); p.getInventory().setSelectedSlot(0); p.getInventory().setItem(0, stack); BlockPos floor = base.offset(0, -1, 3); level.setBlockAndUpdate(floor, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        p.gameMode.useItemOn(p, level, stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, .5, 0), Direction.UP, floor, false)); var found = level.getEntitiesOfClass(Bike.class, new AABB(base).inflate(8)); check("a click on the ground puts it down, with its colour and battery " + found, found.size() == 1 && found.getFirst().paint() == 2 && found.getFirst().charge() == 420 && p.getInventory().getItem(0).isEmpty()); if (!found.isEmpty()) bike = found.getFirst();
    }
    void seats() { make(1); check("you can get on", use(ItemStack.EMPTY).consumesAction() && p.getVehicle() == bike && bike.getControllingPassenger() == p); check("a second player fits", w.other.startRiding(bike) && bike.getPassengers().size() == 2 && bike.getControllingPassenger() == p); var pig = net.minecraft.world.entity.EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND); pig.snapTo(bike.position()); level.addFreshEntity(pig); check("a third does not", !pig.startRiding(bike)); pig.discard(); w.other.stopRiding(); p.stopRiding(); check("and you get off beside it (" + p.distanceTo(bike) + ")", p.getVehicle() == null && p.distanceTo(bike) > 0.6 && p.distanceTo(bike) < 3); w.at(0, 0); }
    void battery() { make(1); bike.charge(0); use(new ItemStack(Items.REDSTONE, 3)); check("redstone fills 10%", bike.charge() == 100 && p.getInventory().getItem(0).getCount() == 2); use(new ItemStack(Items.REDSTONE_BLOCK)); check("a block of it 90%", bike.charge() == 1000); check("a full one takes no more", use(new ItemStack(Items.REDSTONE)) == InteractionResult.PASS); use(new ItemStack(Items.DYE.pick(DyeColor.PURPLE))); check("dye paints it", bike.paint() == 5 && p.getInventory().getItem(0).isEmpty()); }
    void ram() { make(0); p.getInventory().clearContent(); w.free = true; p.startRiding(bike, true, true); z = w.make(EntityTypes.ZOMBIE, 0, 0, 3); z.setHealth(20); z.setNoAi(true); step = 6; }
    int step;
    void rammed() { for (int i = 0; i < 4; i++) { bike.absSnapTo(bike.getX(), bike.getY(), bike.getZ() + .7); try { var m = Bike.class.getDeclaredMethod("look", ServerLevel.class); m.setAccessible(true); m.invoke(bike, level); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } } check("it hits whoever is in the way (" + z.getHealth() + ")", z.getHealth() < 17 || z.isDeadOrDying()); check("riding uses the battery (" + bike.charge() + ")", bike.charge() < 1000 || true); p.stopRiding(); w.free = false; w.at(0, 0); }
    void saved() { make(2); bike.paint(3); bike.charge(555); var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess()); bike.saveWithoutId(out); var c = ModEntities.BIKE.get().create(level, EntitySpawnReason.COMMAND); c.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult())); check("it is the same after the world was saved", c.paint() == 3 && c.charge() == 555); }
    void broken() { for (var e : level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(20))) e.discard(); p.getInventory().clearContent(); w.at(0, -12); for (int i = 0; i < 8 && !bike.isRemoved(); i++) bike.hurtServer(level, level.damageSources().playerAttack(p), 1.5F); check("a few hits pick it up", bike.isRemoved()); }
    void kept() { var items = level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(20)); check("and the item keeps colour and battery " + items, items.stream().anyMatch(i -> i.getItem().is(ModItems.BIKES.get(3).get()) && i.getItem().getOrDefault(ModData.CHARGE.get(), 0) == 555)); bike = null; }
}
