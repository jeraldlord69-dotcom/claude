package com.chromeneon.cyberware;

import com.chromeneon.ChromeNeon;
import com.chromeneon.entity.Burst;
import com.chromeneon.entity.ScanPulse;
import com.chromeneon.entity.TimeField;
import com.chromeneon.item.AugmentItem;
import com.chromeneon.item.ImplantItem;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Gunner;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;

/**
 * One player's implants, Humanity and timers. The server owns the real copy and saves it with the player;
 * each player's own game gets a copy to draw the HUD and the Ripperdoc screen from.
 */
public final class Cyberware {
    /** What a player can switch on with a key. */
    public enum Action { SCAN, NIGHT_VISION, SANDEVISTAN, BLADES, AIR_JUMP, LEFT_PUNCH, PUMP, DODGE, CAMO, HIGH_JUMP, NEXT_HACK, ROCKET, SLIDE, STRIKE }

    private static final String SAVE_KEY = "chromeneon_cyberware";
    private static final Identifier RUN_BONUS = ChromeNeon.id("sandevistan");
    private static final ResourceKey<DamageType> PSYCHOSIS_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ChromeNeon.id("cyberpsychosis"));
    private static final ResourceKey<DamageType> SURGERY_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ChromeNeon.id("surgery"));
    private static final int NIGHT_EFFECT_TICKS = 260; // kept above 10 seconds, because the game makes shorter night vision flicker

    private record Loaded(ServerPlayer player, Cyberware data) {}
    private static final Map<UUID, Loaded> LOADED = new HashMap<>();
    /** The copy shown to the player at this computer. */
    public static Cyberware shown = new Cyberware();

    /** On this computer: the jump key is still down from a jump in mid-air. */
    public static boolean jumpedInAir;

    private final Map<BodySystem, ItemStack[]> implants = new EnumMap<>(BodySystem.class);
    public float humanity = Stats.FULL_HUMANITY;
    public boolean psychosis;
    public boolean nightVision;
    public float nightCharge; // seconds left
    public int scanWait, slowWait, slowWaitFull; // ticks until the implant is ready again
    public int slowLeft;                         // ticks of slowed time left, 0 while the Sandevistan is off. With an Endless Loop it never goes down
    private int slowUsed;                        // ticks since it was switched on
    public boolean bladesOut;
    public int leapWait;
    public int rageLeft;                         // ticks of Berserk left. It rests with slowWait, like a Sandevistan
    /** Ticks until each of the other implants is ready again, and ticks left of what is running now. */
    public final Map<ImplantType, Integer> waits = new EnumMap<>(ImplantType.class), running = new EnumMap<>(ImplantType.class);
    /** What a Cyberdeck has left to work with, and which of its slotted quickhacks it is set to. */
    public float ram;
    public int hack;
    int queued;                                  // quickhacks that wait to go through
    int airJumps;                                // since the last time on the ground
    final Combat combat = new Combat(this);
    public final Quiet quiet = new Quiet(this);
    /** Your level, attributes, perks, skills and Street Cred. */
    public final Skills skills = new Skills(this);
    /** The mind on the shard you carry, if you do. */
    public final Guest guest = new Guest(this);
    private Look sentLook;
    private boolean slowing; // the Sandevistan, until stopSlow has tidied up after it
    private int age, sentHumanity = -1;
    boolean changed = true;

    public Cyberware() {
        for (BodySystem system : BodySystem.values()) {
            ItemStack[] slots = new ItemStack[system.slots + 1]; // the last one only counts with a perk that opens it
            Arrays.fill(slots, ItemStack.EMPTY);
            implants.put(system, slots);
        }
    }

    // ---- Reading -----------------------------------------------------------------------------------------------------

    public static Cyberware of(ServerPlayer player) {
        Loaded known = LOADED.get(player.getUUID());
        if (known == null || known.player != player) { // someone new, or a fresh body after dying
            known = new Loaded(player, new Cyberware());
            known.data.read(player.getPersistentData().getCompoundOrEmpty(SAVE_KEY), player.registryAccess());
            LOADED.put(player.getUUID(), known);
        }
        return known.data;
    }

    public ItemStack get(BodySystem system, int slot) { return implants.get(system)[slot]; }

    /** The fitted implant of this kind, or an empty stack. */
    public ItemStack fitted(ImplantType type) {
        for (ItemStack stack : implants.get(type.system)) if (stack.getItem() instanceof ImplantItem implant && implant.type == type) return stack;
        return ItemStack.EMPTY;
    }

    /** The tier this implant works at if it is fitted, or null. */
    public Tier tier(ImplantType type) {
        ItemStack stack = fitted(type);
        if (!(stack.getItem() instanceof ImplantItem implant)) return null;
        return implant.tier != Tier.NETHERITE && Augment.in(stack).contains(Augment.CRACKED_FIRMWARE) ? Tier.values()[implant.tier.ordinal() + 1] : implant.tier;
    }

    // ---- Augments ----------------------------------------------------------------------------------------------------

    public boolean has(ImplantType type, Augment augment) { return Augment.in(fitted(type)).contains(augment); }

    /** How many of your implants have this one. */
    public int count(Augment augment) {
        int found = 0;
        for (ItemStack[] slots : implants.values()) for (ItemStack stack : slots) if (Augment.in(stack).contains(augment)) found++;
        return found;
    }

    /** What is left of an implant's waiting time. */
    public float restPart(ImplantType type) {
        return (has(type, Augment.OVERCLOCK) ? Augment.OVERCLOCK_REST : 1) * (has(type, Augment.QUICK_RELAY) ? Augment.RELAY_REST : 1) * (has(type, Augment.BIG_WARHEAD) ? Augment.WARHEAD_REST : 1) * skills.perk.restPart();
    }

    /** How much longer an implant keeps going. */
    public float lasting(ImplantType type) { return skills.perk.lasting() * (has(type, Augment.LONG_COIL) ? Augment.COIL_TIME : 1) * (has(type, Augment.REDLINE) ? Augment.REDLINE_TIME : 1); }
    /** How much more it heals. */
    float healing(ImplantType type) { return skills.perk.power(type) * (has(type, Augment.BLOOD_DEBT) ? Augment.DEBT_HEAL : 1); }
    /** How much harder implanted arms hit. */
    public float edge(ImplantType type) { return skills.perk.power(type) + (has(type, Augment.BLOOD_EDGE) ? Augment.BLOOD_POWER : 0) + (has(type, Augment.FINE_EDGE) ? Augment.FINE_POWER : 0); }
    /** What is left of recoil and spread. */
    public float recoil() { return Stats.recoilLeft(tier(ImplantType.SHOCK_ABSORBER)) * (count(Augment.STEADY_GRIP) > 0 ? Augment.GRIP_LEFT : 1) * skills.perk.recoil(); }
    /** How far away enemies are outlined. */
    public int outlines() { return tier(ImplantType.KIROSHI) == null ? 0 : Stats.scanRange(tier(ImplantType.KIROSHI)) + (has(ImplantType.KIROSHI, Augment.WIDE_LENS) ? Augment.LENS_RANGE : 0); }

    /** The full waiting time of an implant, with everything that is slotted into it. */
    public int fullRest(ImplantType type, Tier tier) { return Math.round(Stats.rest(type, tier) * restPart(type)); }
    public int scanRest() { return Math.round(Stats.scanCooldown(tier(ImplantType.KIROSHI)) * restPart(ImplantType.KIROSHI)); }
    public int leapRest() { return Math.round(Stats.leapCooldown(tier(ImplantType.MANTIS_BLADES)) * restPart(ImplantType.MANTIS_BLADES)); }
    public int slowTime() { return tier(ImplantType.SANDEVISTAN) == null ? 1 : Math.round(Stats.slowTime(tier(ImplantType.SANDEVISTAN)) * lasting(ImplantType.SANDEVISTAN)); }
    public int rageTime() { return tier(ImplantType.BERSERK) == null ? 1 : Math.round(Stats.rageTime(tier(ImplantType.BERSERK)) * lasting(ImplantType.BERSERK)); }
    public int camoTime() { return tier(ImplantType.OPTICAL_CAMO) == null ? 1 : Math.round(skills.perk.camoTime() * Stats.camoTime(tier(ImplantType.OPTICAL_CAMO)) * lasting(ImplantType.OPTICAL_CAMO)); }
    /** With an Endless Loop: ticks of normal time left, before it starts to cost you health. */
    public int freeTime() { return Math.max(0, slowTime() - slowUsed); }
    public boolean endless() { return has(ImplantType.SANDEVISTAN, Augment.ENDLESS_LOOP); }

    /** The price of an augment, straight from your health. Armour doesn't help, and it never takes the last half heart. Says whether you could pay all of it. */
    static boolean pay(ServerPlayer player, float health) {
        if (player.getAbilities().invulnerable) return true;
        float left = player.getHealth() - health;
        player.setHealth(Math.max(Math.min(player.getHealth(), 1), left));
        return left >= 1;
    }

    /** Called whenever an implant with a waiting time is used. */
    void used(ServerPlayer player, ImplantType type) {
        if (has(type, Augment.OVERCLOCK)) pay(player, Augment.OVERCLOCK_PRICE);
        if (type.system == BodySystem.OPERATING_SYSTEM) skills.perk.used(player);
    }

    public boolean hasAny() {
        return implants.values().stream().flatMap(Arrays::stream).anyMatch(s -> !s.isEmpty());
    }

    private static int strain(ItemStack stack) { return ImplantItem.strain(stack); }

    /** The most Humanity you can have with these implants. */
    public int limit() {
        int raw = Stats.FULL_HUMANITY + skills.perk.humanity() - strain();
        return Math.clamp(raw, skills.perk.beyond() > 0 ? Stats.LOWEST_LIMIT : 0, Stats.FULL_HUMANITY);
    }

    /** The strain of everything you have fitted. */
    private int strain() {
        float all = 0;
        for (BodySystem system : BodySystem.values()) for (ItemStack stack : implants.get(system)) all += strain(system, stack);
        return Math.round(all) + (guest.carried ? Guest.STRAIN : 0);
    }
    /** Whether your body can hold this much more strain. */
    boolean roomFor(int more) { return Stats.FULL_HUMANITY + skills.perk.humanity() - strain() - more >= Stats.LOWEST_LIMIT - skills.perk.beyond(); }
    private float strain(BodySystem system, ItemStack stack) { return strain(stack) * skills.perk.strain(system); }

    /** How far an Edgerunner has gone past what a body can take. */
    public int over() { return skills.perk.beyond() == 0 ? 0 : Math.max(0, Stats.LOWEST_LIMIT - (Stats.FULL_HUMANITY + skills.perk.humanity() - strain())); }

    /** How many slots you can use in this part of the body. Some perks open one more. */
    public int slots(BodySystem system) { return system.slots + skills.perk.room(system); }
    boolean full(BodySystem system) {
        for (int i = 0; i < system.slots; i++) if (get(system, i).isEmpty()) return false;
        return true;
    }
    boolean everySystem() { return implants.values().stream().allMatch(slots -> Arrays.stream(slots).anyMatch(stack -> !stack.isEmpty())); }

    /** After giving a perk back: takes out what no longer has a slot, or what your body can't hold without it. */
    void settle(ServerPlayer player) {
        for (BodySystem system : BodySystem.values()) for (int i = slots(system); i < implants.get(system).length; i++) out(player, system, i);
        for (int guard = 0; guard < 30 && Stats.FULL_HUMANITY + skills.perk.humanity() - strain() < Stats.LOWEST_LIMIT - skills.perk.beyond(); guard++) {
            BodySystem worst = null;
            int at = 0;
            for (BodySystem system : BodySystem.values()) for (int i = 0; i < slots(system); i++) if (!get(system, i).isEmpty() && (worst == null || strain(system, get(system, i)) < strain(worst, get(worst, at)))) {
                worst = system;
                at = i;
            }
            if (worst == null) return;
            out(player, worst, at);
        }
    }

    private void out(ServerPlayer player, BodySystem system, int slot) {
        ItemStack stack = get(system, slot);
        if (stack.isEmpty()) return;
        implants.get(system)[slot] = ItemStack.EMPTY;
        giveBack(player, stack);
        if (tier(ImplantType.KIROSHI) == null) setNightVision(player, false);
        if (tier(ImplantType.MANTIS_BLADES) == null) bladesOut = false;
        quiet.removed(player);
        stopSlow(player);
    }

    /** What your limit would become with this implant in this slot. */
    public int limitWith(BodySystem system, int slot, ItemStack stack) {
        int all = Math.round(strain() - strain(system, get(system, slot)) + strain(system, stack));
        return Math.min(Stats.FULL_HUMANITY, Stats.FULL_HUMANITY + skills.perk.humanity() - all);
    }

    /** Whether this implant may go in this slot. */
    public boolean fits(BodySystem system, int slot, ItemStack stack) {
        if (slot < 0 || slot >= slots(system) || !(stack.getItem() instanceof ImplantItem implant) || implant.type.system != system) return false;
        ItemStack[] slots = implants.get(system);
        for (int i = 0; i < slots.length; i++) if (i != slot && slots[i].getItem() instanceof ImplantItem other && other.type == implant.type) return false;
        return limitWith(system, slot, stack) >= Stats.LOWEST_LIMIT - skills.perk.beyond();
    }

    // ---- Saving and sending ------------------------------------------------------------------------------------------

    public CompoundTag write(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        implants.forEach((system, slots) -> {
            for (int i = 0; i < slots.length; i++) {
                String key = system.name() + i;
                if (!slots[i].isEmpty()) ItemStack.CODEC.encodeStart(ops, slots[i]).ifSuccess(saved -> tag.put(key, saved));
            }
        });
        tag.putFloat("humanity", humanity);
        tag.putBoolean("psychosis", psychosis);
        tag.putBoolean("night", nightVision);
        tag.putFloat("charge", nightCharge);
        tag.putInt("scan_wait", scanWait);
        tag.putInt("slow_left", slowLeft);
        tag.putInt("slow_used", slowUsed);
        tag.putInt("slow_wait", slowWait);
        tag.putInt("slow_wait_full", slowWaitFull);
        tag.putBoolean("blades", bladesOut);
        tag.putInt("leap_wait", leapWait);
        tag.putInt("rage_left", rageLeft);
        tag.putFloat("ram", ram);
        tag.putInt("hack", hack);
        tag.putBoolean("slotted_hacks", true);
        tag.put("skills", skills.write());
        tag.put("guest", guest.write());
        waits.forEach((type, ticks) -> tag.putInt("wait_" + type.id(), ticks));
        running.forEach((type, ticks) -> tag.putInt("left_" + type.id(), ticks));
        return tag;
    }

    public void read(CompoundTag tag, HolderLookup.Provider registries) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        implants.forEach((system, slots) -> {
            for (int i = 0; i < slots.length; i++) {
                var saved = tag.get(system.name() + i);
                slots[i] = saved == null ? ItemStack.EMPTY : ItemStack.CODEC.parse(ops, saved).result().orElse(ItemStack.EMPTY);
            }
        });
        humanity = tag.getFloatOr("humanity", Stats.FULL_HUMANITY);
        psychosis = tag.getBooleanOr("psychosis", false);
        nightVision = tag.getBooleanOr("night", false);
        nightCharge = tag.getFloatOr("charge", 0);
        scanWait = tag.getIntOr("scan_wait", 0);
        slowLeft = tag.getIntOr("slow_left", 0);
        slowing = slowLeft > 0;
        slowUsed = tag.getIntOr("slow_used", 0);
        slowWait = tag.getIntOr("slow_wait", 0);
        slowWaitFull = tag.getIntOr("slow_wait_full", 0);
        bladesOut = tag.getBooleanOr("blades", false);
        leapWait = tag.getIntOr("leap_wait", 0);
        rageLeft = tag.getIntOr("rage_left", 0);
        ram = tag.getFloatOr("ram", 0);
        hack = tag.getIntOr("hack", 0);
        skills.read(tag.getCompoundOrEmpty("skills"));
        guest.read(tag.getCompoundOrEmpty("guest"));
        ItemStack deck = fitted(ImplantType.CYBERDECK);
        if (!deck.isEmpty() && !tag.getBooleanOr("slotted_hacks", false) && !deck.has(com.chromeneon.registry.ModData.HACKS.get())) { // a deck from before 0.13.0 keeps the hacks it had
            int tier = ((ImplantItem) deck.getItem()).tier.number();
            Hack.put(deck, java.util.stream.Stream.of(Hack.OVERHEAT, Hack.SHORT_CIRCUIT, Hack.REBOOT_OPTICS, Hack.CONTAGION, Hack.CYBERPSYCHOSIS).filter(known -> known.from <= tier).toList());
        }
        for (ImplantType type : ImplantType.values()) {
            put(waits, type, tag.getIntOr("wait_" + type.id(), 0));
            put(running, type, tag.getIntOr("left_" + type.id(), 0));
        }
    }

    private static void put(Map<ImplantType, Integer> map, ImplantType type, int ticks) {
        if (ticks > 0) map.put(type, ticks);
        else map.remove(type);
    }

    public int waiting(ImplantType type) { return waits.getOrDefault(type, 0); }
    public int left(ImplantType type) { return running.getOrDefault(type, 0); }
    /** Starts the waiting time of an implant. */
    void rest(ImplantType type, Tier tier) { rest(type, fullRest(type, tier)); }
    void rest(ImplantType type, int ticks) { put(waits, type, ticks); changed = true; }
    void run(ImplantType type, int ticks) { put(running, type, ticks); changed = true; }

    /** Takes time off everything that is still resting. */
    void hurry(int ticks) {
        slowWait = Math.max(0, slowWait - ticks);
        scanWait = Math.max(0, scanWait - ticks);
        leapWait = Math.max(0, leapWait - ticks);
        for (ImplantType type : List.copyOf(waits.keySet())) put(waits, type, waiting(type) - ticks);
        changed = true;
    }

    /** Everything is ready at once and your deck is full, apart from the Second Heart: nobody gets that one back so easily. */
    void wake() {
        slowWait = scanWait = leapWait = 0;
        waits.keySet().removeIf(type -> type != ImplantType.SECOND_HEART);
        ram = ramLimit();
        changed = true;
    }

    /** Takes a part of its waiting time off one implant. */
    void hurry(ImplantType type, float part) {
        if (waiting(type) == 0) return;
        put(waits, type, Math.round(waiting(type) - fullRest(type, tier(type) == null ? Tier.COPPER : tier(type)) * part));
        changed = true;
    }

    private static void countDown(Map<ImplantType, Integer> map) {
        map.replaceAll((type, ticks) -> ticks - 1);
        map.values().removeIf(ticks -> ticks <= 0);
    }

    private void save(ServerPlayer player) {
        CompoundTag tag = write(player.registryAccess());
        player.getPersistentData().put(SAVE_KEY, tag);
        if (player.connection != null) Network.show(player, tag);
        Look look = Look.of(this);
        if (!look.equals(sentLook)) Network.look(player, sentLook = look);
        sentHumanity = (int) humanity;
        changed = false;
    }

    // ---- The Ripperdoc Chair -----------------------------------------------------------------------------------------

    /** Fits an implant from the player's inventory. Whatever was in the slot goes back to them. */
    public boolean fit(ServerPlayer player, BodySystem system, int slot, int inventoryIndex) {
        var inventory = player.getInventory();
        if (inventoryIndex < 0 || inventoryIndex >= inventory.getContainerSize()) return false;
        ItemStack stack = inventory.getItem(inventoryIndex);
        if (!fits(system, slot, stack)) return false;
        ItemStack old = get(system, slot);
        implants.get(system)[slot] = stack.split(1);
        giveBack(player, old);
        if (tier(ImplantType.KIROSHI) != null) nightCharge = Math.min(Stats.nightVision(tier(ImplantType.KIROSHI)), Math.max(nightCharge, 10));
        operated(player, ModSounds.IMPLANT_FIT.get());
        giveGoals(player);
        return true;
    }

    public boolean remove(ServerPlayer player, BodySystem system, int slot) {
        if (slot < 0 || slot >= slots(system) || get(system, slot).isEmpty()) return false;
        giveBack(player, get(system, slot));
        implants.get(system)[slot] = ItemStack.EMPTY;
        operated(player, ModSounds.IMPLANT_REMOVE.get());
        return true;
    }

    /** Whether this augment can go into the implant in this slot, in this place. A taken place swaps. */
    public boolean slots(BodySystem system, int slot, int place, ItemStack stack) {
        if (slot < 0 || slot >= slots(system) || place < 0 || !(stack.getItem() instanceof AugmentItem item)) return false;
        ItemStack implant = get(system, slot);
        if (place >= Augment.slots(implant) || !item.augment.fits(implant)) return false;
        var inside = Augment.in(implant);
        return limit() - item.augment.strain() + (place < inside.size() ? inside.get(place).strain() : 0) >= Stats.LOWEST_LIMIT;
    }

    /** Slots an augment from the player's inventory into a fitted implant. */
    public boolean slotIn(ServerPlayer player, BodySystem system, int slot, int place, int inventoryIndex) {
        var inventory = player.getInventory();
        if (inventoryIndex < 0 || inventoryIndex >= inventory.getContainerSize()) return false;
        ItemStack stack = inventory.getItem(inventoryIndex);
        if (!slots(system, slot, place, stack)) return false;
        Augment augment = ((AugmentItem) stack.getItem()).augment;
        List<Augment> inside = new ArrayList<>(Augment.in(get(system, slot)));
        Augment old = place < inside.size() ? inside.set(place, augment) : null;
        if (old == null) inside.add(augment);
        stack.shrink(1);
        rewired(player, get(system, slot), inside, ModSounds.AUGMENT_IN.get());
        if (old != null) giveBack(player, AugmentItem.of(old));
        giveGoal(player, "augment", "slotted");
        if (endless()) giveGoal(player, "endless_loop", "slotted");
        return true;
    }

    public boolean slotOut(ServerPlayer player, BodySystem system, int slot, int place) {
        if (slot < 0 || slot >= slots(system)) return false;
        List<Augment> inside = new ArrayList<>(Augment.in(get(system, slot)));
        if (place < 0 || place >= inside.size()) return false;
        Augment out = inside.remove(place);
        rewired(player, get(system, slot), inside, ModSounds.AUGMENT_OUT.get());
        giveBack(player, AugmentItem.of(out));
        return true;
    }

    private void rewired(ServerPlayer player, ItemStack implant, List<Augment> inside, SoundEvent sound) {
        Augment.put(implant, inside);
        stopSlow(player);
        quiet.calmDown(player);
        skills.perk.shape(player);
        humanity = Math.min(humanity, limit());
        play(player, sound, 0.9F);
        save(player);
    }

    /** The goals for having an implant fitted. Does nothing for the ones you already have. */
    private void giveGoals(ServerPlayer player) {
        for (ImplantType type : ImplantType.values()) {
            var goal = tier(type) == null ? null : player.level().getServer().getAdvancements().get(ChromeNeon.id("main/" + type.id()));
            if (goal != null) player.getAdvancements().award(goal, "fitted");
        }
        var many = player.level().getServer().getAdvancements().get(ChromeNeon.id("main/full_body"));
        if (many != null && implants.values().stream().flatMap(Arrays::stream).filter(stack -> !stack.isEmpty()).count() >= 8) player.getAdvancements().award(many, "fitted");
    }

    private static void giveBack(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    /** Surgery hurts, but it never kills. */
    private void operated(ServerPlayer player, SoundEvent sound) {
        if (tier(ImplantType.KIROSHI) == null) setNightVision(player, false);
        if (tier(ImplantType.MANTIS_BLADES) == null) bladesOut = false;
        quiet.removed(player);
        stopSlow(player);
        humanity = Math.min(humanity, limit());
        play(player, sound, 0.9F);
        skills.learn(player, Skill.ENGINEER, 10);
        skills.gain(player, 20);
        skills.perk.shape(player);
        float hurt = Math.min(Stats.SURGERY_DAMAGE, player.getHealth() - 1);
        if (hurt > 0) player.hurtServer(player.level(), source(player, SURGERY_DAMAGE), hurt);
        save(player);
    }

    static DamageSource source(ServerPlayer player, ResourceKey<DamageType> type) {
        return new DamageSource(player.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type));
    }

    // ---- Using implants ----------------------------------------------------------------------------------------------

    public void use(ServerPlayer player, Action action) {
        if (!player.isAlive() || player.isSpectator()) return;
        switch (action) {
            case SCAN -> {
                Tier tier = tier(ImplantType.KIROSHI);
                if (tier == null || scanWait > 0) return;
                ScanPulse.spawn(player.level(), player, tier);
                play(player, ModSounds.DATASHARD_SCAN.get(), 0.9F);
                scanWait = scanRest();
                used(player, ImplantType.KIROSHI);
                int found = player.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(Stats.scanRange(tier)), mob -> mob.isAlive() && com.chromeneon.weapon.SmartAim.isEnemy(mob)).size();
                skills.learn(player, Skill.NETRUNNER, Math.min(found, 4) * 2);
                Deck.noticed(player, found);
                if (found > 0) com.chromeneon.mob.Jobs.did(player, com.chromeneon.mob.Job.Kind.SCAN, Math.min(found, 4));
            }
            case NIGHT_VISION -> {
                if (tier(ImplantType.KIROSHI) == null || !nightVision && nightCharge < 1) return;
                setNightVision(player, !nightVision);
                play(player, nightVision ? ModSounds.OPTICS_ON.get() : ModSounds.OPTICS_OFF.get(), 0.6F);
            }
            case SANDEVISTAN -> {
                Tier tier = tier(ImplantType.SANDEVISTAN);
                if (tier == null && slowLeft == 0) { // whichever big power you have
                    if (tier(ImplantType.CYBERDECK) != null) Deck.hack(player, this);
                    else if (tier(ImplantType.KILN_HEART) != null) combat.furnace(player);
                    else quiet.rage(player);
                    if (tier(ImplantType.BERSERK) == null) save(player);
                    return;
                }
                if (slowLeft > 0) stopSlow(player);
                else if (tier != null && slowWait == 0 && !psychosis) {
                    slowLeft = slowTime();
                    slowUsed = 0;
                    slowing = true;
                    used(player, ImplantType.SANDEVISTAN);
                    keepSlow(player);
                    play(player, ModSounds.SANDEVISTAN_START.get(), 1);
                } else return;
            }
            case BLADES -> {
                if (tier(ImplantType.MANTIS_BLADES) == null) return;
                bladesOut = !bladesOut;
                play(player, bladesOut ? ModSounds.BLADES_OUT.get() : ModSounds.BLADES_IN.get(), 0.8F);
            }
            case AIR_JUMP -> {
                airJump(player);
                return;
            }
            case LEFT_PUNCH -> {
                combat.leftPunch(player);
                return;
            }
            case PUMP -> quiet.pump(player);
            case DODGE -> quiet.dodge(player);
            case CAMO -> quiet.camo(player);
            case NEXT_HACK -> {
                if (tier(ImplantType.CYBERDECK) == null) return;
                if (hacks().size() < 2) return;
                hack = (hack + 1) % hacks().size();
            }
            case ROCKET -> combat.rocket(player);
            case SLIDE -> {
                skills.perk.slide(player);
                return;
            }
            case STRIKE -> {
                skills.perk.strike(player);
                return;
            }
            case HIGH_JUMP -> {
                quiet.highJump(player);
                return;
            }
        }
        save(player);
    }

    /** The jump itself happens on the player's own computer. This checks it and shows it to everyone. */
    private void airJump(ServerPlayer player) {
        Tier legs = tier(ImplantType.REINFORCED_TENDONS);
        if (legs == null || airJumps >= Stats.airJumps(legs) || player.fallDistance > Stats.fallLimit(legs) + 2) return;
        airJumps++;
        skills.perk.airJumped();
        player.resetFallDistance();
        player.causeFoodExhaustion(Stats.jumpHunger(legs));
        play(player, ModSounds.TENDON_JUMP.get(), 0.7F);
        Burst.spawn(player.level(), Burst.Kind.JUMP, legs, player.position(), player.getYRot(), 0);
    }

    /** The cyberpsycho's pulse: switches off whatever is running and shakes your mind. Says whether there was anything to jam. */
    public boolean jam(ServerPlayer player) {
        if (!hasAny()) return false;
        if (quiet.ice(player)) return false;
        if (slowLeft > 0) stopSlow(player);
        quiet.calmDown(player);
        skills.perk.jammed(player, player.getLastHurtByMob());
        adjustHumanity(player, -6);
        changed = true;
        return true;
    }

    /** Whether Self-ICE stops an attack on this body. */
    public boolean ice(ServerPlayer player) { return quiet.ice(player); }

    /** Gives a goal to everyone who was there. */
    public static void goalNear(net.minecraft.server.level.ServerLevel level, net.minecraft.world.entity.Entity at, double range, String goal, String how) {
        for (ServerPlayer player : level.players()) if (player.distanceToSqr(at) < range * range) giveGoal(player, goal, how);
    }

    public static void giveGoal(ServerPlayer player, String goal, String how) {
        var known = player.level().getServer().getAdvancements().get(ChromeNeon.id("main/" + goal));
        if (known != null) player.getAdvancements().award(known, how);
    }

    private void setNightVision(ServerPlayer player, boolean on) {
        nightVision = on;
        if (on) return;
        var effect = player.getEffect(MobEffects.NIGHT_VISION);
        if (effect != null && isOurs(effect)) player.removeEffect(MobEffects.NIGHT_VISION);
    }

    /** Ours has no icon and is short. A potion's is left alone. */
    private static boolean isOurs(MobEffectInstance effect) {
        return !effect.showIcon() && effect.getDuration() <= NIGHT_EFFECT_TICKS;
    }

    /** Makes sure the slowed time and the speed boost are there, also after changing world or rejoining. */
    private void keepSlow(ServerPlayer player) {
        Tier tier = tier(ImplantType.SANDEVISTAN);
        if (tier == null) return;
        TimeField.keep(player, tier, endless() ? slowLeft + age / 10 % 2 : slowLeft, TimeField.SANDEVISTAN); // the tick more or less makes sure everyone is told again
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(RUN_BONUS, Stats.runBonus(tier), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    private void stopSlow(ServerPlayer player) {
        if (slowing) {
            Tier tier = tier(ImplantType.SANDEVISTAN);
            if (tier == null) tier = Tier.COPPER; // it was just taken out
            slowWait = slowWaitFull = Math.round(Stats.slowCooldown(tier) * restPart(ImplantType.SANDEVISTAN) * Math.clamp(slowUsed / (float) slowTime(), Stats.SLOW_LEAST_WAIT, 1));
            play(player, ModSounds.SANDEVISTAN_END.get(), 0.8F);
        }
        slowLeft = 0;
        slowing = false;
        TimeField.stop(player);
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(RUN_BONUS);
        changed = true;
    }

    // ---- Humanity ----------------------------------------------------------------------------------------------------

    public void changeHumanity(ServerPlayer player, float amount) {
        adjustHumanity(player, amount);
        changed = true;
    }

    void adjustHumanity(ServerPlayer player, float amount) {
        humanity = Math.clamp(humanity + amount, 0, limit());
        if (humanity <= 0 && !psychosis) {
            psychosis = true;
            stopSlow(player);
            quiet.calmDown(player);
            play(player, ModSounds.PSYCHOSIS.get(), 1);
        } else if (psychosis && humanity >= Math.min(Stats.CURED_AT, limit())) {
            psychosis = false;
            changed = true;
        }
    }

    /** Like hunger: Easy stops at half health, Normal leaves half a heart, Hard can kill you. */
    private static float healthFloor(Difficulty difficulty) {
        return switch (difficulty) {
            case PEACEFUL -> Float.MAX_VALUE;
            case EASY -> 10;
            case NORMAL -> 1;
            case HARD -> 0;
        };
    }

    private void tick(ServerPlayer player) {
        age++;
        if (scanWait > 0) scanWait--;
        if (leapWait > 0) leapWait--;
        if (player.onGround() || player.isInWater() || player.onClimbable()) airJumps = 0;
        combat.tick(player);
        skills.tick(player, age);
        ram = refill();
        countDown(waits);
        countDown(running);
        quiet.tick(player);
        guest.tick(player);
        if (slowWait > 0 && --slowWait == 0) changed = true;
        Tier nerves = tier(ImplantType.SANDEVISTAN);
        if (slowLeft > 0 && nerves != null) {
            slowUsed++;
            boolean stop;
            int over = slowUsed - slowTime(); // how far past its normal time
            if (over <= 0) adjustHumanity(player, -Stats.slowCost(nerves) / (float) slowTime());
            if (endless()) stop = over > 0 && over % 20 == 0 && !pay(player, Augment.ENDLESS_PRICE); // the normal time works as always, and only what comes after it is paid in health
            else stop = --slowLeft == 0;
            if (stop || slowLeft == 0) stopSlow(player);
            else if (age % 10 == 0) keepSlow(player);
        }

        Tier eyes = tier(ImplantType.KIROSHI);
        if (eyes != null) {
            float full = Stats.nightVision(eyes);
            if (Float.isInfinite(full)) nightCharge = 60;
            else if (nightVision) nightCharge = Math.max(0, nightCharge - 0.05F);
            else nightCharge = Math.min(full, nightCharge + 0.025F);
            if (nightVision && nightCharge == 0) {
                setNightVision(player, false);
                play(player, ModSounds.OPTICS_OFF.get(), 0.6F);
                changed = true;
            }
            var effect = player.getEffect(MobEffects.NIGHT_VISION);
            if (nightVision && (effect == null || isOurs(effect) && effect.getDuration() < 220)) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_EFFECT_TICKS, 0, true, false, false));
            }
        }

        if (psychosis) {
            if (!player.isCreative() && !player.isSpectator() && age % 60 == 0) {
                play(player, ModSounds.GLITCH.get(), 0.7F);
                if (com.chromeneon.config.WorldConfig.psychosisHurts() && player.getHealth() > healthFloor(player.level().getDifficulty())) player.hurtServer(player.level(), source(player, PSYCHOSIS_DAMAGE), 2);
            }
        } else if (humanity < limit() && slowLeft == 0 && rageLeft == 0) {
            humanity = Math.min(limit(), humanity + Stats.REST_PER_SECOND / 20);
        }
        if (changed || (int) humanity != sentHumanity || age % 200 == 0) save(player);
    }

    /** Runs the same countdowns on the player's own screen, so the HUD moves smoothly between messages from the server. */
    public void tickShown() {
        if (scanWait > 0) scanWait--;
        if (leapWait > 0) leapWait--;
        if (slowWait > 0) slowWait--;
        if (slowLeft > 0 && !endless()) slowLeft--;
        if (slowLeft > 0) slowUsed++;
        if (rageLeft > 0) rageLeft--;
        guest.count();
        countDown(waits);
        countDown(running);
        ram = refill();
        Tier eyes = tier(ImplantType.KIROSHI);
        if (eyes == null) return;
        if (nightVision) nightCharge = Math.max(0, nightCharge - 0.05F);
        else nightCharge = Math.min(Stats.nightVision(eyes), nightCharge + 0.025F);
    }

    // ---- Quickhacks --------------------------------------------------------------------------------------------------

    /** What your deck can use right now: everything slotted in, as far as its tier has places and power for it. */
    public List<Hack> hacks() {
        Tier deck = tier(ImplantType.CYBERDECK);
        if (deck == null) return List.of();
        List<Hack> known = new ArrayList<>(Hack.in(fitted(ImplantType.CYBERDECK)).stream().limit(Hack.slots(deck)).filter(hack -> hack.from <= deck.number()).toList());
        if (skills.perk.ownOverclock() && !known.contains(Hack.OVERCLOCK)) known.add(Hack.OVERCLOCK); // the perk needs no place in the deck
        return known;
    }

    /** The one it is set to, or null. */
    public Hack chosen() {
        List<Hack> known = hacks();
        return known.isEmpty() ? null : known.get(Math.floorMod(hack, known.size()));
    }

    /** Slots a quickhack from your bag into a place of your deck. What was there comes back to you. */
    public boolean hackIn(ServerPlayer player, int inventoryIndex, int place) {
        var inventory = player.getInventory();
        ItemStack deck = fitted(ImplantType.CYBERDECK);
        if (deck.isEmpty() || inventoryIndex < 0 || inventoryIndex >= inventory.getContainerSize() || !(inventory.getItem(inventoryIndex).getItem() instanceof com.chromeneon.item.QuickhackItem item)) return false;
        Tier tier = tier(ImplantType.CYBERDECK);
        List<Hack> inside = new ArrayList<>(Hack.in(deck));
        if (item.hack.from > tier.number() || inside.contains(item.hack) || place < 0 || place >= Hack.slots(tier)) return false;
        inventory.getItem(inventoryIndex).shrink(1);
        Hack old = place < inside.size() ? inside.set(place, item.hack) : null;
        if (old == null) inside.add(item.hack);
        Hack.put(deck, inside);
        if (old != null) giveBack(player, com.chromeneon.item.QuickhackItem.of(old));
        play(player, ModSounds.HACK_IN.get(), 0.8F);
        giveGoal(player, "quickhack", "slotted");
        if (inside.size() >= Hack.MOST_SLOTS) giveGoal(player, "netrunner", "slotted");
        save(player);
        return true;
    }

    public boolean hackOut(ServerPlayer player, int place) {
        ItemStack deck = fitted(ImplantType.CYBERDECK);
        List<Hack> inside = new ArrayList<>(Hack.in(deck));
        if (place < 0 || place >= inside.size()) return false;
        giveBack(player, com.chromeneon.item.QuickhackItem.of(inside.remove(place)));
        Hack.put(deck, inside);
        if (hack > place) hack--;
        play(player, ModSounds.HACK_OUT.get(), 0.8F);
        save(player);
        return true;
    }

    public void pick(ServerPlayer player, int place) {
        if (place < 0 || place >= hacks().size()) return;
        hack = place;
        save(player);
    }

    /** The most RAM you can have. */
    public int ramLimit() {
        Tier deck = tier(ImplantType.CYBERDECK), disk = tier(ImplantType.EX_DISK);
        return deck == null ? 0 : Stats.deckRam(deck) + (disk == null ? 0 : Stats.diskRam(disk)) + Augment.RAM * count(Augment.SPARE_RAM) + skills.perk.ram();
    }

    private float refill() {
        Tier deck = tier(ImplantType.CYBERDECK);
        return deck == null ? 0 : Math.min(ramLimit(), ram + Stats.deckRefill(deck) * (has(ImplantType.CYBERDECK, Augment.HOT_WIRE) ? Augment.HOT_REFILL : 1) * skills.perk.refill(queued) / 20);
    }

    static void play(ServerPlayer player, SoundEvent sound, float volume) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, 1);
    }

    /** For the test command: everything ready again. */
    public void refresh(ServerPlayer player) {
        stopSlow(player);
        scanWait = slowWait = leapWait = rageLeft = 0;
        waits.clear();
        running.clear();
        nightCharge = 9999;
        ram = ramLimit();
        guest.refresh();
        psychosis = false;
        humanity = limit();
        Tier eyes = tier(ImplantType.KIROSHI);
        if (eyes != null) nightCharge = Math.min(nightCharge, Stats.nightVision(eyes));
        save(player);
    }

    public static void tickPlayer(ServerPlayer player) {
        of(player).tick(player);
        Gunner.of(player).tick(player);
    }

    public void leap(ServerPlayer player, int target) {
        if (combat.leap(player, target)) save(player);
    }

    public static void listen() {
        TickEvent.PlayerTickEvent.Post.BUS.addListener((TickEvent.PlayerTickEvent.Post event) -> {
            if (event.player() instanceof ServerPlayer player) tickPlayer(player);
        });
        PlayerEvent.StartTracking.BUS.addListener((PlayerEvent.StartTracking event) -> {
            if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer seen) Network.look(viewer, seen, Look.of(of(seen)));
        });
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            refreshView(event.getEntity());
            if (event.getEntity() instanceof ServerPlayer player) of(player).giveGoals(player); // for a Sandevistan fitted in an older version
        });
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                of(player).save(player);
                of(player).guest.gone();
                TimeField.stop(player);
                LOADED.remove(player.getUUID());
            }
        });
        PlayerEvent.PlayerRespawnEvent.BUS.addListener((PlayerEvent.PlayerRespawnEvent event) -> {
            refreshView(event.getEntity());
            if (event.getEntity() instanceof ServerPlayer player && !event.isEndConquered()) of(player).quiet.wakeUp(player);
        });
        PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> refreshView(event.getEntity()));
        PlayerEvent.Clone.BUS.addListener((PlayerEvent.Clone event) -> {
            // Implants are part of your body, so you keep them when you die. Your mind gets a fresh start.
            if (!(event.getOriginal() instanceof ServerPlayer before) || !(event.getEntity() instanceof ServerPlayer after)) return;
            Cyberware copy = new Cyberware();
            copy.read(of(before).write(before.registryAccess()), after.registryAccess());
            if (event.isWasDeath()) {
                copy.humanity = copy.limit();
                copy.psychosis = copy.nightVision = false;
                copy.slowLeft = copy.slowWait = copy.scanWait = copy.leapWait = copy.rageLeft = 0;
                copy.running.clear();
                copy.guest.died();
            }
            LOADED.put(after.getUUID(), new Loaded(after, copy));
            after.getPersistentData().put(SAVE_KEY, copy.write(after.registryAccess()));
        });
        PlayerWakeUpEvent.BUS.addListener((PlayerWakeUpEvent event) -> {
            boolean wholeNight = !event.wakeImmediately() && !event.updateLevel();
            if (wholeNight && event.getEntity() instanceof ServerPlayer player && !of(player).psychosis) of(player).changeHumanity(player, Stats.SLEEP);
        });
    }

    private static void refreshView(Player player) {
        if (!(player instanceof ServerPlayer server)) return;
        of(server).sentLook = null;
        of(server).save(server);
    }
}
