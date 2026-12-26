package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.entity.*;
import com.chromeneon.mob.*;
import com.chromeneon.mob.Fighter.Move;
import com.chromeneon.registry.*;
import com.chromeneon.weapon.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

/** 0.11.0: the new implants, random cyberpsychos, and Magnus Kiln. Uses the platform of stage 7. */
class Stage8 {
    @SuppressWarnings("unchecked") static final EntityType<Zombie> ZOMBIE = (EntityType<Zombie>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.parse("minecraft:zombie"));
    final Stage7 w; final ServerPlayer p; final ServerLevel level; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now; boolean finished; Zombie z, y; Cyberpsycho boss; Kiln kiln; float before; int count; final EnumSet<Move> seen = EnumSet.noneOf(Move.class); boolean turned, blazed;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    Stage8(Stage7 before) {
        w = before; p = w.p; level = w.level; base = w.base; w.steps.clear(); w.finished = false; int t = 0; w.level.getServer().getCommands().performPrefixedCommand(w.level.getServer().createCommandSourceStack(), "gamerule minecraft:spawn_mobs false");
        Object[][] plan = {{3, (Runnable) this::quiet}, {3, (Runnable) this::deck}, {60, (Runnable) this::burned}, {2, (Runnable) this::shorted}, {2, (Runnable) this::optics}, {20, (Runnable) this::blind}, {2, (Runnable) this::plague}, {45, (Runnable) this::spread}, {2, (Runnable) this::madness}, {60, (Runnable) this::mad}, {2, (Runnable) this::rocket}, {40, (Runnable) this::rocketed},
            {2, (Runnable) this::ice}, {4, (Runnable) this::iced}, {2, (Runnable) this::plating}, {2, (Runnable) this::monitor}, {4, (Runnable) this::monitored}, {2, (Runnable) this::reflex}, {6, (Runnable) this::reflexed}, {2, (Runnable) this::frame}, {4, (Runnable) this::framed}, {4, (Runnable) this::furnace}, {2, (Runnable) this::luck},
            {2, (Runnable) this::kits}, {2, (Runnable) () -> fight(ImplantType.GORILLA_ARMS, ImplantType.BERSERK)}, {300, (Runnable) () -> fought("fists and rage")}, {2, (Runnable) () -> fight(ImplantType.MONOWIRE, ImplantType.CYBERDECK, ImplantType.PROJECTILE_LAUNCHER)}, {300, (Runnable) () -> fought("a wire, a deck and rockets")}, {2, (Runnable) () -> fight(ImplantType.MANTIS_BLADES, ImplantType.SANDEVISTAN, ImplantType.OPTICAL_CAMO, ImplantType.KERENZIKOV)}, {300, (Runnable) () -> fought("blades and a Sandevistan")},
            {2, (Runnable) this::heart}, {2, (Runnable) this::kiln}, {340, (Runnable) this::kilned}, {2, (Runnable) this::parts}, {4, (Runnable) () -> finished = true}};
        for (Object[] s : plan) steps.put(t += (int) s[0], (Runnable) s[1]);
    }
    void tick() {
        now++; w.tick(); for (Fighter f : w.fighters()) { seen.add(f.move()); if (f instanceof Cyberpsycho c && c.raging()) turned = true; if (f.isInvisible()) blazed = true; }
        if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("step " + now + " crashed: " + t, false); }
    }
    Cyberware body() { return Cyberware.of(p); }
    void bare() { var b = body(); for (var s : BodySystem.values()) for (int i = 0; i < s.slots; i++) if (!b.get(s, i).isEmpty()) b.remove(p, s, i); p.getInventory().clearContent(); p.setHealth(p.getMaxHealth()); }
    boolean fit(ImplantType t, int tier) { p.getInventory().setItem(20, new ItemStack(ModItems.IMPLANTS.get(t).get(tier - 1).get())); var b = body(); boolean ok = false; for (int i = 0; i < t.system.slots && !ok; i++) if (b.get(t.system, i).isEmpty()) ok = b.fit(p, t.system, i, 20); p.getInventory().clearContent(); b.refresh(p); p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0; return ok; }
    /** Puts just this one into the deck. */
    void load(Hack... hacks) { Hack.put(body().fitted(ImplantType.CYBERDECK), List.of(hacks)); body().hack = 0; body().ram = body().ramLimit(); }
    void start(ImplantType t, int tier) { w.clean(); w.at(0, 0); bare(); check(t.id() + " fits", fit(t, tier)); }
    Zombie zombie(double x, double zz) { Zombie m = w.make(ZOMBIE, x, 0, zz); m.setNoAi(true); m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); m.setHealth(200); m.getAttribute(Attributes.ARMOR).setBaseValue(0); return m; }
    void hurt(float amount) { p.damageCooldownTime = 0; p.hurtServer(level, level.damageSources().mobAttack(z), amount); }

    void quiet() {
        start(ImplantType.PAIN_EDITOR, 5); p.removeAllEffects(); z = zombie(0, 3); p.setHealth(20); hurt(10); check("a Pain Editor V stops 13% (" + (20 - p.getHealth()) + ")", Math.abs(20 - p.getHealth() - 8.7) < 0.05);
        start(ImplantType.SCAR_COALESCER, 5); z = zombie(0, 3); p.setHealth(20); hurt(4); float full = 20 - p.getHealth(); p.setHealth(5); hurt(4); float low = 5 - p.getHealth(); check("a Scar Coalescer helps more when you are hurt (" + full + ", " + low + ")", full > 3.99 && low < 3.1 && low > 2.9);
        start(ImplantType.MICROROTORS, 5); w.steps.put(w.now + 1, () -> {}); Cyberware.tickPlayer(p); check("Microrotors V: 20% faster", Math.abs(p.getAttributeValue(Attributes.ATTACK_SPEED) - 4.8) < 0.01);
        start(ImplantType.LYNX_PAWS, 5); z = zombie(0, 6); double seen = p.getVisibilityPercent(level, z); bare(); check("Lynx Paws V: seen from a quarter of the distance (" + seen + ")", Math.abs(seen - 0.25) < 0.02);
        start(ImplantType.NEOFIBER, 5); z = zombie(0, 3); int missed = 0; for (int i = 0; i < 600; i++) { p.setHealth(20); hurt(1); if (p.getHealth() == 20) missed++; } check("Neofiber V avoids about 14% (" + missed / 6 + "%)", missed > 50 && missed < 125);
        start(ImplantType.SHOCK_ABSORBER, 5); check("a Shock Absorber V leaves 20% of the recoil", Stats.recoilLeft(body().tier(ImplantType.SHOCK_ABSORBER)) == 0.2F);
    }
    void deck() { start(ImplantType.CYBERDECK, 1); z = zombie(0, 8); check("a Cyberdeck has 6 RAM", body().ramLimit() == 6 && body().ram == 6); check("a new deck comes with two hacks " + body().hacks(), body().hacks().equals(List.of(Hack.OVERHEAT, Hack.SHORT_CIRCUIT))); body().hack = 0; body().use(p, Cyberware.Action.SANDEVISTAN); check("a hack costs RAM (" + body().ram + ")", body().ram >= 3 && body().ram < 3.2); }
    void burned() { check("Overheat burns (" + z.getHealth() + ")", z.getHealth() < 197 && z.isOnFire()); }
    void shorted() { start(ImplantType.CYBERDECK, 5); z = zombie(0, 8); body().hack = 1; body().use(p, Cyberware.Action.SANDEVISTAN); check("Short Circuit V does 13.2 (" + (200 - z.getHealth()) + ") and stuns", Math.abs(200 - z.getHealth() - 13.2) < 0.1 && z.hasEffect(MobEffects.SLOWNESS)); p.absSnapTo(w.spot.x, w.spot.y, w.spot.z, 180, 0); float ram = body().ram; body().use(p, Cyberware.Action.SANDEVISTAN); check("nobody there: no RAM spent", body().ram == ram); }
    void optics() { start(ImplantType.CYBERDECK, 3); z = w.make(ZOMBIE, 0, 0, 12); z.setTarget(p); load(Hack.REBOOT_OPTICS); body().use(p, Cyberware.Action.SANDEVISTAN); }
    void blind() { check("Reboot Optics: it can't find you", z.getTarget() == null && Deck.blinded(z)); }
    void plague() { start(ImplantType.CYBERDECK, 5); z = zombie(0, 8); y = zombie(2, 10); load(Hack.CONTAGION); body().use(p, Cyberware.Action.SANDEVISTAN); }
    void spread() { check("Contagion jumps to the next one (" + z.getHealth() + ", " + y.getHealth() + ")", z.getHealth() < 199 && y.getHealth() < 199); }
    void madness() { start(ImplantType.CYBERDECK, 5); z = w.make(ZOMBIE, 0, 0, 8); y = w.make(ZOMBIE, 1, 0, 9); y.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100); y.setHealth(100); load(Hack.CYBERPSYCHOSIS); body().use(p, Cyberware.Action.SANDEVISTAN); }
    void mad() { check("Cyberpsychosis: it attacks its own side (" + y.getHealth() + ")", y.getHealth() < 100 || z.getTarget() == y); }
    void rocket() { start(ImplantType.PROJECTILE_LAUNCHER, 5); z = zombie(0, 9); y = zombie(2, 9); p.setHealth(20); body().use(p, Cyberware.Action.ROCKET); count = level.getEntitiesOfClass(Rocket.class, new AABB(base).inflate(60)).size(); body().use(p, Cyberware.Action.ROCKET); check("a rocket flies, one at a time", count == 1 && level.getEntitiesOfClass(Rocket.class, new AABB(base).inflate(60)).size() == 1 && body().waiting(ImplantType.PROJECTILE_LAUNCHER) == 100); }
    void rocketed() { check("it hurts everyone near (" + (200 - z.getHealth()) + ", " + (200 - y.getHealth()) + ")", 200 - z.getHealth() > 12 && y.getHealth() < 200); check("but not you or the blocks", p.getHealth() == 20 && !level.getBlockState(base.offset(0, -1, 9)).isAir()); }
    void ice() { start(ImplantType.SELF_ICE, 3); p.addEffect(new MobEffectInstance(MobEffects.POISON, 200)); }
    void iced() { check("Self-ICE throws out a bad effect once", !p.hasEffect(MobEffects.POISON) && body().waiting(ImplantType.SELF_ICE) > 780); p.addEffect(new MobEffectInstance(MobEffects.POISON, 200)); Cyberware.tickPlayer(p); check("then it has to rest", p.hasEffect(MobEffects.POISON)); p.removeAllEffects(); check("and it can stop a pulse", (body().waits.remove(ImplantType.SELF_ICE) != null) && !body().jam(p) && body().waiting(ImplantType.SELF_ICE) > 0); }
    void plating() { start(ImplantType.NANO_PLATING, 5); z = zombie(0, 5); p.setHealth(20); var arrow = level.damageSources().mobProjectile(z, z); p.damageCooldownTime = 0; p.hurtServer(level, arrow, 5); check("Nano-Plating stops the first shot", p.getHealth() == 20); p.damageCooldownTime = 0; p.hurtServer(level, arrow, 5); check("not the second", p.getHealth() == 15); }
    void monitor() { start(ImplantType.BIOMONITOR, 5); z = zombie(0, 5); p.setHealth(20); hurt(15); }
    void monitored() { check("a Biomonitor V heals 12 by itself (" + p.getHealth() + ")", p.getHealth() >= 17 && body().waiting(ImplantType.BIOMONITOR) > 780); }
    void reflex() { start(ImplantType.REFLEX_TUNER, 5); z = zombie(0, 5); p.setHealth(20); hurt(3); check("small hits don't matter", TimeSlow.find(p) == null); hurt(12); }
    void reflexed() { check("a Reflex Tuner slows time when it gets bad (" + TimeSlow.speed(z) + ")", TimeSlow.find(p) != null && TimeSlow.speed(z) < 0.35F); }
    void frame() { start(ImplantType.KILN_FISTS, 1); check("all three parts fit", fit(ImplantType.KILN_HEART, 1) && fit(ImplantType.KILN_STRIDERS, 1)); check("they leave you some mind (" + body().limit() + ")", body().limit() == 34); check("others see them", Look.of(body()).kiln() == 7); }
    void framed() { check("Kiln Fists: 15 damage (" + p.getAttributeValue(Attributes.ATTACK_DAMAGE) + ")", p.getAttributeValue(Attributes.ATTACK_DAMAGE) == 15); check("Kiln Striders climb a block", p.getAttributeValue(Attributes.STEP_HEIGHT) >= 1.05); z = zombie(0, 3); y = zombie(3, 3); p.setHealth(20); }
    void furnace() { body().use(p, Cyberware.Action.SANDEVISTAN); check("the furnace burns everyone around you (" + (200 - z.getHealth()) + ")", 200 - z.getHealth() > 9 && y.getHealth() < 200 && z.isOnFire() && body().waiting(ImplantType.KILN_HEART) > 590); p.igniteForSeconds(5); Cyberware.tickPlayer(p); check("fire doesn't hurt you", !p.isOnFire()); bare(); }
    void luck() {
        w.clean(); int found = 0; Set<Integer> kits = new HashSet<>(), faces = new HashSet<>(), tiers = new TreeSet<>(); for (int i = 0; i < 20000; i++) { var c = Cyberpsycho.anyone(level); if (c instanceof Kiln) found++; else { kits.add(c.kit()); faces.add(c.face()); tiers.add(c.tier()); } } check("about 1 in 1000 is Magnus Kiln (" + found + " of 20000)", found >= 6 && found <= 40);
        check("no two are the same: " + kits.size() + " sets of implants, " + faces.size() + " faces, tiers " + tiers, kits.size() > 250 && faces.size() == 8 && tiers.equals(Set.of(1, 2, 3, 4)));
    }
    void kits() { boss = w.make(ModEntities.CYBERPSYCHO.get(), 4, 0, 4); int arms = 0; for (var t : List.of(ImplantType.MANTIS_BLADES, ImplantType.GORILLA_ARMS, ImplantType.MONOWIRE)) if (boss.has(t)) arms++; int power = 0; for (var t : List.of(ImplantType.SANDEVISTAN, ImplantType.BERSERK, ImplantType.CYBERDECK)) if (boss.has(t)) power++; check("one kind of arms at most, exactly one big power", arms <= 1 && power == 1);
        var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess()); boss.setHealth(100); boss.saveWithoutId(out); var c = ModEntities.CYBERPSYCHO.get().create(level, EntitySpawnReason.COMMAND); c.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult())); check("it stays the same person when the world is saved", c.kit() == boss.kit() && c.tier() == boss.tier() && c.face() == boss.face() && c.getHealth() == 100 && c.getMaxHealth() == boss.getMaxHealth()); }
    void fight(ImplantType... kit) { w.tough = true; w.clean(); w.at(0, 0); seen.clear(); turned = blazed = false; int bits = 0; for (var t : kit) bits |= 1 << t.ordinal(); boss = w.make(ModEntities.CYBERPSYCHO.get(), 0, 0, 12); boss.fit(bits, 3, 1); boss.setHealth(140); boss.setTarget(p); }
    void fought(String what) { check("a cyberpsycho with " + what + " fights with it " + seen + " lowest health " + w.least, boss.isAlive() && w.least < 16 && seen.contains(Move.CHARGE) && boss.phase() == 2 && (!boss.has(ImplantType.BERSERK) || turned) && (!boss.has(ImplantType.OPTICAL_CAMO) || blazed) && (boss.has(ImplantType.SANDEVISTAN) == seen.contains(Move.DASH))); }
    void heart() { w.clean(); boss = w.make(ModEntities.CYBERPSYCHO.get(), 0, 0, 5); boss.setNoAi(true); boss.fit(1 << ImplantType.SECOND_HEART.ordinal(), 2, 0); w.hit(boss, 10000); check("a Second Heart brings it back once (" + boss.getHealth() + ")", boss.isAlive() && Math.abs(boss.getHealth() - 44) < 0.1); w.hit(boss, 10000); check("but not twice", boss.isDeadOrDying()); }
    void kiln() { w.clean(); w.at(0, 0); seen.clear(); kiln = w.make(ModEntities.KILN.get(), 0, 0, 12); kiln.setTarget(p); check("Magnus Kiln has 480 health", kiln.getMaxHealth() == 480 && kiln.getHealth() == 480); }
    void kilned() { check("he punches and opens his furnace " + seen + " lowest health " + w.least, seen.contains(Move.CHARGE) && seen.contains(Move.CUT_ONE) && !seen.contains(Move.DASH) && w.least < 14); w.hit(kiln, 100000); check("Put Out the Fire is given", w.goal("kiln")); }
    void parts() { int dropped = 0; for (int i = 0; i < 600; i++) { var k = ModEntities.KILN.get().create(level, EntitySpawnReason.COMMAND); k.snapTo(base.getX(), base.getY() + 1, base.getZ()); try { var m = Kiln.class.getDeclaredMethod("treasure", ServerLevel.class); m.setAccessible(true); m.invoke(k, level); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } } for (var t : List.of(ImplantType.KILN_HEART, ImplantType.KILN_FISTS, ImplantType.KILN_STRIDERS)) dropped += w.dropped(ModItems.IMPLANTS.get(t).getFirst().get()); check("each part of his frame drops 5% of the time (" + dropped + " of 1800)", dropped > 50 && dropped < 135); w.clean(); }
}
