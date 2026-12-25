package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.registry.*;
import com.chromeneon.weapon.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Guns and the katana, with two players. */
class Stage5 {
    final Stage4 before; final ServerLevel level; final ServerPlayer a, b; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now; boolean finished; Mob target, side; float health; final Map<ServerPlayer, float[]> spots = new HashMap<>(); Arrow arrow; int count; double flown;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }

    Stage5(Stage4 before) {
        this.before = before; a = before.a; b = before.b; level = a.level(); base = new BlockPos(a.blockPosition().getX(), 200, a.blockPosition().getZ());
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 44; z++) level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        for (var p : List.of(a, b)) { p.getInventory().clearContent(); Cyberware.of(p).refresh(p); for (var t : ImplantType.values()) Cyberware.of(p).remove(p, t.system, 0); p.getInventory().clearContent(); p.setHealth(20); back(p); p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket()); }
        steps.put(2, this::items); steps.put(20, this::pistol); steps.put(26, this::pistolHit); steps.put(28, this::tooSoon); steps.put(36, this::head); steps.put(40, this::headHit); steps.put(43, this::empty); steps.put(60, this::halfLoaded); steps.put(75, this::loadedNow);
        steps.put(80, this::shotgun); steps.put(100, this::close); steps.put(103, this::closeHit); steps.put(125, this::far); steps.put(133, this::farHit); steps.put(140, this::shells); steps.put(160, this::twoShells); steps.put(165, this::interrupted);
        steps.put(170, this::rifle); steps.put(190, this::homing); steps.put(215, this::homingHit); steps.put(216, this::rate); steps.put(238, this::rated); steps.put(240, this::pet);
        steps.put(260, this::katana); steps.put(300, this::cut); steps.put(303, this::guard); steps.put(312, this::guarded); steps.put(313, this::arrow); steps.put(322, this::arrowBack); steps.put(324, this::duel); steps.put(345, this::duelShot); steps.put(352, this::duelled); steps.put(356, this::behind); steps.put(362, this::behindHit);
        steps.put(370, this::slowed); steps.put(395, this::slowShot); steps.put(412, this::slowFlight); steps.put(414, this::bounce); steps.put(425, this::bounceShot); steps.put(429, this::bounced); steps.put(432, this::wear); steps.put(436, () -> finished = true);
    }
    /** An earlier stage let the first player die without coming back, and the game protects players who haven't. */
    static void back(ServerPlayer p) { try { var f = net.minecraft.server.network.ServerGamePacketListenerImpl.class.getDeclaredField("waitingForRespawn"); f.setAccessible(true); f.set(p.connection, false); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } }
    void tick() { now++; for (var p : List.of(a, b)) { p.doTick(); var at = spots.get(p); if (at != null) { p.absSnapTo(base.getX() + 0.5 + at[0], base.getY(), base.getZ() + 0.5 + at[1], at[2], at[3]); p.setDeltaMovement(Vec3.ZERO); } } if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("step " + now + " crashed: " + t, false); } }
    void put(ServerPlayer p, float x, float z, float yaw, float pitch) { spots.put(p, new float[] {x, z, yaw, pitch}); p.absSnapTo(base.getX() + 0.5 + x, base.getY(), base.getZ() + 0.5 + z, yaw, pitch); }
    Mob mob(EntityType<? extends Mob> type, double x, double z) { var m = type.create(level, EntitySpawnReason.COMMAND); m.setNoAi(true); m.setPersistenceRequired(); m.snapTo(base.getX() + 0.5 + x, base.getY(), base.getZ() + 0.5 + z, 180, 0); m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100); m.setHealth(100); m.getAttribute(Attributes.ARMOR).setBaseValue(0); level.addFreshEntity(m); return m; }
    void hold(ServerPlayer p, ItemStack stack) { p.setItemInHand(InteractionHand.MAIN_HAND, stack); }
    ItemStack gun(Gun g, int rounds) { var s = new ItemStack(switch (g) { case PISTOL -> ModItems.PISTOL.get(); case SHOTGUN -> ModItems.SHOTGUN.get(); case SMART_RIFLE -> ModItems.SMART_RIFLE.get(); }); GunItem.load(s, rounds); return s; }
    /** Shoots straight at a height on a mob, with a steady hand. */
    void shoot(Entity at, double height) { var g = Gunner.of(a); g.aim(a, true); var way = at.position().add(0, height, 0).subtract(a.getEyePosition()); g.fire(a, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()))); }
    int loaded() { return GunItem.loaded(a.getMainHandItem()); }
    List<Bullet> bullets() { return level.getEntitiesOfClass(Bullet.class, a.getBoundingBox().inflate(80)); }
    int carried(Item i) { int n = 0; for (int s = 0; s < a.getInventory().getContainerSize(); s++) if (a.getInventory().getItem(s).is(i)) n += a.getInventory().getItem(s).getCount(); return n; }
    void clear() { for (Mob m : level.getEntitiesOfClass(Mob.class, a.getBoundingBox().inflate(80))) m.discard(); bullets().forEach(Entity::discard); }

    void items() {
        for (String n : List.of("pistol", "shotgun", "smart_rifle", "katana", "pistol_rounds", "shotgun_shells", "smart_rounds")) {
            boolean found = level.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.chromeneon.ChromeNeon.id("tech_bench/" + n))).isPresent(); check("Tech Bench recipe for " + n, found);
            if (n.contains("_rounds") || n.contains("shells")) check("crafting recipe for " + n, level.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.chromeneon.ChromeNeon.id(n))).isPresent());
        }
        put(a, 0, 0, 0, 0); put(b, 3, -3, 0, 0); hold(a, gun(Gun.PISTOL, 0)); a.getInventory().setItem(10, new ItemStack(ModItems.PISTOL_ROUNDS.get(), 20)); GunItem.load(a.getMainHandItem(), 3);
        check("a gun can't break blocks", !a.getMainHandItem().getItem().canDestroyBlock(a.getMainHandItem(), Blocks.STONE.defaultBlockState(), level, base, a)); check("guns take Unbreaking", a.getMainHandItem().is(net.minecraft.tags.ItemTags.DURABILITY_ENCHANTABLE)); check("a katana takes sword enchantments", new ItemStack(ModItems.KATANA.get()).is(net.minecraft.tags.ItemTags.SWORDS));
        target = mob(EntityTypes.HUSK, 0, 12);
    }
    void pistol() { shoot(target, 1); check("a shot uses one round (" + loaded() + ")", loaded() == 2); check("one bullet in the air", bullets().size() == 1); }
    void pistolHit() { check("a pistol round does 5 damage (" + target.getHealth() + ")", target.getHealth() == 95); check("the bullet is gone after it hits", bullets().isEmpty()); shoot(target, 1); check("the second shot works", loaded() == 1); }
    void tooSoon() { shoot(target, 1); check("shooting faster than the gun allows is refused", loaded() == 1); }
    void head() { health = target.getHealth(); shoot(target, 1.8); }
    void headHit() { check("a headshot does 7.5 (" + (health - target.getHealth()) + ")", Math.abs(health - target.getHealth() - 7.5) < 0.01); check("the gun is empty", loaded() == 0); check("the shooter gets the credit", target.getLastHurtByMob() == a); }
    void empty() { health = target.getHealth(); shoot(target, 1); check("an empty gun starts to reload by itself", Gunner.of(a).reloading()); }
    void halfLoaded() { check("rounds only count when the magazine is in", loaded() == 0 && carried(ModItems.PISTOL_ROUNDS.get()) == 20); }
    void loadedNow() { check("the pistol holds 12 and takes them from your bag (" + loaded() + ", " + carried(ModItems.PISTOL_ROUNDS.get()) + ")", loaded() == 12 && carried(ModItems.PISTOL_ROUNDS.get()) == 8 && !Gunner.of(a).reloading()); check("nothing was shot while reloading", target.getHealth() == health); }

    void shotgun() { clear(); hold(a, gun(Gun.SHOTGUN, 5)); a.getInventory().setItem(11, new ItemStack(ModItems.SHOTGUN_SHELLS.get(), 9)); target = mob(EntityTypes.HUSK, 0, 2.5); }
    void close() { shoot(target, 1); check("seven pellets (" + bullets().size() + ")", bullets().size() == 7); check("one shell used", loaded() == 4); }
    void closeHit() { float did = 100 - target.getHealth(); check("point blank does close to 17.5 (" + did + ")", did >= 14.9 && did <= 17.6); check("and pushes back (" + (target.getZ() - base.getZ() - 0.5) + ")", target.getZ() - base.getZ() - 0.5 > 2.7 || target.getDeltaMovement().z > 0.05); clear(); target = mob(EntityTypes.HUSK, 0, 22); }
    void far() { shoot(target, 1); }
    void farHit() { float did = 100 - target.getHealth(); check("a shotgun is weak at 22 blocks (" + did + ")", did < 7); } // all seven pellets together do 6.7 there, and 17.5 up close
    void shells() { GunItem.load(a.getMainHandItem(), 0); Gunner.of(a).reload(a); check("loading shells starts", Gunner.of(a).reloading()); }
    void twoShells() { check("shells go in one at a time (" + loaded() + ")", loaded() >= 1 && loaded() <= 2); count = loaded(); shoot(target, 1); check("shooting stops the loading", !Gunner.of(a).reloading() && loaded() == count - 1); }
    void interrupted() { check("only the loaded shells were used up (" + carried(ModItems.SHOTGUN_SHELLS.get()) + ")", carried(ModItems.SHOTGUN_SHELLS.get()) == 9 - count); }

    void rifle() { clear(); hold(a, gun(Gun.SMART_RIFLE, 24)); target = mob(EntityTypes.HUSK, 3, 20); side = mob(EntityTypes.COW, -1, 20); }
    void homing() {
        Gunner.of(a).aim(a, false); check("the rifle picks the enemy, not the cow", SmartAim.find(a, 0, 0, false, null) == target); check("it can't pick someone behind you", SmartAim.find(a, 180, 0, true, null) == null);
        Gunner.of(a).fire(a, 0, 0); check("a smart round flies", bullets().size() == 1);
    }
    void homingHit() { check("the round steers into the enemy 8 degrees away (" + target.getHealth() + ")", target.getHealth() == 97); check("and leaves the cow alone", side.getHealth() == 100); }
    void rate() { count = loaded(); steps.put(now + 1, this::burst); }
    void burst() { if (now < 237) { Gunner.of(a).fire(a, 0, 0); steps.put(now + 1, this::burst); } }
    void rated() { int used = count - loaded(); check("holding the trigger shoots 5 times a second (" + used + " in a second)", used >= 5 && used <= 6); }
    void pet() { clear(); var wolf = (net.minecraft.world.entity.animal.wolf.Wolf) mob(EntityTypes.WOLF, 0, 10); wolf.tame(a); check("your own dog is never a target", SmartAim.find(a, 0, 0, false, null) == null); b.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); wolf.discard(); }

    void katana() {
        clear(); hold(a, new ItemStack(ModItems.KATANA.get())); target = mob(EntityTypes.HUSK, 0, 2);
    }
    void cut() {
        double dmg = Math.round(a.getAttributeValue(Attributes.ATTACK_DAMAGE) * 100) / 100.0, speed = Math.round(a.getAttributeValue(Attributes.ATTACK_SPEED) * 100) / 100.0; check("the katana does 7 damage, 1.8 times a second (" + dmg + ", " + speed + ")", dmg == 7 && speed == 1.8);
        a.setOnGround(true); a.attack(target); check("a cut does 7 (" + target.getHealth() + ")", Math.abs(target.getHealth() - 93) < 0.01);
    }
    void guard() { clear(); a.setHealth(20); a.damageCooldownTime = 0; a.startUsingItem(InteractionHand.MAIN_HAND); check("the use key guards", KatanaItem.guarding(a)); target = mob(EntityTypes.HUSK, 0, 2); }
    void guarded() { a.damageCooldownTime = 0; a.hurtServer(level, level.damageSources().mobAttack(target), 8); check("guarding halves a blow from the front (" + a.getHealth() + ")", Math.abs(a.getHealth() - 16) < 0.01); a.setHealth(20); a.damageCooldownTime = 0; }
    void arrow() { target.discard(); side = mob(EntityTypes.SKELETON, 0, 12); arrow = new Arrow(level, side, new ItemStack(Items.ARROW), null); arrow.setPos(side.getX(), a.getEyeY() - 0.2, side.getZ() - 1); arrow.shoot(0, 0.02, -1, 2.2F, 0); level.addFreshEntity(arrow); check("still guarding", KatanaItem.guarding(a)); }
    void arrowBack() {
        check("the arrow doesn't hurt (" + a.getHealth() + ")", a.getHealth() == 20); check("it flies back the other way, and is yours now", arrow.getOwner() == a && (arrow.getDeltaMovement().z > 0 || side.getHealth() < 100)); check("sending it back wears the blade a little (" + a.getMainHandItem().getDamageValue() + ")", a.getMainHandItem().getDamageValue() > 0);
        var goal = level.getServer().getAdvancements().get(com.chromeneon.ChromeNeon.id("main/deflect")); check("Return to Sender is given", goal != null && a.getAdvancements().getOrStartProgress(goal).isDone());
    }
    void duel() { clear(); arrow.discard(); put(b, 0, 10, 180, 0); hold(b, gun(Gun.PISTOL, 12)); b.setHealth(20); b.damageCooldownTime = 0; }
    void duelShot() { check("guard still up", KatanaItem.guarding(a)); Gunner.of(b).aim(b, true); Gunner.of(b).fire(b, 180, 0); }
    void duelled() { check("a bullet between players flies back at the shooter (" + a.getHealth() + ", " + b.getHealth() + ")", a.getHealth() == 20 && b.getHealth() < 20); a.stopUsingItem(); b.setHealth(20); b.damageCooldownTime = 0; a.damageCooldownTime = 0; a.startUsingItem(InteractionHand.MAIN_HAND); }
    void behind() { put(a, 0, 0, 180, 0); Gunner.of(b).fire(b, 180, 0); }
    void behindHit() { check("a guard doesn't cover your back (" + a.getHealth() + ")", a.getHealth() < 20); a.stopUsingItem(); a.setHealth(20); }

    void slowed() { put(a, 0, 0, 0, 0); put(b, 0, 6, 180, 0); hold(b, ItemStack.EMPTY); b.getInventory().setItem(20, new ItemStack(Stage3.implant(ImplantType.SANDEVISTAN, 5))); check("the other player fits a Sandevistan", Cyberware.of(b).fit(b, ImplantType.SANDEVISTAN.system, 0, 20)); hold(a, gun(Gun.PISTOL, 12)); }
    void slowShot() { Cyberware.of(b).refresh(b); Cyberware.of(b).use(b, Cyberware.Action.SANDEVISTAN); steps.put(now + 2, () -> { clear(); Gunner.of(a).fire(a, 0, -60); check("the slowed player can still shoot", bullets().size() == 1); flown = bullets().getFirst().position().y; }); }
    void slowFlight() { var all = bullets(); double y = all.isEmpty() ? 999 : all.getFirst().position().y - flown; check("a Sandevistan slows bullets down (" + Math.round(y * 100) / 100.0 + " blocks in 15 ticks, normally 54)", y > 3 && y < 20); Cyberware.of(b).refresh(b); clear(); }

    void bounce() { put(a, 0, 0, 0, 0); put(b, 3, -3, 0, 0); for (int z = 0; z < 20; z++) level.setBlockAndUpdate(base.offset(2, 1, z), Blocks.STONE.defaultBlockState()); hold(a, ItemStack.EMPTY); hold(a, gun(Gun.PISTOL, 12)); }
    void bounceShot() { Gunner.of(a).aim(a, true); Gunner.of(a).fire(a, -13, 0); }
    void bounced() { var all = bullets(); check("a pistol round skips off a wall at a flat angle", all.size() == 1 && all.getFirst().getDeltaMovement().x < 0); clear(); }
    void wear() { check("shooting wears the gun (" + a.getMainHandItem().getDamageValue() + ")", a.getMainHandItem().getDamageValue() == 1); var s = gun(Gun.PISTOL, 7); var copy = s.copy(); check("a gun remembers its rounds", GunItem.loaded(copy) == 7); }
}
