package com.chromeneon.mob;

import com.chromeneon.cyberware.Cyberware;
import com.chromeneon.cyberware.ImplantType;
import com.chromeneon.network.Network;
import com.chromeneon.registry.ModItems;
import com.chromeneon.registry.ModSounds;
import com.chromeneon.weapon.Rocket;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

/** The jobs a player has taken, and how far they are. The server keeps them with the player, and sends a copy to their screen. */
public final class Jobs {
    public static final int MOST = 3;
    /** After this many jobs he tells you about Sable Rook. */
    public static final int BIG = 9;
    private static final String SAVE_KEY = "chromeneon_jobs";
    private static final Codec<List<Job>> LIST = Job.CODEC.listOf();
    private record Loaded(ServerPlayer player, Jobs jobs) {}
    private static final Map<UUID, Loaded> LOADED = new HashMap<>();
    /** The copy on this computer. */
    public static Jobs shown = new Jobs();

    public List<Job> active = new ArrayList<>(), offered = new ArrayList<>();
    /** Jobs finished in this life and all the ones before. The more, the better he pays. */
    public int finished;
    private final List<Long> taken = new ArrayList<>(); // so the same offer can't be taken twice

    public static Jobs of(ServerPlayer player) {
        Loaded known = LOADED.get(player.getUUID());
        if (known == null || known.player != player) {
            known = new Loaded(player, new Jobs());
            known.jobs.read(player.getPersistentData().getCompoundOrEmpty(SAVE_KEY), player.registryAccess());
            LOADED.put(player.getUUID(), known);
        }
        return known.jobs;
    }

    private CompoundTag write(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        LIST.encodeStart(ops, active).ifSuccess(t -> tag.put("active", t));
        LIST.encodeStart(ops, offered).ifSuccess(t -> tag.put("offered", t));
        tag.putInt("finished", finished);
        tag.putLongArray("taken", taken.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    public void read(CompoundTag tag, HolderLookup.Provider registries) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        active = tag.get("active") == null ? new ArrayList<>() : new ArrayList<>(LIST.parse(ops, tag.get("active")).result().orElse(List.of()));
        offered = tag.get("offered") == null ? new ArrayList<>() : new ArrayList<>(LIST.parse(ops, tag.get("offered")).result().orElse(List.of()));
        finished = tag.getIntOr("finished", 0);
        taken.clear();
        tag.getLongArray("taken").ifPresent(ids -> { for (long id : ids) taken.add(id); });
    }

    private void save(ServerPlayer player) {
        CompoundTag tag = write(player.registryAccess());
        player.getPersistentData().put(SAVE_KEY, tag);
        if (player.connection != null) Network.jobs(player, tag);
    }

    // ---- What he has for you -----------------------------------------------------------------------------------------

    /** Fills the list for this player. The same fixer keeps the same jobs, and never offers one that needs an implant you don't have. */
    public void look(ServerPlayer player, long seed) {
        RandomSource random = RandomSource.create(seed ^ player.getUUID().getLeastSignificantBits());
        List<Job.Kind> able = new ArrayList<>();
        Cyberware body = Cyberware.of(player);
        for (Job.Kind kind : Job.Kind.values()) if (kind != Job.Kind.CYBERPSYCHO && kind != Job.Kind.ROOK && able(kind, body)) able.add(kind);
        offered = new ArrayList<>();
        for (int i = 0; i < 4 && !able.isEmpty(); i++) {
            Job.Kind kind = i == 3 ? Job.Kind.CYBERPSYCHO : i == 2 && finished >= BIG ? Job.Kind.ROOK : able.remove(random.nextInt(able.size()));
            Job job = make(seed * 31 + i, kind, random, Math.min(5, Math.min(3, finished / 3) + Cyberware.of(player).skills.cred() / 15));
            if (!taken.contains(job.id())) offered.add(job);
        }
        save(player);
    }

    private static boolean able(Job.Kind kind, Cyberware body) {
        return switch (kind) {
            case SCAN -> body.tier(ImplantType.KIROSHI) != null;
            case ARMS -> body.tier(ImplantType.MANTIS_BLADES) != null || body.tier(ImplantType.GORILLA_ARMS) != null || body.tier(ImplantType.MONOWIRE) != null || body.tier(ImplantType.KILN_FISTS) != null;
            case SLOWED -> body.tier(ImplantType.SANDEVISTAN) != null;
            case HACKS -> body.tier(ImplantType.CYBERDECK) != null;
            case ROCKETS -> body.tier(ImplantType.PROJECTILE_LAUNCHER) != null;
            case RAGE -> body.tier(ImplantType.BERSERK) != null;
            default -> true;
        };
    }

    static Job make(long id, Job.Kind kind, RandomSource random, int trust) {
        ItemStack bring = ItemStack.EMPTY;
        int goal = switch (kind) {
            case GANGERS -> 4 + random.nextInt(4);
            case DRONES, ROCKETS -> 3 + random.nextInt(3);
            case GUNS, KATANA, SCAN -> 10 + random.nextInt(9);
            case HEADSHOTS, DEFLECT -> 6 + random.nextInt(6);
            case ARMS, SLOWED, RAGE -> 8 + random.nextInt(7);
            case HACKS -> 10 + random.nextInt(6);
            case CYBERPSYCHO, ROOK -> 1;
            case BRING -> switch (random.nextInt(3)) {
                case 0 -> { bring = new ItemStack(ModItems.NEUROBLOCKER.get()); yield 2 + random.nextInt(3); }
                case 1 -> { bring = new ItemStack(ModItems.PISTOL_ROUNDS.get()); yield 32; }
                default -> { bring = new ItemStack(ModItems.SMART_ROUNDS.get()); yield 48; }
            };
        };
        return new Job(id, kind, goal, 0, bring, pay(kind.level, random, trust));
    }

    /** Easy jobs pay in rounds and medicine, harder ones in implants. */
    private static List<ItemStack> pay(int level, RandomSource random, int trust) {
        List<ItemStack> pay = new ArrayList<>();
        pay.add(new ItemStack(Items.EMERALD, level * 4 + random.nextInt(4) + trust * level));
        switch (level) {
            case 1 -> pay.add(switch (random.nextInt(8)) {
                case 6 -> new ItemStack(ModItems.GRENADES.get(com.chromeneon.weapon.Grenade.Kind.values()[random.nextInt(5)]).get(), 4);
                case 7 -> new ItemStack(ModItems.SUPPLIES.get(com.chromeneon.item.SupplyItem.Kind.values()[random.nextInt(5)]).get(), 2);
                case 0 -> new ItemStack(ModItems.PISTOL_ROUNDS.get(), 32);
                case 1 -> new ItemStack(ModItems.SHOTGUN_SHELLS.get(), 14);
                case 2 -> new ItemStack(ModItems.NEUROBLOCKER.get(), 2);
                case 3 -> new ItemStack(Items.GOLD_INGOT, 5);
                case 4 -> new ItemStack(Items.ENDER_PEARL, 3);
                default -> new ItemStack(Items.QUARTZ, 12);
            });
            case 2 -> {
                pay.add(implant(random, 1 + (random.nextInt(4) < 1 + trust ? 1 : 0)));
                int extra = random.nextInt(3);
                if (extra == 0) pay.add(random.nextBoolean() ? augment(random, false) : hack(random, 1, 3));
                else if (extra == 1) pay.add(new ItemStack(Items.DIAMOND, 1 + random.nextInt(2)));
                else pay.add(new ItemStack(ModItems.SMART_ROUNDS.get(), 32));
            }
            case 4 -> {
                pay.add(implant(random, 5));
                pay.add(new ItemStack(Items.NETHERITE_INGOT, 2));
                pay.add(hack(random, 4, 5));
            }
            default -> {
                pay.add(implant(random, Math.min(4, 2 + random.nextInt(2) + trust / 3)));
                pay.add(new ItemStack(Items.DIAMOND, 3 + trust));
                int extra = random.nextInt(3);
                pay.add(extra == 0 ? augment(random, true) : extra == 1 ? hack(random, 3, 5) : new ItemStack(Items.NETHERITE_SCRAP));
            }
        }
        return List.copyOf(pay);
    }

    private static ItemStack augment(RandomSource random, boolean priced) {
        var kinds = java.util.Arrays.stream(com.chromeneon.cyberware.Augment.values()).filter(a -> a.priced == priced).toList();
        return com.chromeneon.item.AugmentItem.of(kinds.get(random.nextInt(kinds.size())));
    }

    /** A quickhack for decks between these two tiers. The Blackwall is not for sale. */
    private static ItemStack hack(RandomSource random, int least, int most) {
        var kinds = java.util.Arrays.stream(com.chromeneon.cyberware.Hack.values()).filter(h -> h.from >= least && h.from <= most && h != com.chromeneon.cyberware.Hack.BLACKWALL_GATEWAY).toList();
        return com.chromeneon.item.QuickhackItem.of(kinds.get(random.nextInt(kinds.size())));
    }

    private static ItemStack implant(RandomSource random, int tier) {
        List<ImplantType> kinds = java.util.Arrays.stream(ImplantType.values()).filter(t -> !t.unique()).toList();
        return new ItemStack(ModItems.IMPLANTS.get(kinds.get(random.nextInt(kinds.size()))).get(tier - 1).get());
    }

    // ---- Taking, finishing and giving up -----------------------------------------------------------------------------

    public boolean take(ServerPlayer player, int which) {
        if (which < 0 || which >= offered.size() || active.size() >= MOST) return false;
        Job job = offered.remove(which);
        active.add(job);
        taken.add(job.id());
        if (taken.size() > 24) taken.removeFirst();
        if (job.kind() == Job.Kind.CYBERPSYCHO) give(player, new ItemStack(ModItems.CONTRACT.get()));
        if (job.kind() == Job.Kind.ROOK) give(player, new ItemStack(ModItems.BLACK_CONTRACT.get()));
        save(player);
        return true;
    }

    /** Whether the reward can be collected right now. */
    public static boolean ready(net.minecraft.world.entity.player.Player player, Job job) { return job.kind() == Job.Kind.BRING ? carried(player, job.bring()) >= job.goal() : job.complete(); }

    public static int carried(net.minecraft.world.entity.player.Player player, ItemStack wanted) {
        int found = 0;
        for (int i = 0; i < 36; i++) if (player.getInventory().getItem(i).is(wanted.getItem())) found += player.getInventory().getItem(i).getCount();
        return found;
    }

    public boolean collect(ServerPlayer player, int which) {
        if (which < 0 || which >= active.size() || !ready(player, active.get(which))) return false;
        Job job = active.remove(which);
        int still = job.kind() == Job.Kind.BRING ? job.goal() : 0;
        for (int i = 0; i < 36 && still > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(job.bring().getItem())) continue;
            int part = Math.min(still, stack.getCount());
            stack.shrink(part);
            still -= part;
        }
        for (ItemStack stack : job.pay()) give(player, stack.copy());
        finished++;
        Cyberware.of(player).skills.earn(player, 30 * job.kind().level);
        Cyberware.of(player).skills.gain(player, 80 * job.kind().level);
        Cyberware.giveGoal(player, "fixer", "dealt");
        if (finished >= 10) Cyberware.giveGoal(player, "trusted", "trusted");
        save(player);
        return true;
    }

    public boolean drop(ServerPlayer player, int which) {
        if (which < 0 || which >= active.size()) return false;
        active.remove(which);
        save(player);
        return true;
    }

    private static void give(ServerPlayer player, ItemStack stack) { if (!player.getInventory().add(stack)) player.drop(stack, false, Prediction.SERVER_ONLY); }

    // ---- Counting ----------------------------------------------------------------------------------------------------

    /** Something happened that may count for a job. */
    public static void did(ServerPlayer player, Job.Kind kind, int times) {
        Jobs jobs = of(player);
        boolean any = false;
        for (int i = 0; i < jobs.active.size(); i++) {
            Job job = jobs.active.get(i);
            if (job.kind() != kind || job.complete()) continue;
            Job now = job.with(job.done() + times);
            jobs.active.set(i, now);
            any = true;
            Component text = now.complete() ? Component.translatable("hud.chromeneon.job.done", kind.title()) : Component.translatable("hud.chromeneon.job", kind.title(), now.done(), now.goal());
            player.sendOverlayMessage(text.copy().withColor(now.complete() ? 0x7CFF8A : 0xFFBA5C));
            if (now.complete()) player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.JOB_DONE.get(), SoundSource.PLAYERS, 0.7F, 1);
        }
        if (any) jobs.save(player);
    }

    private static void killed(ServerPlayer player, LivingEntity victim, DamageSource source) {
        if (victim instanceof Ganger) did(player, Job.Kind.GANGERS, 1);
        if (victim instanceof SecurityDrone) did(player, Job.Kind.DRONES, 1);
        if (!(victim instanceof Enemy)) return;
        Cyberware body = Cyberware.of(player);
        ItemStack held = player.getMainHandItem();
        boolean close = source.is(DamageTypes.PLAYER_ATTACK);
        if (source.is(com.chromeneon.weapon.Bullet.DAMAGE)) did(player, Job.Kind.GUNS, 1);
        if (close && held.getItem() instanceof com.chromeneon.weapon.KatanaItem) did(player, Job.Kind.KATANA, 1);
        if (close && held.isEmpty()) did(player, Job.Kind.ARMS, 1);
        if (source.getDirectEntity() instanceof Rocket) did(player, Job.Kind.ROCKETS, 1);
        if (body.slowLeft > 0) did(player, Job.Kind.SLOWED, 1);
        if (body.rageLeft > 0) did(player, Job.Kind.RAGE, 1);
    }

    public static void listen() {
        LivingDeathEvent.BUS.addListener((LivingDeathEvent event) -> {
            if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity()) killed(player, event.getEntity(), event.getSource());
            return false;
        });
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> { if (event.getEntity() instanceof ServerPlayer player) of(player).save(player); });
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> LOADED.remove(event.getEntity().getUUID()));
        PlayerEvent.Clone.BUS.addListener((PlayerEvent.Clone event) -> {
            if (!(event.getOriginal() instanceof ServerPlayer before) || !(event.getEntity() instanceof ServerPlayer after)) return;
            Jobs copy = new Jobs();
            CompoundTag tag = of(before).write(before.registryAccess());
            copy.read(tag, after.registryAccess());
            LOADED.put(after.getUUID(), new Loaded(after, copy));
            after.getPersistentData().put(SAVE_KEY, tag);
        });
    }
}
