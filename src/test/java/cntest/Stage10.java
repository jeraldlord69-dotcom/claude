package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.item.*;
import com.chromeneon.mob.*;
import com.chromeneon.mob.Fighter.Move;
import com.chromeneon.recipe.StationRecipe;
import com.chromeneon.registry.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.*;

/** 0.13.0: quickhacks. Every one of the 36 is used on someone here. */
class Stage10 {
    static final ImplantType D = ImplantType.CYBERDECK;
    final Stage9 last; final Stage8 e; final Stage7 w; final ServerPlayer p; final ServerLevel level; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now, at; boolean finished; Zombie z, y, x; Ganger g; Cyberpsycho boss; float before; double far;
    final EnumSet<Hack> used = EnumSet.noneOf(Hack.class);
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    static boolean near(double a, double b, double off) { return Math.abs(a - b) <= off; }
    Stage10(Stage9 before) {
        last = before; e = last.e; w = e.w; p = e.p; level = e.level; base = e.base;
        then(3, this::numbers); then(2, this::slotting); then(2, this::saved); then(2, this::bench);
        then(2, () -> { z = on(1, Hack.OVERHEAT); }); then(50, () -> check("Overheat burns (" + lost(z) + ")", lost(z) >= 2.7 && z.isOnFire()));
        then(2, () -> { z = on(5, Hack.SHORT_CIRCUIT); check("Short Circuit V: 13.2", near(lost(z), 13.2, .1) && z.hasEffect(MobEffects.SLOWNESS)); });
        then(2, () -> { z = on(5, Hack.CRYO_FLUSH); check("Cryo Flush V: 6.6 at once (" + lost(z) + ")", near(lost(z), 6.6, .1) && z.hasEffect(MobEffects.SLOWNESS)); }); then(50, () -> check("and more after (" + lost(z) + ")", lost(z) > 9 && z.getTicksFrozen() > 100));
        then(2, () -> { z = on(5, Hack.BRAIN_WORM); }); then(245, () -> check("a Brain Worm V: 12 x 1.76 (" + lost(z) + ")", near(lost(z), 21.1, .3)));
        then(2, () -> { z = on(5, Hack.FEEDBACK_LOOP); p.damageCooldownTime = 0; p.setHealth(20); p.hurtServer(level, level.damageSources().mobAttack(z), 5); check("Feedback Loop V: a hit of 5 hurts it for 5.5 (" + lost(z) + ")", near(lost(z), 5.5, .1)); });
        then(2, () -> { z = on(5, Hack.CONTAGION, () -> y = e.zombie(2, 10)); }); then(60, () -> check("Contagion jumps (" + lost(z) + ", " + lost(y) + ")", lost(z) > 2 && lost(y) > 1));
        then(2, () -> { z = alive(5, Hack.DEADFALL); far = z.getY(); }); then(20, () -> check("Deadfall lifts it (" + (z.getY() - far) + ")", z.getY() - far > 2)); then(30, () -> check("and slams it down (" + lost(z) + ")", lost(z) > 13 && z.getY() - far < 1.5));
        then(2, () -> { z = on(5, Hack.LEECH); p.setHealth(5); }); then(105, () -> check("Leech V: 12.1 from it, 6 to you (" + lost(z) + ", " + p.getHealth() + ")", near(lost(z), 12.1, .2) && p.getHealth() >= 11));
        then(2, () -> { z = on(5, Hack.SYNAPSE_BURNOUT, () -> {}); float full = lost(z); z.setHealth(150); body().ram = 99; use(); check("Synapse Burnout hits harder when it is hurt (" + full + ", " + (150 - z.getHealth()) + ")", near(full, 11, .1) && near(150 - z.getHealth(), 11 + 26.4, .2)); });
        then(2, () -> { z = on(5, Hack.CHAIN_LIGHTNING, () -> { y = e.zombie(2, 10); x = e.zombie(4, 11); }); check("Chain Lightning: 11, then less (" + lost(z) + ", " + lost(y) + ", " + lost(x) + ")", near(lost(z), 11, .1) && near(lost(y), 8.8, .1) && near(lost(x), 7.04, .1)); });
        then(2, () -> { z = on(5, Hack.DETONATE_GRENADE, () -> y = e.zombie(2, 8)); p.setHealth(20); check("a grenade needs a moment", lost(z) == 0); }); then(34, () -> check("then hurts both, not you, no blocks (" + lost(z) + ", " + lost(y) + ")", near(lost(z), 19.8, .2) && lost(y) > 10 && p.getHealth() == 20 && !level.getBlockState(base.offset(0, -1, 8)).isAir()));
        then(2, () -> { z = alive(5, Hack.CRIPPLE_MOVEMENT); z.setTarget(p); far = z.getZ(); }); then(50, () -> check("Cripple Movement: it stays where it is", near(z.getZ(), far, .15) && z.getTarget() == p));
        then(2, () -> { z = on(1, Hack.WEAPON_GLITCH); p.damageCooldownTime = 0; p.setHealth(20); p.hurtServer(level, level.damageSources().mobAttack(z), 8); check("Weapon Glitch: its hits do nothing", p.getHealth() == 20); g = w.make(ModEntities.GANGER.get(), 0, 0, 5); g.dress(true, 0); });
        then(2, () -> { w.clean(); z = alive(5, Hack.REPULSE, 4); far = z.distanceTo(p); }); then(14, () -> check("Repulse throws it back (" + far + " to " + z.distanceTo(p) + ")", z.distanceTo(p) > far + 3));
        then(2, () -> { z = on(1, Hack.SONIC_SHOCK, () -> y = e.zombie(1.5, 9)); check("Sonic Shock stuns both", Deck.still(z) && Deck.still(y)); }); then(45, () -> check("for 2 seconds", !Deck.still(z) && !Deck.still(y)));
        then(2, () -> { z = alive(3, Hack.REBOOT_OPTICS); z.setTarget(p); }); then(20, () -> check("Reboot Optics: it can't find you", z.getTarget() == null));
        then(2, () -> { z = alive(5, Hack.MAGNET, 12); far = z.distanceTo(p); }); then(16, () -> check("a Magnet Pull brings it here (" + far + " to " + z.distanceTo(p) + ")", z.distanceTo(p) < far - 5));
        then(2, () -> { z = on(5, Hack.LAG_SPIKE); p.damageCooldownTime = 0; p.setHealth(20); p.hurtServer(level, level.damageSources().mobAttack(z), 8); check("Lag Spike: half the damage, slow", near(p.getHealth(), 16, .1) && z.hasEffect(MobEffects.SLOWNESS)); });
        then(2, () -> { z = on(5, Hack.SOFT_TARGET, () -> y = e.zombie(3, 9)); hit(z, 10); hit(y, 10); check("Soft Target: 25% more on both (" + lost(z) + ", " + lost(y) + ")", near(lost(z), 12.5, .1) && near(lost(y), 12.5, .1)); });
        then(2, this::broken); then(120, this::brokenStill);
        then(2, () -> { z = alive(5, Hack.SHUTDOWN); z.setTarget(p); check("a System Shutdown knocks it out", Deck.still(z)); far = z.getZ(); }); then(60, () -> { check("it doesn't move", near(z.getZ(), far, .05) && Deck.still(z)); hit(z, 10); check("the first hit does 50% more and wakes it (" + lost(z) + ")", lost(z) > 14.5 && !Deck.still(z)); });
        then(2, () -> { start(1, Hack.PING); w.at(0, 180); int ram = 6; body().ram = ram; use(); check("a Ping needs nobody in front of you", body().ram < 4.2); });
        then(2, () -> { z = alive(1, Hack.WHISTLE, 12); far = z.distanceTo(p); }); then(70, () -> check("Whistle: it walks over and leaves you alone (" + far + " to " + z.distanceTo(p) + ")", z.distanceTo(p) < far - 3 && z.getTarget() == null));
        then(2, () -> { z = alive(1, Hack.DISTRACT_ENEMIES, 7); far = z.distanceTo(p); z.setTarget(p); }); then(60, () -> check("Distract Enemies: it walks away (" + far + " to " + z.distanceTo(p) + ")", z.distanceTo(p) > far + 2 && z.getTarget() == null));
        then(2, () -> { z = alive(3, Hack.MEMORY_WIPE); z.setTarget(p); }); then(30, () -> { check("Memory Wipe: you are nobody", z.getTarget() == null); hit(z, 1); z.setTarget(p); check("until you hurt it", z.getTarget() == p); });
        then(2, this::datamine); then(2, this::tap);
        then(2, () -> { w.clean(); start(3, Hack.REQUEST_BACKUP); z = w.make(Stage8.ZOMBIE, 0, 0, 8); y = w.make(Stage8.ZOMBIE, 9, 0, 12); far = y.distanceTo(z); use(); }); then(70, () -> check("Request Backup: the other one comes (" + far + " to " + y.distanceTo(z) + ")", y.distanceTo(z) < far - 3));
        then(2, () -> { z = alive(3, Hack.WHITE_FLAG); hit(z, 2); z.setTarget(p); check("White Flag: not even when you hurt it", z.getTarget() == null); });
        then(2, this::overclock); then(2, this::collapse);
        then(2, () -> { z = on(5, Hack.MELTDOWN, () -> y = e.zombie(2, 9)); }); then(84, () -> check("a Meltdown: 4 x 2.6, then 26 (" + lost(z) + ", " + lost(y) + ")", near(lost(z), 37, .5) && lost(y) > 13));
        then(2, () -> { z = on(5, Hack.MELTDOWN, () -> y = e.zombie(2, 9)); hit(z, 900); check("it goes off early when it falls (" + lost(y) + ")", !z.isAlive() && lost(y) > 13); });
        then(2, () -> { z = alive(5, Hack.CYBERPSYCHOSIS, 8, () -> y = e.zombie(1, 9)); }); then(60, () -> check("Cyberpsychosis: it attacks its own side", lost(y) > 0 || z.getTarget() == y));
        then(2, () -> { z = alive(5, Hack.TAKE_CONTROL, 8, () -> y = e.zombie(1, 6)); }); then(60, () -> { check("Take Control: it fights for you", lost(y) > 0 || z.getTarget() == y); z.setTarget(p); check("and never against you", z.getTarget() != p); });
        then(2, () -> { z = on(5, Hack.BLACKOUT, () -> { y = e.zombie(6, 10); x = e.zombie(0, 30); }); check("a Blackout reaches 8 blocks", Deck.still(z) && Deck.still(y) && !Deck.still(x)); });
        then(2, () -> { p.setHealth(20); z = on(5, Hack.BLACKWALL_GATEWAY, () -> y = e.zombie(4, 9)); check("the Blackwall takes two hearts (" + p.getHealth() + ")", near(p.getHealth(), 16, .1)); }); then(125, () -> { check("and tears at everyone (" + lost(z) + ", " + lost(y) + ")", near(lost(z), 42.2, .5) && lost(y) > 38); check("goal: it looked back", w.goal("blackwall")); });
        then(2, this::tough); then(2, this::ice); then(2, this::creeper); then(45, this::crept);
        then(4, () -> { check("all 36 were used " + EnumSet.complementOf(used), used.size() == 36); w.clean(); e.bare(); finished = true; });
    }
    void then(int wait, Runnable what) { steps.put(at += wait, what); }
    void tick() { now++; w.tick(); if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("hack step " + now + " crashed: " + t, false); } }
    Cyberware body() { return Cyberware.of(p); }
    void start(int tier, Hack hack) { last.start(D, tier); e.load(hack); used.add(hack); }
    void use() { body().use(p, Cyberware.Action.SANDEVISTAN); }
    static float lost(LivingEntity m) { return 200 - Math.max(0, m.getHealth()); }
    void hit(LivingEntity who, float amount) { last.hit(who, amount); }
    /** A still zombie of 200 health 8 blocks ahead gets this hack. */
    Zombie on(int tier, Hack hack) { return on(tier, hack, () -> {}); }
    Zombie on(int tier, Hack hack, Runnable others) { start(tier, hack); Zombie m = e.zombie(0, 8); others.run(); use(); return m; }
    /** The same with one that can move and think. */
    Zombie alive(int tier, Hack hack) { return alive(tier, hack, 8); }
    Zombie alive(int tier, Hack hack, double away) { return alive(tier, hack, away, () -> {}); }
    Zombie alive(int tier, Hack hack, double away, Runnable others) { start(tier, hack); Zombie m = w.make(Stage8.ZOMBIE, 0, 0, away); m.setBaby(false); m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); m.setHealth(200); m.getAttribute(Attributes.ARMOR).setBaseValue(0); others.run(); use(); return m; }

    void numbers() {
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(), "time set 18000"); // zombies burn in daylight
        var made = new HashSet<Item>(); boolean three = true, vanilla = true; int count = 0;
        for (var r : StationRecipe.forStation(level, com.chromeneon.block.TechBenchEntity.STATION)) if (r.value().result().item().value() instanceof QuickhackItem q) { made.add(q); count++; three &= r.value().costs().size() == 3; for (var c : r.value().costs()) for (var i : c.ingredient().items().toList()) vanilla &= net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i.value()).getNamespace().equals("minecraft"); }
        check("36 quickhacks, each can be made from three vanilla things (" + count + ")", Hack.values().length == 36 && made.size() == 36 && count == 36 && three && vanilla);
        check("better decks have more slots: 2 3 4 6 8", Arrays.stream(Tier.values()).map(Hack::slots).toList().equals(List.of(2, 3, 4, 6, 8)));
        for (Tier t : Tier.values()) { long can = Arrays.stream(Hack.values()).filter(h -> h.from <= t.number()).count(), pay = Arrays.stream(Hack.values()).filter(h -> h.from <= t.number() && h.ram > Stats.deckRam(t)).count(); check("a deck " + t.numeral + " can use " + can + " of them and pay for all of those", can >= Hack.slots(t) * 2 && pay == 0); }
    }
    boolean put(Hack hack, int place) { p.getInventory().clearContent(); p.getInventory().setItem(20, QuickhackItem.of(hack)); boolean ok = body().hackIn(p, 20, place); if (ok != p.getInventory().getItem(20).isEmpty() && !(p.getInventory().getItem(20).getItem() instanceof QuickhackItem back && back.hack != hack)) check("the chip was used up", false); return ok; }
    void slotting() {
        last.start(D, 1); check("a new deck comes with two", body().hacks().equals(List.of(Hack.OVERHEAT, Hack.SHORT_CIRCUIT))); check("a deck I is full with them", !put(Hack.PING, 2)); check("but you can swap one", put(Hack.PING, 0) && body().hacks().equals(List.of(Hack.PING, Hack.SHORT_CIRCUIT)) && p.getInventory().contains(QuickhackItem.of(Hack.OVERHEAT)));
        check("goal: Script Kiddie", w.goal("quickhack")); check("no second Ping", !put(Hack.PING, 1)); check("nothing for better decks", !put(Hack.SHUTDOWN, 1)); check("nothing outside the deck", !put(Hack.WHISTLE, -1) && !put(Hack.WHISTLE, 9));
        p.getInventory().clearContent(); check("taking one out gives it back", body().hackOut(p, 0) && p.getInventory().contains(QuickhackItem.of(Hack.PING)) && body().hacks().equals(List.of(Hack.SHORT_CIRCUIT))); check("nothing there to take", !body().hackOut(p, 5)); body().hackOut(p, 0); check("an empty deck does nothing", body().chosen() == null); use(); check("without a crash", body().ram == 6);
        last.start(D, 5); int n = 2; for (Hack h : new Hack[] {Hack.PING, Hack.WHISTLE, Hack.BLACKOUT, Hack.MELTDOWN, Hack.TAKE_CONTROL, Hack.BLACKWALL_GATEWAY}) check(h + " fits a deck V", put(h, n++)); check("eight in a deck V", body().hacks().size() == 8 && w.goal("netrunner"));
        body().pick(p, 6); check("you can choose one", body().chosen() == Hack.TAKE_CONTROL); body().use(p, Cyberware.Action.NEXT_HACK); body().use(p, Cyberware.Action.NEXT_HACK); check("and go round to the first", body().chosen() == Hack.OVERHEAT); body().pick(p, 99); check("a wrong number is ignored", body().chosen() == Hack.OVERHEAT);
    }
    void saved() {
        var copy = new Cyberware(); copy.read(body().write(level.registryAccess()), level.registryAccess()); check("quickhacks are saved", copy.hacks().equals(body().hacks()) && copy.hacks().size() == 8);
        last.start(D, 5); var tag = body().write(level.registryAccess()); tag.remove("slotted_hacks"); copy = new Cyberware(); copy.read(tag, level.registryAccess()); check("a deck V from 0.12.0 keeps its five hacks " + copy.hacks(), copy.hacks().equals(List.of(Hack.OVERHEAT, Hack.SHORT_CIRCUIT, Hack.REBOOT_OPTICS, Hack.CONTAGION, Hack.CYBERPSYCHOSIS)));
        body().slotIn(p, D.system, 0, 0, 0); var chair = body().fitted(D).copy(); Hack.put(chair, List.of(Hack.MAGNET)); check("a deck in your bag keeps them", Hack.in(chair).equals(List.of(Hack.MAGNET)));
    }
    void bench() {
        BlockPos at = base.offset(4, 0, -4); level.setBlockAndUpdate(at, ModBlocks.TECH_BENCH.get().defaultBlockState()); var bench = (com.chromeneon.block.TechBenchEntity) level.getBlockEntity(at); p.getInventory().clearContent(); var old = new ItemStack(ModItems.IMPLANTS.get(D).get(1).get()); Hack.put(old, List.of(Hack.PING, Hack.MAGNET, Hack.LAG_SPIKE)); p.getInventory().setItem(0, old); int slot = 1; StationRecipe recipe = null;
        for (var r : StationRecipe.forStation(level, com.chromeneon.block.TechBenchEntity.STATION)) if (r.value().result().item().value() == ModItems.IMPLANTS.get(D).get(2).get()) recipe = r.value();
        for (var c : recipe.costs()) if (!c.ingredient().test(old)) p.getInventory().setItem(slot++, new ItemStack(c.ingredient().items().toList().getFirst(), c.count())); check("an upgraded deck keeps its quickhacks", bench.start(p, recipe) && Hack.in(bench.making()).equals(List.of(Hack.PING, Hack.MAGNET, Hack.LAG_SPIKE)));
        level.destroyBlock(at, false); for (var i : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(3))) i.discard();
    }
    void broken() { start(5, Hack.CYBERWARE_MALFUNCTION); w.tough = true; w.frail = false; boss = w.make(ModEntities.CYBERPSYCHO.get(), 0, 0, 8); boss.setTarget(p); use(); check("Cyberware Malfunction works on a cyberpsycho", Deck.broken(boss)); before = boss.getHealth(); }
    void brokenStill() { check("a boss shakes it off after 4 seconds", !Deck.broken(boss)); w.tough = false; w.frail = true; w.clean(); check("you are still alive", p.isAlive()); }
    void datamine() { start(3, Hack.DATAMINE); z = e.zombie(0, 8); use(); check("Datamine runs", Deck.on(z, Hack.DATAMINE)); var event = new net.minecraftforge.event.entity.living.LivingExperienceDropEvent(z, p, 10); net.minecraftforge.event.entity.living.LivingExperienceDropEvent.BUS.post(event); check("twice the experience (" + event.getDroppedExperience() + ")", event.getDroppedExperience() == 20); }
    void tap() { start(3, Hack.MEMORY_TAP); z = e.zombie(0, 8); body().ram = 2; use(); check("a Memory Tap costs 2", body().ram < 0.1); hit(z, 900); check("and gives 5 back (" + body().ram + ")", near(body().ram, 5, .1)); }
    void overclock() { start(5, Hack.OVERCLOCK); e.load(Hack.OVERCLOCK, Hack.OVERHEAT); w.at(0, 0); z = e.zombie(0, 8); body().ram = 3; use(); check("Overclock runs", Deck.on(p, Hack.OVERCLOCK) && body().ram < 0.1); body().hack = 1; p.setHealth(20); body().ram = 0; use(); check("3 missing RAM cost 3 health (" + p.getHealth() + ")", near(p.getHealth(), 17, .1) && Deck.on(z, Hack.OVERHEAT)); p.setHealth(3); use(); check("but it never kills you", near(p.getHealth(), 3, .1)); }
    void collapse() { start(5, Hack.SYSTEM_COLLAPSE); z = e.zombie(0, 8); use(); check("System Collapse knocks a healthy one out", z.isAlive() && Deck.still(z)); z.setHealth(70); body().ram = 99; use(); check("and ends a hurt one", !z.isAlive()); }
    void tough() { start(5, Hack.CYBERPSYCHOSIS); boss = w.make(ModEntities.CYBERPSYCHO.get(), 0, 0, 8); body().ram = 12; use(); check("a boss can't be turned, and that costs nothing", !Deck.turned(boss) && body().ram >= 12); start(5, Hack.SYSTEM_COLLAPSE); boss = w.make(ModEntities.CYBERPSYCHO.get(), 0, 0, 8); boss.setHealth(20); use(); check("nor ended by a System Collapse", boss.isAlive() && Deck.still(boss)); start(5, Hack.WHISTLE); var fixer = w.make(ModEntities.FIXER.get(), 0, 0, 5); check("nobody hacks a fixer", Deck.target(p, Tier.NETHERITE) == null); }
    void ice() { start(5, Hack.WEAPON_GLITCH); g = w.make(ModEntities.GANGER.get(), 0, 0, 6); g.dress(false, 0); use(); g.setTarget(p); check("a ganger can't lift its blade", Deck.glitched(g)); p.setHealth(20); }
    net.minecraft.world.entity.monster.Creeper c;
    @SuppressWarnings("unchecked") void creeper() { w.clean(); start(5, Hack.SHUTDOWN); c = w.make((EntityType<net.minecraft.world.entity.monster.Creeper>) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.parse("minecraft:creeper")), 0, 0, 3); c.setTarget(p); c.setSwellDir(1); use(); }
    void crept() { check("a creeper that is shut down doesn't blow up", c.isAlive() && !c.isRemoved()); w.clean(); }
}
