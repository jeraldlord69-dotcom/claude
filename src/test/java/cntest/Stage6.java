package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.entity.*;
import com.chromeneon.registry.*;
import com.chromeneon.weapon.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The implants of 0.8.0, and the damage counter. */
class Stage6 {
    final Stage5 w; final ServerLevel level; final ServerPlayer a, b; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now; boolean finished; Mob target, side, back; float health; int count; double speed;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    static boolean near(double x, double y) { return Math.abs(x - y) < 0.06; }

    Stage6(Stage5 before) {
        w = before; a = w.a; b = w.b; level = w.level; base = w.base; w.steps.clear(); bare(a); bare(b); level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true); for (int z = 0; z < 20; z++) level.setBlockAndUpdate(base.offset(2, 1, z), Blocks.AIR.defaultBlockState()); // stage 5 left a wall
        int[] t = {0}; for (Object[] s : new Object[][] {{2, (Runnable) this::everything}, {2, (Runnable) this::bodyStart}, {3, (Runnable) this::bodyNow}, {2, (Runnable) this::bodyOff},
            {8, (Runnable) this::rage}, {2, (Runnable) this::rageHits}, {2, (Runnable) this::rageKill}, {4, (Runnable) this::rageOff}, {2, (Runnable) this::rageLong}, {204, (Runnable) this::rageOver},
            {2, (Runnable) this::pump}, {30, (Runnable) this::pumpHalf}, {40, (Runnable) this::pumped}, {2, (Runnable) this::kill}, {2, (Runnable) this::killed}, {2, (Runnable) this::detox}, {4, (Runnable) this::detoxed}, {10, (Runnable) this::again},
            {2, (Runnable) this::dodge}, {8, (Runnable) this::dodging}, {30, (Runnable) this::dodged}, {170, (Runnable) this::fight}, {3, (Runnable) this::rush}, {165, (Runnable) this::calm},
            {2, (Runnable) this::camo}, {5, (Runnable) this::hidden}, {4, (Runnable) this::seen}, {2, (Runnable) this::shock}, {4, (Runnable) this::shocked}, {2, (Runnable) this::wall}, {14, (Runnable) this::ricochet}, {8, (Runnable) this::ricocheted}, {2, (Runnable) this::pellets}, {34, (Runnable) this::pelleted},
            {2, (Runnable) this::link}, {30, (Runnable) this::linked}, {2, (Runnable) this::wire}, {30, (Runnable) this::sweep}, {4, (Runnable) this::ankles}, {4, (Runnable) this::high}, {2, (Runnable) this::slowHits}, {12, (Runnable) this::slowAgain}, {2, (Runnable) this::saved}, {2, (Runnable) this::many}, {2, (Runnable) () -> bare(a)}, {4, (Runnable) this::heart}, {3, (Runnable) this::beating}, {60, (Runnable) this::onlyOnce}, {3, (Runnable) () -> finished = true}})
            steps.put(t[0] += (int) s[0], (Runnable) s[1]);
    }
    void tick() { now++; w.now = -1; w.tick(); if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("step " + now + " crashed: " + t, false); } }
    static Cyberware body(ServerPlayer p) { return Cyberware.of(p); }
    void bare(ServerPlayer p) { for (var s : BodySystem.values()) for (int i = 0; i < s.slots; i++) body(p).remove(p, s, i); body(p).refresh(p); p.removeAllEffects(); p.getInventory().clearContent(); p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0; p.getFoodData().setFoodLevel(17); p.getFoodData().setSaturation(0); }
    /** Fits it in the first slot that takes it, with nothing else in the way. */
    boolean fit(ServerPlayer p, ImplantType t, int tier) { bare(p); return add(p, t, tier); }
    boolean add(ServerPlayer p, ImplantType t, int tier) {
        p.getInventory().setItem(20, new ItemStack(Stage3.implant(t, tier))); boolean ok = false; for (int i = 0; i < t.system.slots && !ok; i++) ok = body(p).get(t.system, i).isEmpty() && body(p).fit(p, t.system, i, 20);
        p.getInventory().setItem(20, ItemStack.EMPTY); p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0; body(p).humanity = body(p).limit(); return ok;
    }
    double value(net.minecraft.core.Holder<Attribute> x) { return Math.round(a.getAttributeValue(x) * 1000) / 1000.0; }
    void hurt(ServerPlayer p, LivingEntity by, float damage) { p.damageCooldownTime = 0; p.hurtServer(level, level.damageSources().mobAttack(by), damage); }
    int bursts(Burst.Kind k) { return (int) level.getEntitiesOfClass(Burst.class, a.getBoundingBox().inflate(14)).stream().filter(x -> x.kind() == k).count(); }
    boolean goal(String n) { var g = level.getServer().getAdvancements().get(com.chromeneon.ChromeNeon.id("main/" + n)); return g != null && a.getAdvancements().getOrStartProgress(g).isDone(); }
    void slay(Mob m) { m.damageCooldownTime = 0; m.hurtServer(level, level.damageSources().playerAttack(a), 10000); }

    void everything() {
        List<String> wrong = new ArrayList<>(); w.clear(); w.put(a, 0, 0, 0, 0); w.put(b, 3, -3, 0, 0);
        for (var t : ImplantType.values()) if (!t.unique()) for (int tier = 1; tier <= 5; tier++) {
            var r = level.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.chromeneon.ChromeNeon.id("tech_bench/" + t.id() + "_" + tier)));
            if (r.isEmpty()) wrong.add("no recipe " + t.id() + tier); else if (tier > 1) { final int below = tier - 1; if (((com.chromeneon.recipe.StationRecipe) r.get().value()).costs().stream().noneMatch(c -> c.ingredient().items().anyMatch(i -> i.value() == Stage3.implant(t, below)))) wrong.add("no upgrade " + t.id() + tier); }
            if (tier > 1 && Stats.strain(t, Tier.values()[tier - 1]) > Stats.strain(t, Tier.values()[tier - 2])) wrong.add("strain grows " + t.id() + tier);
            if (!fit(a, t, tier) || body(a).tier(t) != Tier.values()[tier - 1]) wrong.add("doesn't fit " + t.id() + tier);
        }
        check("all " + ImplantType.values().length + " implants fit, and each tier is made from the one before " + wrong, wrong.isEmpty());
        boolean full = true; bare(a); for (var t : List.of(ImplantType.SECOND_HEART, ImplantType.BLOOD_PUMP, ImplantType.HEAL_ON_KILL)) full &= add(a, t, 5); check("three different ones fit in the heart", full); a.getInventory().setItem(20, new ItemStack(Stage3.implant(ImplantType.BLOOD_PUMP, 1))); check("but not the same one twice", !body(a).fits(BodySystem.HEART, 0, a.getInventory().getItem(20)));
        check("goals for the first of each", goal("berserk") && goal("monowire") && goal("optical_camo") && !goal("second_heart"));
    }

    void bodyStart() { bare(a); for (var t : List.of(ImplantType.TITANIUM_BONES, ImplantType.DENSE_MARROW, ImplantType.SUBDERMAL_ARMOR)) add(a, t, 5); }
    void bodyNow() { check("Titanium Bones: 5 more hearts (" + value(Attributes.MAX_HEALTH) + ")", value(Attributes.MAX_HEALTH) == 30); check("Subdermal Armor: 8 armour, 3 toughness", value(Attributes.ARMOR) == 8 && value(Attributes.ARMOR_TOUGHNESS) == 3); check("Dense Marrow: 30% harder hits (" + value(Attributes.ATTACK_DAMAGE) + ")", near(value(Attributes.ATTACK_DAMAGE), 1.3)); a.setHealth(30); }
    void bodyOff() { bare(a); steps.put(now + 3, () -> check("taking them out puts everything back (" + a.getHealth() + ")", value(Attributes.MAX_HEALTH) == 20 && a.getHealth() <= 20 && value(Attributes.ARMOR) == 0 && value(Attributes.ATTACK_DAMAGE) == 1)); }

    void rage() { check("Berserk goes where a Sandevistan goes", fit(a, ImplantType.BERSERK, 5) && ImplantType.BERSERK.system == ImplantType.SANDEVISTAN.system); target = w.mob(EntityTypes.HUSK, 0, 2); body(a).use(a, Cyberware.Action.SANDEVISTAN); check("the Sandevistan key starts it, and others see it", body(a).rageLeft == 200 && Look.of(body(a)).raging() && bursts(Burst.Kind.RAGE) == 1); }
    void rageHits() { check("raging: 40% harder hits (" + value(Attributes.ATTACK_DAMAGE) + ")", near(value(Attributes.ATTACK_DAMAGE), 1.4)); a.setHealth(20); hurt(a, target, 10); check("and 40% less damage (" + a.getHealth() + ")", near(a.getHealth(), 14)); }
    void rageKill() { a.setHealth(5); slay(target); check("a kill while raging heals 6 (" + a.getHealth() + ")", near(a.getHealth(), 11)); }
    void rageOff() { body(a).use(a, Cyberware.Action.SANDEVISTAN); check("pressing it again stops it, with a shorter wait (" + body(a).slowWait + ")", body(a).rageLeft == 0 && body(a).slowWait == 320 && !Look.of(body(a)).raging()); body(a).use(a, Cyberware.Action.SANDEVISTAN); check("it has to rest first", body(a).rageLeft == 0); }
    void rageLong() { check("calm again: normal hits", value(Attributes.ATTACK_DAMAGE) == 1); body(a).refresh(a); body(a).use(a, Cyberware.Action.SANDEVISTAN); health = body(a).humanity; }
    void rageOver() { check("it ends by itself after 10 seconds and rests for 40 (" + body(a).rageLeft + ", " + body(a).slowWait + ")", body(a).rageLeft == 0 && body(a).slowWait > 780 && body(a).slowWait <= 800); check("a full rage costs 4 Humanity (" + (health - body(a).humanity) + ")", Math.abs(health - body(a).humanity - 4) < 0.7); }

    void pump() { fit(a, ImplantType.BLOOD_PUMP, 5); body(a).use(a, Cyberware.Action.PUMP); check("a Blood Pump does nothing when you are healthy", body(a).waiting(ImplantType.BLOOD_PUMP) == 0); a.setHealth(2); body(a).use(a, Cyberware.Action.PUMP); check("it starts and then rests 36 seconds", body(a).waiting(ImplantType.BLOOD_PUMP) == 720 && body(a).left(ImplantType.BLOOD_PUMP) == 60); }
    void pumpHalf() { check("it heals bit by bit (" + a.getHealth() + ")", a.getHealth() > 8 && a.getHealth() < 12); }
    void pumped() { check("16 health in 3 seconds (" + a.getHealth() + ")", a.getHealth() >= 17.5 && a.getHealth() <= 18.6); a.setHealth(5); body(a).use(a, Cyberware.Action.PUMP); check("no second go while it rests", body(a).left(ImplantType.BLOOD_PUMP) == 0); }
    void kill() { add(a, ImplantType.HEAL_ON_KILL, 5); add(a, ImplantType.NEWTON_MODULE, 5); a.setHealth(5); count = body(a).waiting(ImplantType.BLOOD_PUMP); target = w.mob(EntityTypes.HUSK, 0, 2); slay(target); }
    void killed() { check("a kill heals 4 (" + a.getHealth() + ")", near(a.getHealth(), 9)); int less = count - body(a).waiting(ImplantType.BLOOD_PUMP); check("a Newton Module takes 7 seconds off (" + less + " ticks)", less >= 140 && less <= 143); w.clear(); }
    void detox() { fit(a, ImplantType.DETOXIFIER, 5); a.setHealth(20); for (var e : List.of(MobEffects.POISON, MobEffects.WITHER)) a.addEffect(new MobEffectInstance(e, 200)); a.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 1000)); a.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1000)); }
    void detoxed() { check("a Detoxifier stops poison and wither", !a.hasEffect(MobEffects.POISON) && !a.hasEffect(MobEffects.WITHER)); int s = a.getEffect(MobEffects.SLOWNESS).getDuration(); check("slowness gets 85% shorter (" + s + " of 1000)", s > 140 && s <= 150); check("good effects stay", a.getEffect(MobEffects.STRENGTH).getDuration() > 990); }
    void again() { int s = a.getEffect(MobEffects.SLOWNESS).getDuration(); check("and is only shortened once (" + s + ")", s > 130); a.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 1000)); steps.put(now + 1, () -> { int n = a.getEffect(MobEffects.SLOWNESS).getDuration(); check("a new dose gets shorter too (" + n + ")", n > 200 && n < 320); a.removeAllEffects(); }); }

    void dodge() { fit(a, ImplantType.KERENZIKOV, 5); w.put(b, 2, 0, 0, 0); body(a).use(a, Cyberware.Action.DODGE); var f = TimeSlow.find(a); check("a dodge slows time for 1.4 seconds", f != null && f.kind() == TimeField.KERENZIKOV && f.ticksLeft() >= 27 && body(a).waiting(ImplantType.KERENZIKOV) == 80); body(a).use(a, Cyberware.Action.DODGE); }
    void dodging() { check("someone next to you is slowed to 25% (" + TimeSlow.speed(b) + ")", near(TimeSlow.speed(b), 0.25) && TimeSlow.speed(a) == 1); }
    void dodged() { check("and then it is over", TimeSlow.find(a) == null && TimeSlow.speed(b) == 1); w.put(b, 3, -3, 0, 0); }
    void fight() { fit(a, ImplantType.ADRENO_TRIGGER, 5); target = w.mob(EntityTypes.HUSK, 0, 2); steps.put(now + 1, () -> { speed = value(Attributes.MOVEMENT_SPEED); hurt(a, target, 1); }); }
    void rush() { check("a fight makes you 30% faster (" + speed + " to " + value(Attributes.MOVEMENT_SPEED) + ")", near(value(Attributes.MOVEMENT_SPEED) / speed, 1.3)); }
    void calm() { check("for 8 seconds", value(Attributes.MOVEMENT_SPEED) == speed); w.clear(); }

    void camo() {
        fit(a, ImplantType.OPTICAL_CAMO, 5); target = w.mob(EntityTypes.HUSK, 0, 6); target.setTarget(a); check("the enemy is after you", target.getTarget() == a); body(a).use(a, Cyberware.Action.CAMO); check("Optical Camo makes it lose you", target.getTarget() == null && Look.of(body(a)).hidden());
        target.setTarget(a); check("and it can't pick you again", target.getTarget() == null); check("nobody can see you, except from very close (" + a.getVisibilityPercent(level, target) + ")", a.getVisibilityPercent(level, target) < 0.01);
    }
    void hidden() { check("still hidden", body(a).quiet.hidden()); check("smart rounds can't find you either", SmartAim.find(b, 0, 0, true, null) != a); target.damageCooldownTime = 0; target.hurtServer(level, level.damageSources().playerAttack(a), 1); }
    void seen() { check("an attack gives you away, and it rests for 40 seconds (" + body(a).waiting(ImplantType.OPTICAL_CAMO) + ")", !body(a).quiet.hidden() && body(a).waiting(ImplantType.OPTICAL_CAMO) > 790 && body(a).waiting(ImplantType.OPTICAL_CAMO) <= 800); target.setTarget(a); check("enemies can see you again", target.getTarget() == a); w.clear(); }

    void shock() {
        fit(a, ImplantType.SHOCK_N_AWE, 5); target = w.mob(EntityTypes.HUSK, 0, 3); side = w.mob(EntityTypes.HUSK, 0, 9); count = 0; int tries = 400;
        for (int i = 0; i < tries; i++) { a.setHealth(20); body(a).waits.clear(); target.damageCooldownTime = 0; target.setHealth(100); hurt(a, target, 1); if (target.getHealth() < 100) { count++; health = 100 - target.getHealth(); } }
        check("Shock-n-Awe answers 40% of the hits (" + count * 100 / tries + "%)", count > 120 && count < 200);
    }
    void shocked() { check("for 6 damage (" + health + "), and slows them", near(health, 6) && target.hasEffect(MobEffects.SLOWNESS)); check("but not far away", side.getHealth() == 100 && b.getHealth() > 0); w.clear(); }

    void wall() { fit(a, ImplantType.BALLISTIC_COPROCESSOR, 5); for (int z = 0; z < 20; z++) for (int y = 0; y < 3; y++) level.setBlockAndUpdate(base.offset(3, y, z), Blocks.STONE.defaultBlockState()); w.hold(a, w.gun(Gun.PISTOL, 12)); target = w.mob(EntityTypes.HUSK, -2, 9); }
    void ricochet() { Gunner.of(a).aim(a, true); Gunner.of(a).fire(a, -45, 0); }
    void ricocheted() { float did = 100 - target.getHealth(); check("a round bounces off a wall at 45 degrees into an enemy, for 60% more (" + did + ")", near(did, 8) || near(did, 12)); w.hold(a, ItemStack.EMPTY); target.setHealth(100); target.damageCooldownTime = 0; }
    void pellets() { w.hold(a, w.gun(Gun.SHOTGUN, 5)); w.put(a, 0, 0, -45, 0); steps.put(now + 20, () -> { Gunner.of(a).aim(a, true); Gunner.of(a).fire(a, -45, 0); }); }
    void pelleted() { steps.put(now + 1, () -> { check("shotgun pellets bounce too (" + (100 - target.getHealth()) + ")", target.getHealth() < 98); for (int z = 0; z < 20; z++) for (int y = 0; y < 3; y++) level.setBlockAndUpdate(base.offset(3, y, z), Blocks.AIR.defaultBlockState()); }); }
    void link() {
        w.clear(); fit(a, ImplantType.SMART_LINK, 5); w.put(a, 0, 0, 0, 0); w.hold(a, w.gun(Gun.SMART_RIFLE, 24)); double turn = Math.toRadians(Gun.SMART_CONE + 7); target = w.mob(EntityTypes.HUSK, Math.sin(turn) * 10, Math.cos(turn) * 10); target.setNoGravity(true);
        check("a Smart Link finds targets further from your crosshair", SmartAim.find(a, 0, 0, false, null) == null && SmartAim.find(a, 0, 0, false, Tier.NETHERITE) == target);
        side = w.mob(EntityTypes.HUSK, 0, Gun.SMART_RANGE + 10); side.setNoGravity(true); target.discard(); check("and further away", SmartAim.find(a, 0, 0, false, null) == null && SmartAim.find(a, 0, 0, false, Tier.NETHERITE) == side); side.discard(); target = w.mob(EntityTypes.HUSK, 0, 10);
        steps.put(now + 14, () -> { Gunner.of(a).aim(a, false); Gunner.of(a).fire(a, 0, 0); });
    }
    void linked() { check("smart rounds do 30% more (" + (100 - target.getHealth()) + ")", near(100 - target.getHealth(), Gun.SMART_RIFLE.damage * 1.3)); w.clear(); }

    void wire() { fit(a, ImplantType.MONOWIRE, 5); w.hold(a, ItemStack.EMPTY); target = w.mob(EntityTypes.HUSK, 0, 5.5); side = w.mob(EntityTypes.HUSK, 3, 3); back = w.mob(EntityTypes.HUSK, 0, -3); }
    void sweep() {
        check("Monowire: 8 damage, 1.4 a second, reaches 6.5 blocks (" + value(Attributes.ATTACK_DAMAGE) + ", " + value(Attributes.ATTACK_SPEED) + ", " + value(Attributes.ENTITY_INTERACTION_RANGE) + ")", value(Attributes.ATTACK_DAMAGE) == 8 && near(value(Attributes.ATTACK_SPEED), 1.4) && value(Attributes.ENTITY_INTERACTION_RANGE) == 6.5);
        health = b.getHealth(); a.attack(target); check("it hits for 8 (" + target.getHealth() + ")", near(target.getHealth(), 92)); check("and everyone else in front for 5.6 (" + side.getHealth() + ")", near(side.getHealth(), 94.4)); check("but nobody behind you", back.getHealth() == 100); w.clear();
    }

    void ankles() { check("Fortified Ankles go in the legs", fit(a, ImplantType.FORTIFIED_ANKLES, 5)); }
    void high() { check("safe falls get 9 blocks longer", value(Attributes.SAFE_FALL_DISTANCE) == 12); body(a).use(a, Cyberware.Action.HIGH_JUMP); check("everyone sees the jump", bursts(Burst.Kind.JUMP) == 1); check("it goes about 7 blocks up (" + Stats.leapHeight(Tier.NETHERITE) + ")", Stats.leapHeight(Tier.NETHERITE) > 5.5 && Stats.leapHeight(Tier.NETHERITE) < 8); check("tier 1 already clears 2 blocks (" + Stats.leapHeight(Tier.COPPER) + ")", Stats.leapHeight(Tier.COPPER) > 2.3); }
    void slowHits() { fit(a, ImplantType.SANDEVISTAN, 5); target = w.mob(EntityTypes.HUSK, 0, 2); body(a).use(a, Cyberware.Action.SANDEVISTAN); steps.put(now + 1, () -> target.hurtServer(level, level.damageSources().playerAttack(a), 5)); }
    void slowAgain() { check("the slowed enemy took the first hit", target.getHealth() == 95 && TimeSlow.speed(target) < 0.25); target.hurtServer(level, level.damageSources().playerAttack(a), 5); check("half a second later it can be hit again, slowed or not (" + target.getHealth() + ")", target.getHealth() == 90); w.clear(); }
    void saved() {
        fit(a, ImplantType.BLOOD_PUMP, 5); add(a, ImplantType.BERSERK, 3); a.setHealth(5); body(a).use(a, Cyberware.Action.PUMP); body(a).use(a, Cyberware.Action.SANDEVISTAN); var copy = new Cyberware(); copy.read(body(a).write(level.registryAccess()), level.registryAccess());
        check("rests and running implants are saved with you", copy.waiting(ImplantType.BLOOD_PUMP) == 720 && copy.left(ImplantType.BLOOD_PUMP) == 60 && copy.rageLeft == 140 && copy.tier(ImplantType.BERSERK) == Tier.values()[2]);
    }
    void many() { bare(a); int n = 0; for (var t : List.of(ImplantType.DETOXIFIER, ImplantType.HEAL_ON_KILL, ImplantType.ADRENO_TRIGGER, ImplantType.TITANIUM_BONES, ImplantType.DENSE_MARROW, ImplantType.KIROSHI, ImplantType.SMART_LINK, ImplantType.NEWTON_MODULE)) { check("goal for eight implants not yet given", !goal("full_body")); if (add(a, t, 5)) n++; } check("eight tier 5 implants fit, and give the goal (limit " + body(a).limit() + ")", n == 8 && goal("full_body")); }

    void heart() { fit(a, ImplantType.SECOND_HEART, 5); a.addEffect(new MobEffectInstance(MobEffects.POISON, 400)); target = w.mob(EntityTypes.HUSK, 0, 2); hurt(a, target, 500); }
    void beating() { check("a Second Heart brings you back with 75% health (" + a.getHealth() + ")", a.isAlive() && near(a.getHealth(), 15) && !a.hasEffect(MobEffects.POISON)); check("others see it", bursts(Burst.Kind.REVIVE) == 1); check("Not Today is given", goal("second_heart")); check("and it rests for 4 minutes", body(a).waiting(ImplantType.SECOND_HEART) > 4780); hurt(a, target, 500); check("nothing can hurt you right after (" + a.getHealth() + ")", near(a.getHealth(), 15)); }
    void onlyOnce() { a.removeAllEffects(); hurt(a, target, 500); check("only once", a.isDeadOrDying()); w.clear(); }
}
