package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.mob.*;
import com.chromeneon.mob.Fighter.Move;
import com.chromeneon.registry.*;
import com.chromeneon.weapon.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** 0.17.0: the bosses of the four small places, and what they leave behind. */
class Stage15 {
    final Stage7 w; final ServerPlayer p; final ServerLevel level; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now, at; boolean finished; Keeper boss; SecurityDrone drone; float before; Vec3 spot; boolean hold = true;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    Stage15(Stage14 done) {
        w = done.w; p = done.p; level = done.level; base = done.base; w.free = false;
        then(2, () -> { w.clean(); level.getServer().setDifficulty(Difficulty.NORMAL, true); for (int x = -16; x <= 16; x++) for (int z = -16; z <= 16; z++) for (int y = -1; y <= 6; y++) level.setBlock(base.offset(x, y, z), (y < 0 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2 | 16); exist(); });
        // Grist
        then(3, () -> fight(ModEntities.GRIST.get(), 6, 0)); then(2, () -> go(Move.QUAKE)); then(40, () -> { check("his wave hits whoever stands in it (" + lost() + ")", lost() > 6 && lost() < 11); rest(); });
        then(2, () -> { fight(ModEntities.GRIST.get(), 6, 0); w.at(0, 0); go(Move.QUAKE); up = true; }); then(52, () -> { up = false; check("and passes under whoever jumps (" + lost() + ")", lost() == 0); check("then he is out of breath", boss.open()); before = boss.getHealth(); boss.damageCooldownTime = 0; w.hit(boss, 10); more = before - boss.getHealth(); }); then(50, () -> { check("not for long", !boss.open()); before = boss.getHealth(); boss.damageCooldownTime = 0; w.hit(boss, 10); check("and takes a good third more until then (" + more + ", " + (before - boss.getHealth()) + ")", more / (before - boss.getHealth()) > 1.3 && more / (before - boss.getHealth()) < 1.5); });
        then(2, () -> { fight(ModEntities.GRIST.get(), 9, 0); w.free = true; go(Move.MAGNET); }); then(34, () -> { check("his magnet pulls you in (" + p.distanceTo(boss) + " blocks away)", p.distanceTo(boss) < 7.5); w.free = false; });
        // Vesper
        then(2, () -> { fight(ModEntities.VESPER.get(), 8, 0); go(Move.SURGE); }); then(44, () -> { check("a circle goes off under you (" + lost() + ")", lost() > 5); rest(); });
        then(2, () -> { fight(ModEntities.VESPER.get(), 8, 0); go(Move.SURGE); }); then(10, () -> w.at(-7, -7)); then(12, () -> w.at(7, -7)); then(38, () -> { check("step out of it in time and nothing happens (" + lost() + ")", lost() == 0); });
        then(2, () -> { fight(ModEntities.VESPER.get(), 8, 0); go(Move.JOLT); }); then(30, () -> { check("her jolt hits (" + lost() + ")", lost() > 5); rest(); });
        then(2, () -> { fight(ModEntities.VESPER.get(), 8, 0); go(Move.JOLT); }); then(19, () -> w.at(4, 0)); then(12, () -> check("but not if you move at the last moment (" + lost() + ")", lost() == 0));
        then(2, () -> { fight(ModEntities.VESPER.get(), 6, 0); before = boss.getHealth(); boss.damageCooldownTime = 0; w.hit(boss, 20); more = before - boss.getHealth(); drone = w.make(ModEntities.SECURITY_DRONE.get(), 3, 3, 6); drone.setNoAi(true); }); then(3, () -> { before = boss.getHealth(); boss.damageCooldownTime = 0; w.hit(boss, 20); check("a drone shields her: " + (before - boss.getHealth()) + " instead of " + more, Math.abs((before - boss.getHealth()) / more - .25) < .03); drone.discard(); spot = boss.position(); go(Move.BLINK); }); then(14, () -> check("she gets away from you (" + boss.position().distanceTo(spot) + " blocks)", boss.position().distanceTo(spot) > 1.5 && level.noCollision(boss)));
        then(2, () -> { fight(ModEntities.VESPER.get(), 8, 0); go(Move.CALL); }); then(28, () -> check("and calls two drones (" + drones() + ")", drones() == 2));
        // Kessa
        then(2, () -> { fight(ModEntities.KESSA.get(), 7, 0); spot = boss.position(); go(Move.IAI); }); then(30, () -> { check("her draw cuts everyone on the line (" + lost() + ")", lost() > 8); check("and carries her past you (" + boss.position().distanceTo(spot) + ")", boss.position().distanceTo(spot) > 8 && level.noCollision(boss)); rest(); });
        then(2, () -> { fight(ModEntities.KESSA.get(), 7, 0); go(Move.IAI); }); then(18, () -> w.at(4, 0)); then(14, () -> check("step aside and she misses (" + lost() + ")", lost() == 0));
        then(2, () -> { fight(ModEntities.KESSA.get(), 6, 0); go(Move.STANCE); }); then(10, () -> { before = boss.getHealth(); boss.damageCooldownTime = 0; w.hit(boss, 20); check("in her stance nothing hurts her", boss.getHealth() == before); }); then(3, () -> check("and she answers with a draw (" + boss.move() + ")", boss.move() == Move.IAI));
        // The Matron
        then(2, () -> { fight(ModEntities.MATRON.get(), 8, 0); go(Move.SWEEP); }); then(80, () -> { check("her beam burns whoever stands in it (" + lost() + ")", lost() > 6); rest(); });
        then(2, () -> { fight(ModEntities.MATRON.get(), 8, 0); go(Move.SWEEP); up = true; }); then(80, () -> { up = false; check("and passes under whoever jumps (" + lost() + ")", lost() == 0); });
        then(2, () -> { fight(ModEntities.MATRON.get(), 9, 0); go(Move.BARRAGE); }); then(66, () -> { check("her guns hit (" + lost() + ")", lost() > 3); rest(); });
        then(2, () -> { fight(ModEntities.MATRON.get(), 9, 0); go(Move.BOMBS); }); then(56, () -> { check("so do her bombs (" + lost() + ")", lost() > 5); rest(); });
        // All of them
        for (int i = 0; i < 4; i++) { int n = i; then(3, () -> fight(TYPES.get(n).get(), 7, 0)); then(3, () -> { boss.setLastHurtByPlayer(p, 100); boss.hurtServer(level, p.damageSources().playerAttack(p), 5000); boss.hurtServer(level, p.damageSources().playerAttack(p), 5000); boss.hurtServer(level, p.damageSources().playerAttack(p), 5000); }); then(4, () -> falls(n)); }
        then(3, this::home); then(160, this::went); then(3, this::natural); then(400, this::fought);
        then(3, this::rewards); then(8, this::hive); then(10, this::hiveHit); then(4, () -> { w.clean(); finished = true; });
    }
    float more; boolean up;
    static final List<net.minecraftforge.registries.RegistryObject<? extends EntityType<? extends Keeper>>> TYPES = List.of(ModEntities.GRIST, ModEntities.VESPER, ModEntities.KESSA, ModEntities.MATRON); static final String[] NAMES = {"grist", "vesper", "kessa", "matron"};
    void then(int wait, Runnable what) { steps.put(at += wait, what); }
    Vec3 pre = Vec3.ZERO; void tick() { now++; pre = p.position().subtract(Vec3.atBottomCenterOf(base)); w.tick(); if (up) p.absSnapTo(p.getX(), base.getY() + 1, p.getZ(), 0, 0); if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("boss step " + now + " crashed: " + t, false); } }
    void fight(EntityType<? extends Keeper> type, double z, double x) { w.clean(); w.free = false; w.at(0, 0); p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); p.setHealth(200); p.removeAllEffects(); p.damageCooldownTime = 0; boss = w.make(type, x, 0, z); boss.setTarget(p); setRest(1000); }
    /** Nothing but the move we ask for. */
    void setRest(int ticks) { try { var f = Fighter.class.getDeclaredField("rest"); f.setAccessible(true); f.setInt(boss, ticks); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } }
    void go(Move m) { boss.setOnGround(true); Stage7.begin(boss, m); }
    float lost() { return 200 - p.getHealth(); }
    void rest() { p.setHealth(200); p.clearFire(); }
    int drones() { return level.getEntitiesOfClass(SecurityDrone.class, new AABB(base).inflate(30)).size(); }

    void exist() { for (String n : NAMES) check(n + " exists, with an egg, a goal and drops", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(com.chromeneon.ChromeNeon.id(n)) && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(com.chromeneon.ChromeNeon.id(n + "_spawn_egg")) && level.getServer().getAdvancements().get(com.chromeneon.ChromeNeon.id("main/" + n)) != null); }
    void falls(int n) {
        Item own = n == 2 ? ModItems.STILL_BLADE.get() : ModItems.ATTACHMENTS.get(n == 0 ? Attachment.WRECKER : n == 1 ? Attachment.JAMMER : Attachment.HIVE_LINK).get(); var things = level.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(40)); check(NAMES[n] + " falls and leaves its own thing behind, and diamonds " + things.stream().map(i -> i.getItem().toString()).toList(), !boss.isAlive() && things.stream().filter(i -> i.getItem().is(own)).count() == 1 && things.stream().anyMatch(i -> i.getItem().is(Items.DIAMOND)));
        check("goal for " + NAMES[n], w.goal(NAMES[n])); things.forEach(Entity::discard);
    }
    void home() { w.clean(); w.at(0, 0); boss = ModEntities.GRIST.get().create(level, EntitySpawnReason.STRUCTURE); boss.snapTo(base.getX() + .5, base.getY(), base.getZ() + .5, 0, 0); boss.finalizeSpawn(level, level.getCurrentDifficultyAt(base), EntitySpawnReason.STRUCTURE, null); level.addFreshEntity(boss); check("one from a building has a home", boss.hasHome()); boss.setTarget(p); check("it goes for you when you come close", boss.getTarget() == p); boss.setHealth(200); boss.snapTo(base.getX() + 12.5, base.getY(), base.getZ() + .5, 0, 0); w.at(0, 60); for (var q : level.players()) if (q != p) q.snapTo(q.getX(), q.getY(), base.getZ() + 400); }
    void went() { check("it lets you go, walks back and recovers (" + boss.getHealth() + ", " + Math.sqrt(boss.blockPosition().distSqr(base)) + " blocks from home, players " + level.players().stream().map(q -> q.getName().getString() + " " + (int) q.distanceTo(boss)).toList() + ")", boss.getTarget() == null && boss.getHealth() > 240 && boss.blockPosition().distSqr(base) < 25); }
    /** The real thing: nobody tells it what to do. */
    final Set<Move> used = new HashSet<>(); void natural() { fight(ModEntities.KESSA.get(), 7, 0); setRest(0); boss.setHealth(boss.getMaxHealth() * .5F); steps.put(now + 1, () -> watch(390)); }
    void watch(int left) { used.add(boss.move()); p.setHealth(200); if (left > 0) steps.put(now + 1, () -> watch(left - 1)); }
    void fought() { check("Kessa fights on her own, with " + used, used.contains(Move.IAI) && used.size() >= 5); }
    void rewards() {
        w.clean(); w.at(0, 0); Zombielike(); ItemStack gun = new ItemStack(ModItems.PISTOL.get()); GunItem.load(gun, 12); Attachment.HIVE_LINK.fit(gun); p.getInventory().setSelectedSlot(0); p.getInventory().setItem(0, gun); check("a Hive Link makes any gun steer", Build.of(gun).steers() && !Attachment.HIVE_LINK.fits(Gun.SMART_RIFLE));
        ItemStack blade = new ItemStack(ModItems.STILL_BLADE.get()); double[] damage = {1}; blade.forEachModifier(EquipmentSlot.MAINHAND, (a, m) -> { if (a.is(Attributes.ATTACK_DAMAGE)) damage[0] += m.amount(); }); check("the Still Blade does 9 (" + damage[0] + ")", Math.abs(damage[0] - 9) < .01);
        boss = w.make(ModEntities.GRIST.get(), 0, 0, 3); boss.setNoAi(true); try { var m = Fighter.class.getDeclaredMethod("strike", ServerLevel.class, LivingEntity.class, float.class, double.class); m.setAccessible(true); p.setHealth(200); p.damageCooldownTime = 0; m.invoke(boss, level, p, 10F, 0D); float full = lost(); boss.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 80)); p.setHealth(200); p.damageCooldownTime = 0; m.invoke(boss, level, p, 10F, 0D); check("a jammed boss hits 40% softer (" + full + ", " + lost() + ")", Math.abs(lost() / full - .6) < .02); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } boss.discard();
    }
    Mob z; void Zombielike() { z = w.make(EntityTypes.HUSK, 2.2, 0, 14); z.setNoAi(true); z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100); z.setHealth(100); }
    void hive() { var g = Gunner.of(p); g.aim(p, true); g.fire(p, 0, 0); }
    void hiveHit() { check("a pistol round finds someone 9 degrees off (" + z.getHealth() + ")", z.getHealth() < 100); p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20); p.setHealth(20); }
}
