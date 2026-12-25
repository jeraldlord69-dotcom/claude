package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.entity.*;
import com.chromeneon.registry.*;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.*;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Arms, legs, and two players on one server. */
class Stage4 {
    final ServerLevel level; final ServerPlayer a, b; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now; boolean finished; Mob near, side, away; float health; int left; float dig;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    static final ImplantType T = ImplantType.REINFORCED_TENDONS, G = ImplantType.GORILLA_ARMS, M = ImplantType.MANTIS_BLADES, S = ImplantType.SANDEVISTAN;

    Stage4(ServerPlayer first) {
        a = first; level = a.level(); base = new BlockPos(a.blockPosition().getX(), 240, a.blockPosition().getZ()); b = join("Second");
        for (int x = -30; x <= 30; x++) for (int z = -6; z <= 14; z++) level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        for (var p : List.of(a, b)) { p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent(); }
        steps.put(1, this::fists); steps.put(30, this::punch); steps.put(33, this::punched); steps.put(40, this::blades); steps.put(44, this::bladesOut); steps.put(75, this::cut); steps.put(78, this::bleeding); steps.put(125, this::bled); steps.put(130, this::leap); steps.put(134, this::land); steps.put(136, this::landed);
        steps.put(150, this::legs); steps.put(170, this::slow); steps.put(180, this::eating); steps.put(220, this::eaten); steps.put(222, this::both); steps.put(230, this::bothFast); steps.put(232, () -> { body(b).use(b, Cyberware.Action.SANDEVISTAN); }); steps.put(234, () -> check("switching yours off puts you back in slowed time (" + TimeSlow.speed(b) + ")", TimeSlow.speed(b) < 0.25)); steps.put(420, this::over); steps.put(425, () -> finished = true);
    }
    ServerPlayer join(String name) {
        var profile = new GameProfile(UUID.randomUUID(), name); var p = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault()); var c = new Connection(PacketFlow.SERVERBOUND); new EmbeddedChannel(c);
        level.getServer().getPlayerList().placeNewPlayer(c, p, CommonListenerCookie.createInitial(profile, false)); return p;
    }
    static Cyberware body(ServerPlayer p) { return Cyberware.of(p); }
    final Map<ServerPlayer, Vec3> spots = new HashMap<>();
    void tick() { now++; for (var p : List.of(a, b)) { p.doTick(); if (spots.containsKey(p)) { var at = spots.get(p); if (p.position().distanceToSqr(at) > 0.01) p.absSnapTo(at.x, at.y, at.z, 0, 0); } } if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("no crash in step " + now + ": " + t, false); } }
    void put(ServerPlayer p, double x, double z) { spots.put(p, new Vec3(base.getX() + 0.5 + x, base.getY(), base.getZ() + 0.5 + z)); var at = spots.get(p); p.absSnapTo(at.x, at.y, at.z, 0, 0); }
    boolean fit(ServerPlayer p, ImplantType t, int tier) { p.getInventory().setItem(20, new ItemStack(Stage3.implant(t, tier))); boolean ok = body(p).fit(p, t.system, 0, 20); p.setHealth(20); p.setInvulnerableTime(0); p.getInventory().setItem(20, ItemStack.EMPTY); return ok; }
    Mob mob(double x, double z) { var m = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND); m.setNoAi(true); m.setPersistenceRequired(); m.snapTo(base.getX() + 0.5 + x, base.getY(), base.getZ() + 0.5 + z, 180, 0); m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60); m.setHealth(60); m.getAttribute(Attributes.ARMOR).setBaseValue(0); level.addFreshEntity(m); return m; }
    double value(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> x) { return Math.round(p.getAttributeValue(x) * 100) / 100.0; }
    int bursts(Burst.Kind k) { return (int) level.getEntitiesOfClass(Burst.class, a.getBoundingBox().inflate(14)).stream().filter(x -> x.kind() == k).count(); }

    void fists() {
        put(a, 0, 0); put(b, -25, 0); a.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); check("a bare fist does 1 damage", value(a, Attributes.ATTACK_DAMAGE) == 1);
        check("Gorilla Arms fit in the Arms slot", fit(a, G, 5)); check("Tendons fit in the Legs slot", fit(a, T, 5)); near = mob(0, 2); side = mob(1.6, 2.6); away = mob(0, 9);
    }
    void punch() {
        check("tier 5 punch: 12 damage, 1.2 a second, 3 knockback (" + value(a, Attributes.ATTACK_DAMAGE) + ", " + value(a, Attributes.ATTACK_SPEED) + ", " + value(a, Attributes.ATTACK_KNOCKBACK) + ")", value(a, Attributes.ATTACK_DAMAGE) == 12 && value(a, Attributes.ATTACK_SPEED) == 1.2 && value(a, Attributes.ATTACK_KNOCKBACK) == 3);
        a.attack(near); check("a full punch hits for 12 (" + near.getHealth() + ")", near.getHealth() == 48); check("the shockwave hits what stands beside it for 4.2 (" + side.getHealth() + ")", Math.abs(side.getHealth() - 55.8) < 0.05); check("but not what is far away", away.getHealth() == 60); check("everyone can see one shockwave", bursts(Burst.Kind.PUNCH) == 1);
        near.setInvulnerableTime(0); side.setInvulnerableTime(0); a.resetAttackStrengthTicker(); a.attack(near); check("a punch thrown too early is weak and has no shockwave (" + near.getHealth() + ")", near.getHealth() > 44 && Math.abs(side.getHealth() - 55.8) < 0.05);
        a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
    }
    void punched() { check("holding something turns the arms off (" + value(a, Attributes.ATTACK_DAMAGE) + ")", value(a, Attributes.ATTACK_DAMAGE) == 1 && value(a, Attributes.ATTACK_SPEED) == 4 && value(a, Attributes.ATTACK_KNOCKBACK) == 0); a.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); }
    void blades() {
        int before = a.getInventory().getNonEquipmentItems().stream().mapToInt(ItemStack::getCount).sum(); check("Mantis Blades replace Gorilla Arms and give them back", fit(a, M, 5) && body(a).tier(G) == null && a.getInventory().getNonEquipmentItems().stream().anyMatch(i -> i.is(Stage3.implant(G, 5)))); a.getInventory().clearContent();
        near.discard(); side.discard(); near = mob(0, 2); side = mob(1.6, 2.6);
    }
    void bladesOut() { check("folded blades do nothing (" + value(a, Attributes.ATTACK_DAMAGE) + ")", value(a, Attributes.ATTACK_DAMAGE) == 1); body(a).use(a, Cyberware.Action.BLADES); check("others are told the blades are out", Look.of(body(a)).bladesOut() && Look.of(body(a)).mantis() == 5 && Look.of(body(a)).legs() == 5); }
    void cut() {
        check("tier 5 blades: 8.5 damage, twice a second, longer reach (" + value(a, Attributes.ATTACK_DAMAGE) + ", " + value(a, Attributes.ATTACK_SPEED) + ", " + value(a, Attributes.ENTITY_INTERACTION_RANGE) + ")", value(a, Attributes.ATTACK_DAMAGE) == 8.5 && value(a, Attributes.ATTACK_SPEED) == 2 && value(a, Attributes.ENTITY_INTERACTION_RANGE) == 3.5);
        a.attack(near); check("a full cut hits for 8.5 (" + near.getHealth() + ")", near.getHealth() == 51.5F); check("and only that one", side.getHealth() == 60); check("the cut is visible", bursts(Burst.Kind.CUT) == 1);
    }
    void bleeding() { check("it bleeds", near.hasEffect(ModEffects.BLEEDING.getHolder().orElseThrow())); health = near.getHealth(); }
    void bled() { check("bleeding takes about 1 health a second (" + health + " to " + near.getHealth() + ")", health - near.getHealth() >= 2 && health - near.getHealth() <= 3); near.discard(); side.discard(); }
    void leap() {
        body(a).leap(a, 12345678); check("leaping at nothing does nothing", body(a).leapWait == 0); var far = mob(0, 13.5); body(a).leap(a, far.getId()); check("too far to leap", body(a).leapWait == 0); far.discard();
        body(a).leap(a, away.getId()); check("leaps towards an enemy 9 blocks away (" + a.getDeltaMovement() + ")", a.getDeltaMovement().z > 1.2 && a.getDeltaMovement().y > 0.2 && body(a).leapWait == 120); check("the leap is visible", bursts(Burst.Kind.LEAP) == 1); a.setDeltaMovement(0, 0, 1);
    }
    void land() { check("no damage before it lands", away.getHealth() == 60); put(a, 0, 7.4); }
    void landed() { check("the landing hits for 130% (" + away.getHealth() + ")", Math.abs(60 - 8.5 * 1.3 - away.getHealth()) < 0.05 && away.hasEffect(ModEffects.BLEEDING.getHolder().orElseThrow())); int w = body(a).leapWait; body(a).leap(a, away.getId()); check("the next leap has to wait", body(a).leapWait == w && w > 100); away.discard(); }
    void legs() {
        check("safe falls get 6 blocks longer (" + value(a, Attributes.SAFE_FALL_DISTANCE) + ")", value(a, Attributes.SAFE_FALL_DISTANCE) == 9); put(a, 0, 0); a.setOnGround(false); a.fallDistance = 5;
        for (int i = 0; i < 4; i++) body(a).use(a, Cyberware.Action.AIR_JUMP); check("two jumps in mid-air at tier 5, not four (" + bursts(Burst.Kind.JUMP) + ")", bursts(Burst.Kind.JUMP) == 2); check("a jump breaks your fall", a.fallDistance == 0); put(a, 0, 0); a.setOnGround(true);
    }

    // ---- Two players ----
    void slow() {
        fit(a, S, 5); fit(b, S, 1); for (var p : List.of(a, b)) body(p).refresh(p); put(a, 0, 0); put(b, 4, 0); dig = b.getDestroySpeed(Blocks.STONE.defaultBlockState(), base.below()); check("normal speed before", TimeSlow.speed(b) == 1 && TimeSlow.heldBy(b) == null);
        body(a).use(a, Cyberware.Action.SANDEVISTAN);
    }
    void eating() {
        check("the other player is slowed to 20% (" + TimeSlow.speed(b) + ")", Math.abs(TimeSlow.speed(b) - 0.2) < 0.02); check("the user is not", TimeSlow.speed(a) == 1 && TimeSlow.heldBy(a) == null); check("the other player knows who does it", TimeSlow.heldBy(b) != null && TimeSlow.heldBy(b).owner() == a);
        float d = b.getDestroySpeed(Blocks.STONE.defaultBlockState(), base.below()); check("digging is slowed too (" + dig + " to " + d + ")", Math.abs(d / dig - 0.2) < 0.03);
        for (var p : List.of(a, b)) { p.getFoodData().setFoodLevel(10); p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3)); p.startUsingItem(InteractionHand.MAIN_HAND); } left = b.getUseItemRemainingTicks();
    }
    void eaten() {
        check("the user has finished eating, the slowed player has not (" + a.getFoodData().getFoodLevel() + ", " + (left - b.getUseItemRemainingTicks()) + " of " + left + ")", a.getFoodData().getFoodLevel() == 15 && b.getFoodData().getFoodLevel() == 10 && Math.abs(left - b.getUseItemRemainingTicks() - 8) <= 1);
        for (var p : List.of(a, b)) { p.stopUsingItem(); p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); }
    }
    void both() { body(b).use(b, Cyberware.Action.SANDEVISTAN); }
    void bothFast() { check("with their own Sandevistan on, both run at normal speed (" + TimeSlow.speed(a) + ", " + TimeSlow.speed(b) + ")", TimeSlow.speed(a) == 1 && TimeSlow.speed(b) == 1 && TimeSlow.heldBy(b) == null); check("even a tier 1 protects against a tier 5", body(b).tier(S) == Tier.COPPER && body(a).tier(S) == Tier.NETHERITE); }
    void over() { check("everything runs normally afterwards", TimeSlow.speed(a) == 1 && TimeSlow.speed(b) == 1 && TimeSlow.find(a) == null); }
}
