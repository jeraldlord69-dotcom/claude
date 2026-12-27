package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.mob.*;
import com.chromeneon.mob.Fighter.Move;
import com.chromeneon.registry.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

/** 0.14.0: Sable Rook, every move of his, how you get to him, and what he leaves. */
class Stage11 {
    final Stage10 last; final Stage8 e; final Stage7 w; final ServerPlayer p; final ServerLevel level; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now, at; boolean finished; Rook rook; Zombie z, y; float before; Vec3 was, his; final EnumSet<Move> seen = EnumSet.noneOf(Move.class);
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    Stage11(Stage10 done) {
        last = done; e = last.e; w = e.w; p = e.p; level = e.level; base = e.base;
        then(3, () -> { fresh(5); check("Sable Rook has 640 health", rook.getMaxHealth() == 640 && rook.getHealth() == 640); rook.measure(3); check("and more for three players (" + rook.getMaxHealth() + ")", rook.getMaxHealth() == 1020); check("nobody hacks his mind", Deck.tough(rook)); });
        then(2, () -> { fresh(3); move(Move.CUTS); }); then(48, () -> check("four cuts hurt (" + p.getHealth() + ")", hurt() > 8));
        then(2, () -> { fresh(5.5); move(Move.THRUST); }); then(20, () -> check("the lance reaches 5 blocks (" + hurt() + ")", hurt() > 9));
        then(2, () -> { fresh(5.5); move(Move.THRUST); }); then(12, () -> w.at(3, 0)); then(8, () -> check("a step aside is enough", hurt() == 0));
        then(2, () -> { fresh(16); move(Move.AIM); }); then(42, () -> check("his shot hits someone who stands still (" + hurt() + ")", hurt() > 9));
        then(2, () -> { fresh(16); move(Move.AIM); }); then(30, () -> w.at(4, 0)); then(12, () -> check("but not someone who moved after the line stopped", hurt() == 0));
        then(2, () -> { fresh(16); for (int i = 0; i < 3; i++) level.setBlockAndUpdate(base.offset(0, i, 8), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()); move(Move.AIM); }); then(42, () -> { check("a wall stops it", hurt() == 0); for (int i = 0; i < 3; i++) level.removeBlock(base.offset(0, i, 8), false); });
        then(2, () -> { fresh(5); move(Move.FAN); }); then(26, () -> check("he springs back and throws (" + hurt() + ", " + rook.distanceTo(p) + ")", hurt() >= 3 && rook.distanceTo(p) > 6));
        then(2, () -> { fresh(9); w.free = true; move(Move.CASTLE); was = p.position(); his = rook.position(); }); then(23, () -> { check("he takes your place, and you take his", p.position().distanceTo(his) < 1.5 && rook.position().distanceTo(was) < 2.5); w.free = false; });
        then(2, () -> { fresh(8); move(Move.LANES); }); then(60, () -> check("standing still on a lit line hurts (" + hurt() + ")", hurt() > 8)); then(20, () -> { check("afterwards he is worn out", rook.open()); before = rook.getHealth(); rook.getAttribute(Attributes.ARMOR).setBaseValue(0); rook.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(0); w.hit(rook, 20); check("and takes 35% more (" + (before - rook.getHealth()) + ")", Math.abs(before - rook.getHealth() - 27) < 0.1); });
        then(2, () -> { fresh(8); move(Move.LANES); }); then(52, () -> w.at(1.8, 1.8)); then(8, () -> check("between the lines nothing happens (" + hurt() + ")", hurt() == 0));
        then(2, () -> { fresh(9); move(Move.CALL); }); then(28, () -> check("two drones come when he calls", level.getEntitiesOfClass(SecurityDrone.class, new AABB(base).inflate(40)).size() == 2));
        then(2, () -> { fresh(9); w.tough = true; w.frail = false; seen.clear(); rook.setTarget(p); rook.setHealth(400); }); then(500, () -> { check("in a real fight he uses many moves (" + seen + ", phase " + rook.phase() + ")", rook.phase() == 2 && seen.stream().filter(m -> m != Move.NONE).count() >= 4); rook.setHealth(180); }); then(300, () -> { check("and reaches his last phase (" + seen + ")", rook.phase() == 3 && seen.stream().filter(m -> m != Move.NONE).count() >= 4); w.tough = false; });
        then(2, this::ends); then(70, this::loot);
        then(2, this::board); then(2, this::arms); then(30, this::armed);
        then(4, () -> { w.clean(); e.bare(); finished = true; });
    }
    Move shown;
    void then(int wait, Runnable what) { steps.put(at += wait, what); }
    void tick() { now++; w.tick(); if (rook != null) { if (rook.move() != shown) { shown = rook.move(); if (w.tough) System.out.println("[CNTEST] move " + now + " " + shown + " at " + Math.round(rook.distanceTo(p) * 10) / 10F + " phase " + rook.phase()); } seen.add(rook.move()); } if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("rook step " + now + " crashed: " + t, false); } }
    float hurt() { return 100 - p.getHealth(); }
    /** Only this move: he doesn't choose anything himself for a while. */
    void fresh(double away) { w.clean(); w.at(0, 0); p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100); e.bare(); p.setHealth(100); p.damageCooldownTime = 0; w.frail = true; rook = w.make(ModEntities.ROOK.get(), 0, 0, away); rook.setYRot(180); rook.setYBodyRot(180); }
    void move(Move m) { rook.setTarget(p); Stage7.begin(rook, m); }

    void ends() { w.frail = false; p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20); p.setHealth(20); Jobs.of(p).active.clear(); var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess()); rook.measure(2); rook.setHealth(700); rook.saveWithoutId(out); var c = ModEntities.ROOK.get().create(level, EntitySpawnReason.COMMAND); c.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult())); check("he is the same after the world was saved (" + c.getHealth() + " of " + c.getMaxHealth() + ")", c.getMaxHealth() == 830 && c.getHealth() == 700 && c.phase() == 3); w.hit(rook, 100000); check("he can be beaten", rook.isDeadOrDying()); check("goal: Checkmate", w.goal("rook")); }
    void loot() { List<ItemStack> left = new ArrayList<>(); for (var it : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(base).inflate(60))) left.add(it.getItem()); for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (!p.getInventory().getItem(i).isEmpty()) left.add(p.getInventory().getItem(i)); check("he is gone, and left netherite, a star and a good quickhack " + left, rook.isRemoved() && left.stream().filter(x -> x.is(Items.NETHERITE_INGOT)).mapToInt(ItemStack::getCount).sum() >= 2 && left.stream().anyMatch(x -> x.is(Items.NETHER_STAR)) && left.stream().anyMatch(x -> x.getItem() instanceof com.chromeneon.item.QuickhackItem q && q.hack.from >= 4));
        w.clean(); int n = 0; for (int i = 0; i < 300; i++) { var r = ModEntities.ROOK.get().create(level, EntitySpawnReason.COMMAND); r.snapTo(base.getX(), base.getY() + 1, base.getZ()); try { var m = Rook.class.getDeclaredMethod("treasure", ServerLevel.class); m.setAccessible(true); m.invoke(r, level); } catch (ReflectiveOperationException x) { throw new RuntimeException(x); } } n = w.dropped(ModItems.IMPLANTS.get(ImplantType.ROOK_ARMS).getFirst().get()); check("about a third leave the arms (" + n + " of 300)", n > 70 && n < 135); w.clean(); }
    void board() { Jobs jobs = Jobs.of(p); jobs.active.clear(); jobs.finished = 8; jobs.look(p, 77); check("no word about him before nine jobs", jobs.offered.stream().noneMatch(j -> j.kind() == Job.Kind.ROOK)); jobs.finished = 9; jobs.look(p, 78); int at = -1; for (int i = 0; i < jobs.offered.size(); i++) if (jobs.offered.get(i).kind() == Job.Kind.ROOK) at = i; check("then every fixer has it", at == 2 && jobs.offered.getLast().kind() == Job.Kind.CYBERPSYCHO); check("it pays a tier V implant, netherite and a quickhack " + jobs.offered.get(at).pay(), jobs.offered.get(at).pay().size() == 4); p.getInventory().clearContent(); check("taking it gives you the black contract", jobs.take(p, at) && p.getInventory().contains(new ItemStack(ModItems.BLACK_CONTRACT.get()))); jobs.active.clear(); jobs.finished = 0; }
    void arms() { e.start(ImplantType.ROOK_ARMS, 1); check("others see the arms", (Look.of(Cyberware.of(p)).kiln() & Look.ROOK) != 0); z = e.zombie(0, 2.5); y = e.zombie(0, 7); }
    void armed() { check("they cut the closest one by themselves (" + (200 - z.getHealth()) + ")", Math.abs(200 - z.getHealth() - 9) < 0.2 && y.getHealth() == 200); check("and then rest", Cyberware.of(p).waiting(ImplantType.ROOK_ARMS) > 0); }
}
