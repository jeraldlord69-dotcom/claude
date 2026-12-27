package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.item.AugmentItem;
import com.chromeneon.recipe.StationRecipe;
import com.chromeneon.registry.*;
import com.chromeneon.weapon.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.*;

/** 0.12.0: augments, the new implants, and a longer Sandevistan. */
class Stage9 {
    static final ImplantType S = ImplantType.SANDEVISTAN;
    final Stage8 e; final Stage7 w; final ServerPlayer p; final ServerLevel level; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now; boolean finished; Zombie z, y; float before; float mind; float slow;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    static boolean near(double a, double b) { return Math.abs(a - b) < 0.02; }
    Stage9(Stage8 last) {
        e = last; w = e.w; p = e.p; level = e.level; base = e.base; int t = 0;
        Object[][] plan = {{3, (Runnable) this::numbers}, {2, (Runnable) this::slotting}, {2, (Runnable) this::endless}, {301, (Runnable) this::stillOn}, {370, (Runnable) this::spent}, {2, (Runnable) this::firmware}, {2, (Runnable) this::edge}, {40, (Runnable) this::edged}, {2, (Runnable) this::deck}, {20, (Runnable) this::decked}, {2, (Runnable) this::camo}, {2, (Runnable) this::rage}, {325, (Runnable) this::raged},
            {2, (Runnable) this::frames}, {3, (Runnable) this::framed}, {2, (Runnable) this::bench}, {2, (Runnable) this::kept}, {2, (Runnable) this::luck}, {2, (Runnable) this::core}, {2, (Runnable) this::filters}, {2, (Runnable) this::pain}, {112, (Runnable) this::pained}, {2, (Runnable) this::range}, {2, (Runnable) this::crowd}, {2, (Runnable) this::bodies}, {3, (Runnable) this::bodied}, {2, (Runnable) this::reload}, {70, (Runnable) this::fire}, {12, (Runnable) this::shocked}, {4, (Runnable) () -> finished = true}};
        for (Object[] s : plan) steps.put(t += (int) s[0], (Runnable) s[1]);
    }
    float told = -1; void tick() { if (p.getHealth() != told) { System.out.println("[CNTEST] health " + told + " -> " + p.getHealth() + " used " + body().freeTime() + " by " + (p.getLastDamageSource() == null ? null : p.getLastDamageSource().getMsgId()) + " food " + p.getFoodData().getFoodLevel()); told = p.getHealth(); }  now++; w.tick(); if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("step " + now + " crashed: " + t, false); } }
    Cyberware body() { return Cyberware.of(p); }
    void start(ImplantType t, int tier) { e.start(t, tier); p.getFoodData().setFoodLevel(10); w.tough = false; w.frail = true; }
    boolean slot(ImplantType t, Augment a) {
        for (int i = 0; i < t.system.slots; i++) if (body().get(t.system, i).getItem() instanceof com.chromeneon.item.ImplantItem have && have.type == t) { p.getInventory().setItem(20, AugmentItem.of(a)); boolean ok = body().slotIn(p, t.system, i, Augment.in(body().get(t.system, i)).size(), 20); if (ok && !p.getInventory().getItem(20).isEmpty()) check("the augment was used up", false); p.getInventory().clearContent(); return ok; }
        return false;
    }
    void hit(LivingEntity who, float amount) { who.damageCooldownTime = 0; who.hurtServer(level, level.damageSources().playerAttack(p), amount); }
    double get(net.minecraft.core.Holder<Attribute> a) { return p.getAttributeValue(a); }

    void numbers() {
        check("a Sandevistan V lasts 13 seconds, a I 5", Stats.slowTime(Tier.NETHERITE) == 260 && Stats.slowTime(Tier.COPPER) == 100);
        int priced = 0, homes = 0; for (var a : Augment.values()) { if (a.priced) priced++; for (var t : ImplantType.values()) if (a.fits(t)) { homes++; break; } } check("10 augments with a price, 10 without, all fit somewhere", priced == 10 && Augment.values().length == 20 && homes == 20);
        var recipes = StationRecipe.forStation(level, com.chromeneon.block.TechBenchEntity.STATION); var made = new HashSet<Item>(); boolean vanilla = true;
        for (var r : recipes) { made.add(r.value().result().item().value()); for (var c : r.value().costs()) for (var i : c.ingredient().items().toList()) { var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i.value()); vanilla &= id.getNamespace().equals("minecraft") || i.value() instanceof com.chromeneon.item.ImplantItem; } }
        boolean all = true; for (var a : ModItems.AUGMENTS.values()) all &= made.contains(a.get()); for (var t : ImplantType.values()) if (!t.unique()) for (var i : ModItems.IMPLANTS.get(t)) all &= made.contains(i.get()); check("every augment and implant can be made (" + recipes.size() + " blueprints)", all); check("only from vanilla things", vanilla);
        for (var t : ImplantType.values()) if (!t.unique()) { boolean ok = true; for (int i = 1; i < 5; i++) ok &= Stats.strain(t, Tier.values()[i]) < Stats.strain(t, Tier.values()[i - 1]); if (!ok) check("strain of " + t, false); }
    }
    void slotting() {
        start(S, 5); int limit = body().limit(); check("an Endless Loop slots into a Sandevistan", slot(S, Augment.ENDLESS_LOOP) && body().endless()); check("but only once", !slot(S, Augment.ENDLESS_LOOP)); check("a Blood Edge doesn't fit there", !slot(S, Augment.BLOOD_EDGE)); check("tier V needs no Cracked Firmware", !slot(S, Augment.CRACKED_FIRMWARE));
        check("a Soft Lining gives 3 Humanity back", slot(S, Augment.SOFT_LINING) && body().limit() == limit + 3); check("three places at tier V", slot(S, Augment.LONG_COIL) && !slot(S, Augment.QUICK_RELAY)); check("a Long Coil adds 15% (" + body().slowTime() + ")", body().slowTime() == 299);
        check("goals are given", w.goal("augment") && w.goal("endless_loop")); check("taking one out gives it back", body().slotOut(p, S.system, 0, 1) && p.getInventory().contains(AugmentItem.of(Augment.SOFT_LINING)) && body().limit() == limit); body().slotOut(p, S.system, 0, 1);
        var copy = new Cyberware(); copy.read(body().write(level.registryAccess()), level.registryAccess()); check("augments are saved", copy.endless() && copy.tier(S) == Tier.NETHERITE);
        check("places by tier: 1 1 2 2 3", Augment.slots(Tier.COPPER) == 1 && Augment.slots(Tier.IRON) == 1 && Augment.slots(Tier.GOLD) == 2 && Augment.slots(Tier.DIAMOND) == 2 && Augment.slots(Tier.NETHERITE) == 3);
    }
    int food;
    void endless() { p.clearFire(); food = p.getFoodData().getFoodLevel(); p.getFoodData().setFoodLevel(12); p.getFoodData().setSaturation(0); body().refresh(p); p.setHealth(20); mind = body().humanity; body().use(p, Cyberware.Action.SANDEVISTAN); z = e.zombie(0, 5); }
    void stillOn() { check("it still runs after 15 seconds", TimeSlow.find(p) != null && TimeSlow.find(p).isRunning() && body().slowLeft > 0 && TimeSlow.speed(z) < 0.25F); check("free for 13 seconds, then half a heart a second (" + p.getHealth() + ", food was " + food + ", now " + p.getFoodData().getFoodLevel() + ")", near(p.getHealth(), 18)); check("the normal time costs Humanity as always (" + (mind - body().humanity) + ")", Math.abs(mind - body().humanity - Stats.slowCost(Tier.NETHERITE)) < 0.3); }
    void spent() { check("it switches off before it kills you (" + p.getHealth() + ")", p.isAlive() && near(p.getHealth(), 1) && body().slowLeft == 0 && TimeSlow.find(p) == null); check("then the usual wait (" + body().slowWait + ")", body().slowWait > 700 && body().slowWait <= 800); body().refresh(p); p.setHealth(20); body().use(p, Cyberware.Action.SANDEVISTAN); body().use(p, Cyberware.Action.SANDEVISTAN); check("a second press ends it", body().slowLeft == 0 && body().slowWait == 320); }
    void firmware() { start(ImplantType.KIROSHI, 2); int limit = body().limit(); check("Cracked Firmware: one tier better for 10 Humanity", slot(ImplantType.KIROSHI, Augment.CRACKED_FIRMWARE) && body().tier(ImplantType.KIROSHI) == Tier.GOLD && body().limit() == limit - 10); check("tier II has one place", !slot(ImplantType.KIROSHI, Augment.WIDE_LENS));
        start(ImplantType.KIROSHI, 5); check("a Wide Lens sees 5 blocks further", body().outlines() == 32 && slot(ImplantType.KIROSHI, Augment.WIDE_LENS) && body().outlines() == 37); }
    void edge() { start(ImplantType.GORILLA_ARMS, 5); check("Blood Edge and Fine Edge fit", slot(ImplantType.GORILLA_ARMS, Augment.BLOOD_EDGE) && slot(ImplantType.GORILLA_ARMS, Augment.FINE_EDGE)); z = e.zombie(0, 2); p.setHealth(20); }
    void edged() { check("Gorilla Arms hit 38% harder (" + get(Attributes.ATTACK_DAMAGE) + ")", near(get(Attributes.ATTACK_DAMAGE), 12 * 1.38)); before = p.getHealth(); p.attack(z); check("a full hit costs a quarter heart (" + (before - p.getHealth()) + ")", near(before - p.getHealth(), 0.5) && z.getHealth() < 186); }
    void deck() { start(ImplantType.CYBERDECK, 5); check("Hot Wire and Spare RAM fit", slot(ImplantType.CYBERDECK, Augment.HOT_WIRE) && slot(ImplantType.CYBERDECK, Augment.SPARE_RAM) && body().ramLimit() == 13); z = e.zombie(0, 7); body().ram = 13; body().hack = 0; p.setHealth(20); body().use(p, Cyberware.Action.SANDEVISTAN); check("a hack costs half a heart", near(p.getHealth(), 19)); body().ram = 0; }
    void decked() { check("RAM comes back twice as fast (" + body().ram + ")", Math.abs(body().ram - 1.04) < 0.08); }
    void camo() { start(ImplantType.OPTICAL_CAMO, 5); check("Overclock and Quick Relay fit", slot(ImplantType.OPTICAL_CAMO, Augment.OVERCLOCK) && slot(ImplantType.OPTICAL_CAMO, Augment.QUICK_RELAY)); p.setHealth(20); body().use(p, Cyberware.Action.CAMO); check("the wait is much shorter (" + body().waiting(ImplantType.OPTICAL_CAMO) + ")", Math.abs(body().waiting(ImplantType.OPTICAL_CAMO) - 300 - 800 * 0.6 * 0.88) < 2); check("and every use costs a heart", near(p.getHealth(), 18)); p.setHealth(1); body().refresh(p); body().use(p, Cyberware.Action.CAMO); check("which never kills", p.isAlive() && near(p.getHealth(), 1)); }
    void rage() { start(ImplantType.BERSERK, 5); check("Redline fits Berserk", slot(ImplantType.BERSERK, Augment.REDLINE)); body().use(p, Cyberware.Action.SANDEVISTAN); check("Berserk lasts 16 seconds (" + body().rageLeft + ")", body().rageLeft == 320); }
    void raged() { check("and leaves you weak and slow", body().rageLeft == 0 && p.hasEffect(MobEffects.WEAKNESS) && p.hasEffect(MobEffects.SLOWNESS)); p.removeAllEffects(); }
    void frames() { start(ImplantType.LYNX_PAWS, 5); boolean ok = slot(ImplantType.LYNX_PAWS, Augment.LIGHT_FRAME) && slot(ImplantType.LYNX_PAWS, Augment.LIGHT_STEP); ok &= e.fit(ImplantType.SUBDERMAL_ARMOR, 3) && slot(ImplantType.SUBDERMAL_ARMOR, Augment.HEAVY_PLATE) && slot(ImplantType.SUBDERMAL_ARMOR, Augment.BACKING_PLATE); ok &= e.fit(ImplantType.BLOOD_PUMP, 3) && slot(ImplantType.BLOOD_PUMP, Augment.BLOOD_DEBT) && slot(ImplantType.BLOOD_PUMP, Augment.WARM_BLOOD); check("frames, plates and blood augments fit", ok); }
    void framed() { check("speed: 14 + 4 - 8 = 10% more (" + get(Attributes.MOVEMENT_SPEED) + ")", Math.abs(get(Attributes.MOVEMENT_SPEED) - 0.11) < 0.0005); check("armour: 4 + 4 + 1 (" + get(Attributes.ARMOR) + ")", near(get(Attributes.ARMOR), 9)); check("health: 20 - 4 - 2 + 2 (" + p.getMaxHealth() + ")", near(p.getMaxHealth(), 16) && p.getHealth() <= 16); e.bare(); Cyberware.tickPlayer(p); check("all gone when they come out", near(p.getMaxHealth(), 20) && near(get(Attributes.ARMOR), 0) && Math.abs(get(Attributes.MOVEMENT_SPEED) - 0.1) < 0.0005); }
    void bench() {
        BlockPos at = base.offset(4, 0, -4); level.setBlockAndUpdate(at, ModBlocks.TECH_BENCH.get().defaultBlockState()); var bench = (com.chromeneon.block.TechBenchEntity) level.getBlockEntity(at); p.getInventory().clearContent();
        var old = new ItemStack(ModItems.IMPLANTS.get(ImplantType.KIROSHI).get(3).get()); Augment.put(old, List.of(Augment.CRACKED_FIRMWARE, Augment.WIDE_LENS)); p.getInventory().setItem(0, old); int slot = 1; StationRecipe recipe = null;
        for (var r : StationRecipe.forStation(level, com.chromeneon.block.TechBenchEntity.STATION)) if (r.value().result().item().value() == ModItems.IMPLANTS.get(ImplantType.KIROSHI).get(4).get()) recipe = r.value();
        for (var c : recipe.costs()) if (!c.ingredient().test(old)) p.getInventory().setItem(slot++, new ItemStack(c.ingredient().items().toList().getFirst(), c.count()));
        check("the bench takes the upgrade", bench.start(p, recipe)); check("it keeps the Wide Lens " + Augment.in(bench.making()), Augment.in(bench.making()).equals(List.of(Augment.WIDE_LENS))); check("and hands back the firmware it no longer needs", p.getInventory().countItem(ModItems.AUGMENTS.get(Augment.CRACKED_FIRMWARE).get()) == 1);
        level.destroyBlock(at, false); int found = 0; for (var i : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(3))) { if (i.getItem().getItem() instanceof com.chromeneon.item.ImplantItem) found = Augment.in(i.getItem()).size(); i.discard(); } check("a broken bench gives back the implant with one augment, not two (" + found + ")", found == 1);
    }
    void kept() { p.getInventory().clearContent(); var a = new ItemStack(ModItems.IMPLANTS.get(S).get(4).get()); Augment.put(a, List.of(Augment.ENDLESS_LOOP)); var b = ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), a).getOrThrow(); check("an implant in a chest remembers its augments", ItemStack.isSameItemSameComponents(a, ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), b).getOrThrow())); }

    void luck() { start(ImplantType.LIMBIC_SYSTEM, 5); z = e.zombie(0, 3); z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024); int lucky = 0; for (int i = 0; i < 1000; i++) { z.setHealth(1024); hit(z, 4); float d = 1024 - z.getHealth(); if (near(d, 8)) lucky++; else if (!near(d, 4)) check("odd damage " + d, false); } check("a Limbic System V: about 18% of hits do double (" + lucky + " of 1000)", lucky > 130 && lucky < 230); }
    void core() { start(ImplantType.MECHATRONIC_CORE, 5); z = e.zombie(0, 3); hit(z, 10); check("a Mechatronic Core does nothing to a zombie", near(z.getHealth(), 190)); var g = w.make(ModEntities.GANGER.get(), 3, 0, 3); g.setNoAi(true); g.getAttribute(Attributes.ARMOR).setBaseValue(0); g.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100); g.setHealth(100); hit(g, 10); check("but hits a ganger 35% harder (" + (100 - g.getHealth()) + ")", near(100 - g.getHealth(), 13.5)); }
    float take(net.minecraft.world.damagesource.DamageSource source, float amount) { p.setHealth(20); p.damageCooldownTime = 0; p.hurtServer(level, source, amount); p.clearFire(); return 20 - p.getHealth(); }
    void filters() { start(ImplantType.CATARESIST, 5); z = e.zombie(0, 3); var d = level.damageSources(); check("a Cataresist V filters 55% of fire, lightning and magic", near(take(d.lava(), 10), 4.5) && near(take(d.lightningBolt(), 10), 4.5) && near(take(d.magic(), 10), 4.5)); check("but no punches", near(take(d.mobAttack(z), 10), 10)); }
    void pain() { start(ImplantType.PAINDUCER, 5); z = e.zombie(0, 3); float now = take(level.damageSources().mobAttack(z), 10); check("a Painducer V: 6 of 10 now (" + now + ")", near(now, 6)); }
    void pained() { check("and the other 4 within 5 seconds (" + p.getHealth() + ")", near(p.getHealth(), 10)); }
    void range() { start(ImplantType.RANGEGUARD, 5); z = e.zombie(0, 20); y = e.zombie(0, 4); var d = level.damageSources(); check("a Rangeguard V: 34% less from far away", near(take(d.mobProjectile(z, z), 10), 6.6)); check("nothing up close", near(take(d.mobProjectile(y, y), 10), 10)); }
    void crowd() { start(ImplantType.PROXISHIELD, 5); z = e.zombie(0, 3); var d = level.damageSources(); check("a Proxishield V: 5% less for one enemy", near(take(d.mobAttack(z), 10), 9.5)); for (int i = 0; i < 5; i++) e.zombie(i - 2, 2); check("20% at most", near(take(d.mobAttack(z), 10), 8)); }
    void bodies() { w.clean(); start(ImplantType.SPRING_JOINTS, 5); boolean ok = e.fit(ImplantType.SYNTHETIC_LUNGS, 5) && e.fit(ImplantType.TYROSINE_INJECTOR, 5) && e.fit(ImplantType.LIGAMENT_SYSTEM, 5); check("joints, lungs, injector and ligaments fit together", ok); }
    void bodied() { check("Spring Joints stop 75% of knockback and 65% of falls", near(get(Attributes.KNOCKBACK_RESISTANCE), 0.75) && near(get(Attributes.FALL_DAMAGE_MULTIPLIER), 0.35)); check("Synthetic Lungs give air", near(get(Attributes.OXYGEN_BONUS), 9)); check("a Tyrosine Injector digs 30% faster", near(get(Attributes.BLOCK_BREAK_SPEED), 1.3)); check("a Ligament System runs 16% faster and climbs a block", Math.abs(get(Attributes.MOVEMENT_SPEED) - 0.116) < 0.0005 && get(Attributes.STEP_HEIGHT) >= 1.05); }
    void reload() { start(ImplantType.MICROGENERATOR, 5); p.getInventory().setSelectedSlot(0); var gun = new ItemStack(ModItems.PISTOL.get()); GunItem.load(gun, 0); p.getInventory().setItem(0, gun); p.getInventory().setItem(5, new ItemStack(ModItems.PISTOL_ROUNDS.get(), 64)); Cyberware.tickPlayer(p); Gunner.of(p).reload(p); }
    void fire() { z = e.zombie(0, 6); y = e.zombie(1.5, 6); p.setYRot(0); p.setXRot(4); check("the pistol is loaded", GunItem.loaded(p.getMainHandItem()) > 0); Gunner.of(p).fire(p, 0, 4); }
    void shocked() { check("the first round shocks its target and the one beside it (" + (200 - z.getHealth()) + ", " + (200 - y.getHealth()) + ")", 200 - z.getHealth() > 10 && 200 - y.getHealth() >= 7 && 200 - y.getHealth() <= 9); before = y.getHealth(); w.clean(); e.bare(); }
}
