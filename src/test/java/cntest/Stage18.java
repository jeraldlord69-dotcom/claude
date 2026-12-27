package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.cyberware.Guest.Power;
import com.chromeneon.entity.Ashwing;
import com.chromeneon.registry.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** 0.20.0: Ashwing's shard and everything she can do. */
class Stage18 {
    final Stage16 b; final Stage7 w; final ServerPlayer p; final ServerLevel level; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now, at; boolean finished; Mob a, c, d; Entity thing; float before; Vec3 spot; double most;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    void then(int wait, Runnable what) { steps.put(at += wait, what); }
    void tick() { now++; w.tick(); if (a != null) most = Math.max(most, a.getY() - base.getY()); if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("guest step " + now + " crashed: " + t, false); } }
    Mob husk(double x, double z, boolean ai) { Mob m = w.make(EntityTypes.HUSK, x, 0, z); m.setNoAi(!ai); m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100); m.setHealth(100); m.getAttribute(Attributes.ARMOR).setBaseValue(0); return m; }
    float lost(LivingEntity m) { return m.getMaxHealth() - m.getHealth(); }
    Guest g() { return Cyberware.of(p).guest; }
    void ready() { w.clean(); w.at(0, 0); p.setHealth(p.getMaxHealth()); b.body().refresh(p); p.absSnapTo(p.getX(), p.getY(), p.getZ(), 0, 0); }
    void use(Power power) { g().use(p, power.ordinal()); }
    int shards() { return w.carried(ModItems.ASHWING_SHARD.get()); }
    Stage18(Stage16 done) {
        b = done; w = done.w; p = done.p; level = done.level; base = done.base; w.free = false;
        then(2, () -> { w.clean(); for (int x = -12; x <= 12; x++) for (int z = -12; z <= 22; z++) for (int y = -1; y <= 9; y++) level.setBlock(base.offset(x, y, z), (y < 0 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2); b.none(); p.getInventory().clearContent(); ready(); });
        // Moving in
        then(2, () -> { check("nobody lives in your head at first", !g().carried); use(Power.SPARK); check("and nothing happens", g().rest(Power.SPARK) == 0);
            int limit = b.body().limit(); ItemStack s = new ItemStack(ModItems.ASHWING_SHARD.get()); b.hold(s); s.use(level, p, InteractionHand.MAIN_HAND); check("right click lets her in", g().carried && shards() == 0); check("she takes up 12 Humanity (" + b.body().limit() + ")", b.body().limit() == limit - Guest.STRAIN);
            check("Room for One More is given", w.goal("ashwing")); ItemStack two = new ItemStack(ModItems.ASHWING_SHARD.get()); b.hold(two); two.use(level, p, InteractionHand.MAIN_HAND); check("there is only room for one of her", shards() == 1); p.getInventory().clearContent(); });
        then(22, () -> { var all = level.getEntitiesOfClass(Ashwing.class, new AABB(p.blockPosition()).inflate(6)); check("she hovers beside you (" + all.size() + ")", all.size() == 1); check("only you are told about her", all.getFirst().broadcastToPlayer(p)); check("she isn't saved with the world", !all.getFirst().shouldBeSaved());
            check("she is a stranger", g().level() == 1); use(Power.PULL); check("and doesn't do everything yet", g().rest(Power.PULL) == 0); check("saving keeps her", copy().guest.carried); });
        // Open Doors
        then(2, () -> { ready(); g().know(p, 1); a = husk(3, 5, true); c = husk(-3, 6, true); before = b.body().humanity; use(Power.SPARK); check("Open Doors turns them (" + Deck.turned(a) + ")", Deck.turned(a) && Deck.turned(c)); check("it costs 8 Humanity (" + (before - b.body().humanity) + ")", Math.abs(before - b.body().humanity - 8) < 0.5);
            check("it has to rest", g().rest(Power.SPARK) > 800); check("she knows you better", g().bond > 0); d = w.make(ModEntities.CYBERPSYCHO.get(), 0, 0, 9); float bond = g().bond; use(Power.SPARK); check("not twice in a row", !Deck.on(d, Hack.CYBERWARE_MALFUNCTION) && g().bond == bond); });
        then(60, () -> { check("they fight each other or him, and leave you alone", a.getTarget() != p && c.getTarget() != p); b.body().refresh(p); use(Power.SPARK); check("a boss is only stunned and jammed", Deck.on(d, Hack.CYBERWARE_MALFUNCTION) && Deck.still(d) && !Deck.turned(d)); ready(); use(Power.SPARK); check("with nobody around it costs nothing", g().rest(Power.SPARK) == 0); });
        // Overdrive
        then(2, () -> { ready(); g().know(p, 1); b.fit(ImplantType.CYBERDECK, 3); b.fit(ImplantType.BLOOD_PUMP, 2); p.setHealth(4); b.body().use(p, Cyberware.Action.PUMP); b.body().ram = 0; check("a pump rests", b.body().waiting(ImplantType.BLOOD_PUMP) > 0); use(Power.OVERDRIVE); check("Overdrive wakes everything", b.body().waiting(ImplantType.BLOOD_PUMP) == 0 && b.body().ram == b.body().ramLimit());
            a = husk(0, 3, false); a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400); float with = b.hit(a, 10); g().left[Power.OVERDRIVE.ordinal()] = 0; float without = b.hit(a, 10); check("and you hit 30% harder (" + with + " and " + without + ")", Math.abs(with / without - 1.3) < 0.05); b.bare(); });
        // Magnet Storm
        then(2, () -> { ready(); g().know(p, 2); a = husk(2, 8, true); c = husk(-2, 9, true); most = 0; ItemEntity drop = new ItemEntity(level, base.getX() + 4, base.getY() + 0.2, base.getZ() + 8, new ItemStack(Items.DIAMOND, 3)); level.addFreshEntity(drop); use(Power.PULL); check("Magnet Storm starts", g().rest(Power.PULL) > 0); });
        then(24, () -> check("it lifts them (" + most + ") and brings them together (" + a.distanceTo(c) + ")", most > 1 && a.distanceTo(c) < 3));
        then(14, () -> { check("and throws them down (" + lost(a) + ", " + lost(c) + ")", lost(a) >= 12 && lost(c) >= 12); check("what lies around comes to you (" + w.carried(Items.DIAMOND) + ")", w.carried(Items.DIAMOND) == 3); check("you stay where you are", p.getX() - base.getX() < 1 && lost(p) == 0); });
        // Scrap Volley
        then(2, () -> { ready(); p.getInventory().clearContent(); g().know(p, 2); a = husk(0, 9, false); c = husk(3, 10, false); d = husk(0, -6, false); use(Power.VOLLEY); }); then(40, () -> { check("three lumps each (" + lost(a) + ", " + lost(c) + ")", Math.abs(lost(a) - 7 * 3 * 1.12F) < 4 && Math.abs(lost(c) - 7 * 3 * 1.12F) < 4); check("nobody behind you", lost(d) == 0); });
        // Threefold
        then(2, () -> { ready(); g().know(p, 3); a = husk(-3, 8, false); c = husk(0, 10, false); d = husk(3, 8, false); spot = p.position(); w.free = true; use(Power.THREEFOLD); }); then(10, () -> { check("you are among them (" + p.distanceToSqr(spot) + ")", p.distanceToSqr(spot) > 16); p.hurtServer(level, level.damageSources().mobAttack(a), 8); check("nothing hurts you on the way", lost(p) == 0); });
        then(20, () -> { check("each of them is cut (" + lost(a) + ", " + lost(c) + ", " + lost(d) + ")", lost(a) > 10 && lost(c) > 10 && lost(d) > 10); check("and you are back", p.position().distanceTo(spot) < 0.5); w.free = false; p.hurtServer(level, level.damageSources().mobAttack(a), 4); check("and can be hurt again", lost(p) > 0); });
        // My Turn
        then(2, () -> { ready(); g().know(p, 4); a = husk(0, 6, false); use(Power.TAKEOVER); p.hurtServer(level, level.damageSources().mobAttack(a), 8); check("a quarter of the damage (" + lost(p) + ")", Math.abs(lost(p) - 2) < 0.3); w.at(0, 4); }); then(60, () -> { check("she fights for you (" + lost(a) + ")", lost(a) > 25); g().left[Power.TAKEOVER.ordinal()] = 1; }); then(20, () -> { before = lost(a); }); then(20, () -> check("until it is over", lost(a) == before));
        // Lampguard
        then(2, () -> { ready(); g().know(p, 4); use(Power.LAMPGUARD); check("not before she knows you well", g().left(Power.LAMPGUARD) == 0); g().know(p, 5); level.setBlockAndUpdate(base.offset(0, 2, 0), Blocks.STONE.defaultBlockState()); use(Power.LAMPGUARD); check("not under a low roof", g().left(Power.LAMPGUARD) == 0 && b.body().humanity > 80 - 12); level.setBlockAndUpdate(base.offset(0, 2, 0), Blocks.AIR.defaultBlockState());
            use(Power.LAMPGUARD); check("without metal it is thin (" + g().metal + ")", g().left(Power.LAMPGUARD) > 0 && g().metal < 0.5F && Look.of(b.body()).shell() == 1); use(Power.LAMPGUARD); check("using it again ends it", g().left(Power.LAMPGUARD) == 0 && p.getScale() == 1);
            ready(); b.hold(new ItemStack(Items.IRON_INGOT, 20)); use(Power.LAMPGUARD); check("it takes 12 iron from your bag (" + w.carried(Items.IRON_INGOT) + ")", w.carried(Items.IRON_INGOT) == 8); check("and is whole (" + g().metal + ")", g().metal >= 0.99F && Look.of(b.body()).shell() == 2); p.getInventory().clearContent();
            p.hurtServer(level, level.damageSources().generic(), 10); check("it takes most of a hit (" + lost(p) + ")", Math.abs(lost(p) - 3) < 0.2); p.setHealth(20); a = husk(0, 3, false); c = husk(1.5, 3.4, false); p.attack(a); check("one punch hits everyone close (" + lost(a) + ", " + lost(c) + ")", lost(a) >= 11 && lost(c) > 3); check("Bigger on the Outside is given", w.goal("lampguard")); });
        then(4, () -> { check("you are half as big again (" + p.getScale() + ", " + p.getBbHeight() + ")", near(p.getScale(), 1.5)); ready(); g().rests[Power.LAMPGUARD.ordinal()] = 4000; a = husk(2, 2, false); level.addFreshEntity(a); before = lost(a); p.snapTo(p.getX(), base.getY() + 5, p.getZ()); p.fallDistance = 4; p.setOnGround(false); });
        then(2, () -> { p.snapTo(p.getX(), base.getY(), p.getZ()); p.setOnGround(true); }); then(2, () -> { check("landing shakes the ground (" + (lost(a) - before) + ")", lost(a) - before > 8); g().left[Power.LAMPGUARD.ordinal()] = 1; }); then(3, () -> check("then you are yourself again (" + p.getScale() + ")", p.getScale() == 1 && p.getAttribute(Attributes.ATTACK_DAMAGE).getModifiers().stream().noneMatch(m -> m.id().getPath().equals("lampguard"))));
        // Small things she does
        then(2, () -> { ready(); b.fit(ImplantType.KIROSHI, 1); g().iceRest = 0; check("she keeps others out of your head", !b.body().jam(p) && g().iceRest > 0); float h = b.body().humanity; check("once in a while", b.body().jam(p) && b.body().humanity < h); b.bare();
            BlockPos at = base.offset(3, 0, 3); level.setBlockAndUpdate(at, ModBlocks.CITY.get("snack_machine").get().defaultBlockState()); var hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false); level.getBlockState(at).useWithoutItem(level, p, hit); int first = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3)).size(); level.getBlockState(at).useWithoutItem(level, p, hit); int second = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3)).size(); check("a machine gives her something for free, but not again right away (" + first + ", " + second + ")", first == 1 && second == 1); level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()); });
        then(2, () -> { ready(); b.body().changeHumanity(p, 7 - b.body().humanity); a = husk(0, 5, false); g().bond = 0; use(Power.SPARK); check("she can burn you out (" + b.body().humanity + ")", b.body().psychosis); b.body().humanity = 5; use(Power.OVERDRIVE); check("and is gone while you are out of your mind", g().left(Power.OVERDRIVE) == 0); b.body().refresh(p); check("a Neuroblocker brings her back", g().ready(Power.OVERDRIVE)); });
        then(2, () -> { ready(); g().know(p, 5); var copy = copy(); check("saving keeps what she knows", copy.guest.level() == 5); check("closest lights the last bar", g().part() == 1); int limit = b.body().limit(); g().leave(p); check("the shard comes back out", !g().carried && shards() == 1); check("with the room she took", b.body().limit() == limit + 12); });
        then(3, () -> { check("she is gone from your side", level.getEntitiesOfClass(Ashwing.class, new AABB(p.blockPosition()).inflate(20)).isEmpty()); b.body().guest.enter(p); check("she remembers you", g().level() == 5); g().leave(p); });
        then(3, () -> { w.clean(); p.getInventory().clearContent(); b.bare(); b.set(1, 0); b.body().refresh(p); p.setHealth(20); finished = true; });
    }
    static boolean near(double x, double y) { return Math.abs(x - y) < 0.02; }
    Cyberware copy() { Cyberware copy = new Cyberware(); copy.read(b.body().write(p.registryAccess()), p.registryAccess()); return copy; }
}
