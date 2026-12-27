package cntest;

import com.chromeneon.cyberware.*;
import com.chromeneon.item.AttachmentItem;
import com.chromeneon.registry.*;
import com.chromeneon.weapon.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;

/** 0.17.0: submachine gun, revolver, sniper rifle, and everything that can be fitted to a gun. */
class Stage14 {
    final Stage7 w; final ServerPlayer p; final ServerLevel level; final BlockPos base; final TreeMap<Integer, Runnable> steps = new TreeMap<>(); int now, at; boolean finished; Mob one, two, three; float health;
    static void check(String what, boolean ok) { CnTest.check(what, ok); }
    Stage14(Stage13 done) {
        w = done.w; p = done.p; level = done.level; base = done.base; w.free = false;
        then(2, () -> { w.clean(); w.at(0, -8); items(); parts(); }); then(20, this::smg); then(26, this::smgDone); then(2, this::smgLoads); then(47, this::smgLoaded);
        then(10, this::revolver); then(4, this::revolverHit); then(20, this::revolverHead); then(4, this::headHit); then(4, this::loadsSix); then(50, this::sixIn);
        then(10, this::sniper); then(4, this::pierced); then(1, this::sniperSoon); then(32, this::sniperHead); then(4, this::sniperHeadHit);
        then(10, this::fitting); then(8, this::bigReload); then(52, this::bigLoaded); then(10, this::silenced); then(4, this::silencedHit);
        then(10, this::hot); then(4, this::burning); then(10, this::cold); then(4, this::slowed); then(30, this::wire); then(40, this::shellWire); then(4, this::shellJumped);
        then(16, this::camo); then(16, this::camoStays); then(16, this::kept); then(4, () -> { w.clean(); finished = true; });
    }
    void then(int wait, Runnable what) { steps.put(at += wait, what); }
    boolean spray; int sprayed;
    void tick() { now++; w.tick(); if (spray) { int before = GunItem.loaded(p.getMainHandItem()); shoot(one, 1); if (GunItem.loaded(p.getMainHandItem()) < before) sprayed++; } if (extra.containsKey(now)) try { extra.remove(now).run(); } catch (Throwable t) { t.printStackTrace(); check("weapons extra " + now + " crashed: " + t, false); } if (steps.containsKey(now)) try { steps.get(now).run(); } catch (Throwable t) { t.printStackTrace(); check("weapons step " + now + " crashed: " + t, false); } }
    Mob husk(double x, double z) { Mob m = w.make(EntityTypes.HUSK, x, 0, z); m.setNoAi(true); m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); m.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); m.getAttribute(Attributes.ARMOR).setBaseValue(0); m.setHealth(200); return m; }
    void hold(Item gun, int rounds, Attachment... parts) { ItemStack s = new ItemStack(gun); GunItem.load(s, rounds); for (var part : parts) part.fit(s); p.getInventory().setSelectedSlot(0); p.getInventory().setItem(0, s); }
    void shoot(Entity at, double height) { var g = Gunner.of(p); g.aim(p, true); var way = at.position().add(0, height, 0).subtract(p.getEyePosition()); g.fire(p, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()))); }
    float lost(Mob m) { return 200 - m.getHealth(); }
    int carried(Item i) { int n = 0; for (int s = 0; s < p.getInventory().getContainerSize(); s++) if (p.getInventory().getItem(s).is(i)) n += p.getInventory().getItem(s).getCount(); return n; }
    Item part(Attachment a) { return ModItems.ATTACHMENTS.get(a).get(); }
    static boolean near(float a, double b, double by) { return Math.abs(a - b) <= by; }

    void items() {
        var recipes = level.getServer().getRecipeManager(); List<String> all = new ArrayList<>(List.of("smg", "revolver", "sniper", "heavy_rounds")); for (var a : Attachment.values()) if (!a.rare()) all.add(a.id());
        for (String n : all) check("blueprint for " + n, recipes.byKey(ResourceKey.create(Registries.RECIPE, com.chromeneon.ChromeNeon.id("tech_bench/" + n))).isPresent() && BuiltInRegistries.ITEM.containsKey(com.chromeneon.ChromeNeon.id(n)));
        check("heavy rounds can be made anywhere", recipes.byKey(ResourceKey.create(Registries.RECIPE, com.chromeneon.ChromeNeon.id("heavy_rounds"))).isPresent());
        check("which gun takes which rounds", Gun.SMG.ammo() == ModItems.PISTOL_ROUNDS.get() && Gun.REVOLVER.ammo() == ModItems.HEAVY_ROUNDS.get() && Gun.SNIPER.ammo() == ModItems.HEAVY_ROUNDS.get());
        for (Gun g : Gun.values()) { double steady = g.damage * g.pellets * g.magazine / ((g.magazine * g.wait + (g == Gun.SHOTGUN ? 60 : g.reload)) / 20.0); check(g + " does " + Math.round(steady * 10) / 10.0 + " a second with reloading, between 5 and 14", steady > 5 && steady < 14); }
    }
    void parts() {
        int fits = 0; for (Gun g : Gun.values()) for (var a : Attachment.values()) if (a.fits(g)) { fits++; Build b = new Build(g, List.of(a)); check(a + " changes something on " + g, a == Attachment.WRECKER ? b.damage() > 1 : a == Attachment.JAMMER ? b.chamber() == a : a == Attachment.SILENCER || a.place == Attachment.Place.CHAMBER ? b.damage() < 1 : a == Attachment.LONG_BARREL ? b.damage() > 1 : a == Attachment.FOREGRIP ? b.recoil() < 1 : a.place == Attachment.Place.MAGAZINE ? b.magazine() > g.magazine || b.reload() < g.reload : b.spread(true) < g.aimedSpread || b.spread(false) < g.spread); }
        check("something fits every gun (" + fits + " ways)", fits > 40); check("a revolver takes no big magazine", !Attachment.BIG_MAGAZINE.fits(Gun.REVOLVER)); check("the smart rifle has its own sight", !Attachment.RED_DOT.fits(Gun.SMART_RIFLE));
    }

    void smg() { one = husk(0, 2); hold(ModItems.SMG.get(), 30); p.getInventory().setItem(9, new ItemStack(ModItems.PISTOL_ROUNDS.get(), 40)); sprayed = 0; spray = true; }
    void smgDone() { spray = false; check("ten shots a second (" + sprayed + " in 26 ticks)", sprayed >= 9 && sprayed <= 14); check("2.2 damage for each hit (" + lost(one) + ")", lost(one) > sprayed * 1.2 && lost(one) <= sprayed * 2.2 + .1); }
    void smgLoads() { GunItem.load(p.getMainHandItem(), 4); Gunner.of(p).reload(p); check("it reloads", Gunner.of(p).reloading()); }
    void smgLoaded() { check("30 rounds, taken from your bag (" + GunItem.loaded(p.getMainHandItem()) + ", " + carried(ModItems.PISTOL_ROUNDS.get()) + ")", GunItem.loaded(p.getMainHandItem()) == 30 && carried(ModItems.PISTOL_ROUNDS.get()) == 14); }

    void revolver() { one.setHealth(200); hold(ModItems.REVOLVER.get(), 3); p.getInventory().setItem(9, new ItemStack(ModItems.HEAVY_ROUNDS.get(), 10)); then0(8, () -> shoot(one, 1)); }
    void then0(int in, Runnable what) { extra.put(now + in, what); } final Map<Integer, Runnable> extra = new HashMap<>();
    void revolverHit() {}
    void revolverHead() { check("a revolver round does 11 (" + lost(one) + ")", near(lost(one), 11, .3)); one.setHealth(200); shoot(one, 1.8); }
    void headHit() { check("17.6 in the head (" + lost(one) + ")", near(lost(one), 17.6, .3)); }
    void loadsSix() { GunItem.load(p.getMainHandItem(), 0); Gunner.of(p).reload(p); }
    void sixIn() { check("six rounds at once (" + GunItem.loaded(p.getMainHandItem()) + ")", GunItem.loaded(p.getMainHandItem()) == 6 && carried(ModItems.HEAVY_ROUNDS.get()) == 4); }

    void sniper() { one.setHealth(200); two = husk(0, 5); three = husk(0, 8); hold(ModItems.SNIPER.get(), 4); then0(8, () -> shoot(one, 1)); }
    void pierced() {}
    void sniperSoon() { then0(10, () -> { check("a sniper round does 20 (" + lost(one) + ")", near(lost(one), 20, .3)); check("goes through, for 14 (" + lost(two) + ")", near(lost(two), 14, .3)); check("and stops there (" + lost(three) + ")", lost(three) == 0); int had = GunItem.loaded(p.getMainHandItem()); shoot(one, 1); check("not again right away", GunItem.loaded(p.getMainHandItem()) == had); }); }
    void sniperHead() { then0(8, () -> { one.setHealth(200); shoot(one, 1.8); }); then0(12, () -> check("40 in the head (" + lost(one) + ")", near(lost(one), 40, .5))); }
    void sniperHeadHit() {}

    void fitting() {
        then0(6, () -> { w.clean(); hold(ModItems.PISTOL.get(), 12); p.getInventory().setItem(9, new ItemStack(part(Attachment.BIG_MAGAZINE), 2)); p.getInventory().setItem(10, new ItemStack(part(Attachment.QUICK_MAGAZINE))); p.getInventory().setItem(11, new ItemStack(part(Attachment.FOREGRIP))); p.getInventory().setItem(12, new ItemStack(ModItems.PISTOL_ROUNDS.get(), 40)); var g = Gunner.of(p);
            g.fit(p, 9); check("a part goes from your bag to the gun", Attachment.in(p.getMainHandItem()).equals(List.of(Attachment.BIG_MAGAZINE)) && carried(part(Attachment.BIG_MAGAZINE)) == 1); g.fit(p, 9); check("not twice", carried(part(Attachment.BIG_MAGAZINE)) == 1); check("18 rounds fit now", Build.of(p.getMainHandItem()).magazine() == 18);
            g.fit(p, 11); check("a foregrip doesn't fit a pistol", carried(part(Attachment.FOREGRIP)) == 1); g.fit(p, 12); g.fit(p, 99); g.takeOff(p, 99); g.takeOff(p, Attachment.SILENCER.ordinal()); check("nonsense is ignored", Attachment.in(p.getMainHandItem()).size() == 1);
            GunItem.load(p.getMainHandItem(), 18); g.fit(p, 10); check("a new part swaps places with the old one", Attachment.in(p.getMainHandItem()).equals(List.of(Attachment.QUICK_MAGAZINE)) && carried(part(Attachment.BIG_MAGAZINE)) == 2 && carried(part(Attachment.QUICK_MAGAZINE)) == 0); check("rounds that don't fit any more go back (" + GunItem.loaded(p.getMainHandItem()) + ", " + carried(ModItems.PISTOL_ROUNDS.get()) + ")", GunItem.loaded(p.getMainHandItem()) == 12 && carried(ModItems.PISTOL_ROUNDS.get()) == 46);
            g.takeOff(p, Attachment.QUICK_MAGAZINE.ordinal()); check("taking it off gives it back", Attachment.in(p.getMainHandItem()).isEmpty() && carried(part(Attachment.QUICK_MAGAZINE)) == 1); g.fit(p, 9); GunItem.load(p.getMainHandItem(), 0); });
    }
    void bigReload() { Gunner.of(p).reload(p); }
    void bigLoaded() { check("a big magazine loads 18 (" + GunItem.loaded(p.getMainHandItem()) + ")", GunItem.loaded(p.getMainHandItem()) == 18); }

    void silenced() { w.clean(); one = husk(0, 2); hold(ModItems.PISTOL.get(), 12, Attachment.SILENCER); then0(8, () -> shoot(one, 1)); then0(12, () -> { check("a silenced round on someone who isn't after you: 6.3 (" + lost(one) + ")", near(lost(one), 6.3, .1)); one.setHealth(200); one.setTarget(p); }); }
    void silencedHit() {}
    void hot() { then0(6, () -> shoot(one, 1)); then0(10, () -> { check("4.5 once it is after you (" + lost(one) + ")", near(lost(one), 4.5, .1)); w.clean(); one = husk(0, 2); hold(ModItems.SMG.get(), 30, Attachment.HOT_CHAMBER); }); }
    void burning() { }
    void cold() { then0(10, () -> shoot(one, 1)); then0(13, () -> { check("a Hot Chamber sets fire", one.isOnFire() && lost(one) < 2.5); one.clearFire(); }); then0(14, () -> hold(ModItems.REVOLVER.get(), 6, Attachment.COLD_CHAMBER)); }
    void slowed() { then0(20, () -> shoot(one, 1)); then0(24, () -> check("a Cold Chamber slows down", one.hasEffect(MobEffects.SLOWNESS))); }
    void wire() { then0(20, () -> { w.clean(); one = husk(0, 2); two = husk(3, 3); three = husk(3, 12); hold(ModItems.REVOLVER.get(), 6, Attachment.LIVE_WIRE); }); then0(30, () -> shoot(one, 1)); then0(34, () -> { check("a Live Wire hits for 9.35 (" + lost(one) + ")", near(lost(one), 9.35, .1)); check("and jumps to one more for 3.7 (" + lost(two) + ")", near(lost(two), 3.74, .1)); check("but no further", lost(three) == 0); }); }
    void shellWire() { one.setHealth(200); two.setHealth(200); hold(ModItems.SHOTGUN.get(), 5, Attachment.LIVE_WIRE); then0(8, () -> shoot(one, 1)); }
    void shellJumped() { then0(9, () -> { check("a whole shell only makes one spark (" + lost(two) + ")", lost(two) > 4 && lost(two) < 7); }); }

    void camo() { w.clean(); one = husk(0, 2); hold(ModItems.PISTOL.get(), 12, Attachment.SILENCER); Cyberware body = Cyberware.of(p); body.refresh(p); p.getInventory().setItem(30, new ItemStack(ModItems.IMPLANTS.get(ImplantType.OPTICAL_CAMO).get(4).get())); int slot = 0; body.fit(p, ImplantType.OPTICAL_CAMO.system, slot, 30); body.use(p, Cyberware.Action.CAMO); check("hidden", body.quiet.hidden()); then0(7, () -> shoot(one, 1)); }
    void camoStays() { Cyberware body = Cyberware.of(p); check("a silenced shot and hit keep you hidden", lost(one) > 0 && body.quiet.hidden()); hold(ModItems.PISTOL.get(), 12); then0(8, () -> shoot(one, 1)); then0(10, () -> { check("a loud one gives you away", !body.quiet.hidden()); body.remove(p, ImplantType.OPTICAL_CAMO.system, 0); }); }
    void kept() { ItemStack s = new ItemStack(ModItems.SNIPER.get()); Attachment.SILENCER.fit(s); Attachment.HOT_CHAMBER.fit(s); var ops = level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE); var back = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, s).getOrThrow()).getOrThrow(); check("a saved gun keeps its parts", Attachment.in(back).equals(List.of(Attachment.SILENCER, Attachment.HOT_CHAMBER)) && ItemStack.isSameItemSameComponents(s, back)); }
}
