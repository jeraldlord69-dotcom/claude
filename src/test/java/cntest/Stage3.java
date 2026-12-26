package cntest;

import com.chromeneon.block.*;
import com.chromeneon.cyberware.*;
import com.chromeneon.entity.*;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.menu.ChairMenu;
import com.chromeneon.registry.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Implants, tiers, Humanity and slowed time, played through on a real server. */
class Stage3 {
    final ServerLevel level; ServerPlayer player; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now; boolean finished; BlockPos chair, base;
    Entity zombie, far, boss, own, other; int[] start; float health, mind;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    static Item implant(ImplantType t, int tier) { return ModItems.IMPLANTS.get(t).get(tier - 1).get(); }
    static final ImplantType K = ImplantType.KIROSHI, S = ImplantType.SANDEVISTAN; static final BodySystem EYES = BodySystem.EYES, OS = BodySystem.OPERATING_SYSTEM;
    Cyberware body() { return Cyberware.of(player); }

    Stage3(ServerPlayer p) {
        player = p; level = p.level(); base = new BlockPos(p.blockPosition().getX(), 220, p.blockPosition().getZ()); level.getServer().setDifficulty(Difficulty.NORMAL, true);
        for (int x = -30; x <= 30; x++) for (int z = -6; z <= 6; z++) level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        chair = base.offset(-3, 0, 2); p.teleportTo(base.getX() + 0.5, 220, base.getZ() + 0.5); p.setGameMode(GameType.SURVIVAL); p.getInventory().clearContent();
        steps.put(1, this::stats); steps.put(3, this::standing); steps.put(5, this::surgery); steps.put(40, this::swap); steps.put(60, this::scan); steps.put(75, this::scanAgain); steps.put(80, this::night); steps.put(110, this::nightOff);
        steps.put(130, this::slowStart); steps.put(140, () -> start = ticks()); steps.put(200, this::slowed); steps.put(400, this::slowOver); steps.put(410, this::early); steps.put(420, this::switchedOff); steps.put(425, () -> check("it stays off (" + body().slowWait + ")", body().slowLeft == 0 && TimeSlow.find(player) == null)); steps.put(430, this::saving); steps.put(455, this::madness); steps.put(555, this::cure); steps.put(565, this::death); steps.put(575, () -> finished = true);
    }
    void tick() { now++; player.doTick(); if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("no crash in step " + now + ": " + t, false); } }

    void stats() {
        boolean better = true; for (int i = 1; i < 5; i++) { Tier a = Tier.values()[i - 1], b = Tier.values()[i];
            better &= Stats.scanRange(b) > Stats.scanRange(a) && Stats.scanCooldown(b) < Stats.scanCooldown(a) && Stats.scanTime(b) > Stats.scanTime(a) && Stats.nightVision(b) > Stats.nightVision(a) && Stats.strain(K, b) < Stats.strain(K, a)
                    && Stats.worldSpeed(b) < Stats.worldSpeed(a) && Stats.slowTime(b) > Stats.slowTime(a) && Stats.slowCooldown(b) < Stats.slowCooldown(a) && Stats.slowReach(b) > Stats.slowReach(a) && Stats.slowCost(b) < Stats.slowCost(a) && Stats.runBonus(b) > Stats.runBonus(a) && Stats.strain(S, b) < Stats.strain(S, a)
                    && Stats.jumpHeight(b) > Stats.jumpHeight(a) && Stats.softLanding(b) > Stats.softLanding(a) && Stats.fallLimit(b) > Stats.fallLimit(a) && Stats.jumpHunger(b) < Stats.jumpHunger(a) && Stats.punchDamage(b) > Stats.punchDamage(a) && Stats.punchSpeed(b) > Stats.punchSpeed(a) && Stats.punchKnockback(b) > Stats.punchKnockback(a) && Stats.waveReach(b) > Stats.waveReach(a)
                    && Stats.bladeDamage(b) > Stats.bladeDamage(a) && Stats.bladeSpeed(b) > Stats.bladeSpeed(a) && Stats.bleedTime(b) > Stats.bleedTime(a) && Stats.leapRange(b) > Stats.leapRange(a) && Stats.leapCooldown(b) < Stats.leapCooldown(a); for (ImplantType t : ImplantType.values()) if (!t.unique()) better &= Stats.strain(t, b) < Stats.strain(t, a); }
        check("every tier beats the one below in every number", better); check("starts with full Humanity and no implants", body().humanity == 100 && body().limit() == 100 && !body().hasAny());
        for (var action : Cyberware.Action.values()) body().use(player, action); check("keys do nothing without implants", level.getEntitiesOfClass(ScanPulse.class, player.getBoundingBox().inflate(9)).isEmpty() && TimeSlow.find(player) == null);
    }
    void standing() {
        player.getInventory().setItem(3, new ItemStack(implant(K, 2))); player.getInventory().setItem(4, new ItemStack(implant(S, 1))); player.getInventory().setItem(5, new ItemStack(implant(K, 5)));
        check("no surgery while standing", !new ChairMenu(9).clickMenuButton(player, ChairMenu.fitButton(EYES, 0, 3)));
        var s = ModBlocks.RIPPERDOC_CHAIR.get().defaultBlockState().setValue(RipperdocChairBlock.FACING, Direction.NORTH); level.setBlockAndUpdate(chair, s); s.getBlock().setPlacedBy(level, chair, s, player, ItemStack.EMPTY); ChairSeat.sit(level, chair, s, player);
    }
    void surgery() {
        var menu = new ChairMenu(9); float before = player.getHealth(); check("seated", player.getVehicle() instanceof ChairSeat);
        check("eyes don't fit in the operating system slot", !menu.clickMenuButton(player, ChairMenu.fitButton(OS, 0, 3))); check("nonsense numbers are refused", !menu.clickMenuButton(player, 999999) && !menu.clickMenuButton(player, -5) && !menu.clickMenuButton(player, ChairMenu.fitButton(EYES, 1, 3)) && !menu.clickMenuButton(player, ChairMenu.fitButton(EYES, 0, 200)));
        check("tier 2 eyes fitted", menu.clickMenuButton(player, ChairMenu.fitButton(EYES, 0, 3)) && body().tier(K) == Tier.IRON && player.getInventory().getItem(3).isEmpty());
        check("Humanity limit drops by the strain (" + body().limit() + ")", body().limit() == 100 - 11 && body().humanity == 89); check("surgery costs 2 hearts (" + before + " to " + player.getHealth() + ")", player.getHealth() == before - 4);
    }
    void swap() {
        var menu = new ChairMenu(9); player.setHealth(2); check("upgrade swaps and gives the old pair back", menu.clickMenuButton(player, ChairMenu.fitButton(EYES, 0, 5)) && body().tier(K) == Tier.NETHERITE && Stage2count(implant(K, 2)) == 1 && body().limit() == 92);
        check("surgery never kills (" + player.getHealth() + ")", player.getHealth() >= 1); player.setHealth(20); player.damageCooldownTime = 0;
        check("no goal for only carrying a Sandevistan", !goal()); check("Sandevistan fitted", menu.clickMenuButton(player, ChairMenu.fitButton(OS, 0, 4)) && body().tier(S) == Tier.COPPER && body().limit() == 52); check("fitting it gives the goal", goal()); check("taking it out returns it", menu.clickMenuButton(player, ChairMenu.removeButton(OS, 0)) && body().tier(S) == null && Stage2count(implant(S, 1)) == 1 && body().limit() == 92);
        player.getInventory().setItem(8, new ItemStack(implant(S, 5))); menu.clickMenuButton(player, ChairMenu.fitButton(OS, 0, 8)); check("tier 5 Sandevistan fitted", body().tier(S) == Tier.NETHERITE && body().limit() == 64); player.stopRiding(); player.setHealth(20);
    }
    boolean goal() { return player.getAdvancements().getOrStartProgress(level.getServer().getAdvancements().get(Identifier.parse("chromeneon:main/sandevistan"))).isDone(); }
    int Stage2count(Item i) { return player.getInventory().getNonEquipmentItems().stream().filter(x -> x.is(i)).mapToInt(ItemStack::getCount).sum(); }
    List<ScanPulse> pulses() { return level.getEntitiesOfClass(ScanPulse.class, player.getBoundingBox().inflate(9)); }
    void scan() { player.teleportTo(base.getX() + 0.5, 220, base.getZ() + 0.5); body().use(player, Cyberware.Action.SCAN); check("one scan wave, 32 blocks at tier 5", pulses().size() == 1 && pulses().getFirst().range() == 32); var p = pulses().getFirst(); boolean ok = true; for (float d : new float[] {0, 1, 8, 20, 31.9F}) ok &= Math.abs(p.radius(p.arrival(d)) - d) < 0.06F; check("wave reaches each distance on time", ok);
        body().use(player, Cyberware.Action.SCAN); check("second scan has to wait", pulses().size() == 1); }
    void scanAgain() { check("still waiting (" + body().scanWait + ")", body().scanWait > 0 && body().scanWait < 50); }
    void night() { body().use(player, Cyberware.Action.NIGHT_VISION); check("night vision turns on", body().nightVision); }
    void nightOff() { check("night vision effect is there", player.hasEffect(MobEffects.NIGHT_VISION)); body().use(player, Cyberware.Action.NIGHT_VISION); check("and goes away", !player.hasEffect(MobEffects.NIGHT_VISION));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600)); body().use(player, Cyberware.Action.NIGHT_VISION); body().use(player, Cyberware.Action.NIGHT_VISION); check("a potion of night vision is left alone", player.hasEffect(MobEffects.NIGHT_VISION)); player.removeEffect(MobEffects.NIGHT_VISION); }
    Entity spawn(String id, double x) { var e = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).create(level, EntitySpawnReason.COMMAND); e.setPos(player.getX() + x, 220, player.getZ() + 3); if (e instanceof Mob m) { m.setNoAi(true); m.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 9999)); } level.addFreshEntity(e); return e; }
    Entity arrow(Entity owner) { var a = new Arrow(level, player.getX(), 225, player.getZ() - 3, new ItemStack(Items.ARROW), null); a.setOwner(owner); a.setNoGravity(true); a.setDeltaMovement(0.02, 0, 0); level.addFreshEntity(a); return a; }
    int[] ticks() { return new int[] {zombie.tickCount, far.tickCount, boss.tickCount, own.tickCount, other.tickCount}; }
    void slowStart() {
        zombie = spawn("zombie", 3); far = spawn("zombie", 27); boss = spawn("elder_guardian", -6); own = arrow(player); other = arrow(zombie); mind = body().humanity; body().use(player, Cyberware.Action.SANDEVISTAN);
        check("one press switches the Sandevistan on", TimeSlow.find(player) != null && body().slowLeft == 260); check("you run 30% faster", Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) / 0.1 - 1.3) < 0.01);
        ((LivingEntity) zombie).hurtServer(level, level.damageSources().playerAttack(player), 1); ((LivingEntity) zombie).damageCooldownTime = 20;
    }
    void slowed() {
        int[] n = ticks(); double[] s = new double[5]; for (int i = 0; i < 5; i++) s[i] = (n[i] - start[i]) / 60.0; System.out.printf("[CNTEST] INFO speeds: zombie %.2f, far zombie %.2f, boss %.2f, own arrow %.2f, other arrow %.2f%n", s[0], s[1], s[2], s[3], s[4]);
        check("mobs near you run at 20%", Math.abs(s[0] - 0.2) < 0.03); check("mobs out of reach are not slowed", s[1] == 1); check("bosses only slow to 70%", Math.abs(s[2] - 0.7) < 0.03); check("your own arrows are not slowed", s[3] == 1); check("other arrows are", Math.abs(s[4] - 0.2) < 0.03);
        check("slowed mobs can be hit again at normal pace", ((LivingEntity) zombie).damageCooldownTime == 0);
    }
    void slowOver() {
check("stops by itself after 13 seconds, then waits 40 (" + body().slowWait + ")", TimeSlow.find(player) == null && body().slowLeft == 0 && body().slowWait > 780 && body().slowWait <= 800);
        check("a full use cost 6 Humanity (" + mind + " to " + body().humanity + ")", Math.abs(mind - 6 - body().humanity) < 0.1); int a = zombie.tickCount; zombie.tickCount = a; start = ticks();
        check("speed boost is gone", Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.1) < 0.001); body().use(player, Cyberware.Action.SANDEVISTAN); check("can't switch it on during the cooldown", TimeSlow.find(player) == null);
    }
    void early() {
        check("everything runs normally again", zombie.tickCount - start[0] == 10); body().refresh(player); body().use(player, Cyberware.Action.SANDEVISTAN); check("starts again after a refresh", TimeSlow.find(player) != null); mind = body().humanity;
    }
    void switchedOff() {
        body().use(player, Cyberware.Action.SANDEVISTAN); check("a second press switches it off, and the wait is shorter (" + body().slowWait + ")", TimeSlow.find(player) == null && body().slowLeft == 0 && body().slowWait == 320);
        check("only the time used was paid for (" + mind + " to " + body().humanity + ")", Math.abs(mind - 6 * 10 / 260F - body().humanity) < 0.01);
        body().use(player, Cyberware.Action.SANDEVISTAN); check("then it has to cool down", TimeSlow.find(player) == null); for (Entity e : List.of(zombie, far, boss, own, other)) e.discard();
    }
    void saving() {
        var tag = body().write(player.registryAccess()); var copy = new Cyberware(); copy.read(tag, player.registryAccess()); check("saving keeps everything", copy.tier(K) == Tier.NETHERITE && copy.tier(S) == Tier.NETHERITE && copy.humanity == body().humanity && copy.slowWait == body().slowWait && copy.slowWait > 0 && copy.limit() == body().limit());
        body().changeHumanity(player, 20 - body().humanity); player.stopSleepInBed(false, true); check("getting out of bed early restores nothing", body().humanity < 21); player.stopSleepInBed(false, false); check("a night's sleep restores 30 (" + body().humanity + ")", Math.abs(body().humanity - 50) < 0.5);
    }
    void madness() { check("the empty field is cleaned up", level.getEntitiesOfClass(TimeField.class, player.getBoundingBox().inflate(9)).isEmpty()); player.setHealth(20); player.damageCooldownTime = 0; body().changeHumanity(player, -500); check("no Humanity means cyberpsychosis", body().psychosis && body().humanity == 0); health = player.getHealth(); body().slowWait = 0; body().use(player, Cyberware.Action.SANDEVISTAN); check("no Sandevistan while your mind is gone", TimeSlow.find(player) == null); }
    void cure() {
        System.out.println("[CNTEST] INFO health after 5 s of cyberpsychosis: " + player.getHealth()); check("it hurts, but slowly", player.getHealth() <= health - 2 && player.getHealth() >= health - 4); check("it doesn't heal by itself", body().psychosis && body().humanity == 0);
        var stack = new ItemStack(ModItems.NEUROBLOCKER.get(), 3); stack.getItem().finishUsingItem(stack, level, player); check("a Neuroblocker cures it and is used up (" + body().humanity + ")", !body().psychosis && body().humanity == 40 && stack.getCount() == 2);
    }
    void death() {
        player.hurtServer(level, level.damageSources().generic(), 1000); check("died", player.isDeadOrDying()); player = level.getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        check("implants survive death, Humanity starts fresh (" + body().humanity + ")", body().tier(K) == Tier.NETHERITE && body().tier(S) == Tier.NETHERITE && body().humanity == 64 && body().slowWait == 0 && body().slowLeft == 0);
    }
}
