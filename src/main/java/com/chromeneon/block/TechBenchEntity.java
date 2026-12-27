package com.chromeneon.block;

import com.chromeneon.ChromeNeon;
import com.chromeneon.config.ClientConfig;
import com.chromeneon.cyberware.Augment;
import com.chromeneon.menu.TechBenchMenu;
import com.chromeneon.recipe.StationRecipe;
import com.chromeneon.registry.ModBlocks;
import com.chromeneon.registry.ModSounds;
import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/** Remembers what a Tech Bench is making. Unfinished work is kept when you leave, and refunded if the bench is broken. */
public class TechBenchEntity extends BlockEntity implements GeoBlockEntity {
    public static final Identifier STATION = ChromeNeon.id("tech_bench");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WORK = RawAnimation.begin().thenLoop("work");
    private static final int SOUND_EVERY = 40;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final SimpleContainer output = new SimpleContainer(1) {
        @Override public void setChanged() { super.setChanged(); TechBenchEntity.this.setChanged(); }
    };
    private final List<ItemStack> paid = new ArrayList<>(); // what this job cost, in case it must be given back
    private ItemStack making = ItemStack.EMPTY;
    private int progress;
    private int total;

    /** Numbers the open screen needs: progress and total time. */
    public final ContainerData data = new ContainerData() {
        @Override public int get(int i) { return i == 0 ? progress : total; }
        @Override public void set(int i, int value) {}
        @Override public int getCount() { return 2; }
    };

    public TechBenchEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.TECH_BENCH_ENTITY.get(), pos, state);
    }

    public ItemStack making() { return making; }

    public void open(ServerPlayer player) {
        List<RecipeHolder<StationRecipe>> blueprints = StationRecipe.forStation(player.level(), STATION);
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new TechBenchMenu(id, inventory, this, blueprints),
                getBlockState().getBlock().getName()), raw -> TechBenchMenu.write(new RegistryFriendlyByteBuf(raw, player.registryAccess()), blueprints));
    }

    /** Takes the price from the player and starts the job. Returns false, taking nothing, if it can't. */
    public boolean start(Player player, StationRecipe recipe) {
        ItemStack result = recipe.result().create();
        if (player instanceof ServerPlayer maker && com.chromeneon.cyberware.Skills.isAmmo(result) && com.chromeneon.cyberware.Cyberware.of(maker).skills.has(com.chromeneon.cyberware.Perk.SPARE_ROUNDS)) result.setCount(Math.min(result.getMaxStackSize(), result.getCount() * 3 / 2));
        if (total > 0 || !fits(result)) return false;
        List<ItemStack> price = List.of();
        if (!player.hasInfiniteMaterials()) {
            price = takePrice(player.getInventory().getNonEquipmentItems(), recipe.costs());
            if (price == null) return false;
            player.getInventory().setChanged();
        }
        paid.clear();
        paid.addAll(price);
        Augment.keep(price, result); // an upgrade keeps its augments
        com.chromeneon.cyberware.Hack.keep(price, result);
        for (ItemStack back : Augment.misfits(result)) {
            for (ItemStack old : price) if (!Augment.in(old).isEmpty()) Augment.put(old, Augment.in(result)); // so breaking the bench never gives it twice
            player.getInventory().placeItemBackInInventory(back, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        making = result;
        progress = 0;
        total = recipe.ticks();
        if (player instanceof ServerPlayer maker) {
            var skills = com.chromeneon.cyberware.Cyberware.of(maker).skills;
            if (skills.has(com.chromeneon.cyberware.Perk.FAST_HANDS)) total = Math.max(1, Math.round(total * com.chromeneon.cyberware.Skills.BENCH));
            if (com.chromeneon.cyberware.Skills.lucky(maker)) for (ItemStack part : paid) if (part.getCount() > 1) player.getInventory().placeItemBackInInventory(part.split(part.getCount() / 2), net.minecraft.util.Prediction.SERVER_ONLY);
            com.chromeneon.cyberware.Skills.made(maker, recipe.ticks());
        }
        setWorking(true);
        return true;
    }

    /** Works out where each item would come from first, then takes them all, so a failed attempt never costs anything. */
    private static List<ItemStack> takePrice(List<ItemStack> slots, List<StationRecipe.Cost> costs) {
        int[] take = new int[slots.size()];
        for (var cost : costs) {
            int left = cost.count();
            for (int i = 0; i < take.length && left > 0; i++) {
                ItemStack stack = slots.get(i);
                if (stack.isEmpty() || !cost.ingredient().test(stack)) continue;
                int from = Math.min(left, stack.getCount() - take[i]);
                take[i] += from;
                left -= from;
            }
            if (left > 0) return null;
        }
        List<ItemStack> taken = new ArrayList<>();
        for (int i = 0; i < take.length; i++) if (take[i] > 0) taken.add(slots.get(i).split(take[i]));
        return taken;
    }

    private boolean fits(ItemStack result) {
        ItemStack there = output.getItem(0);
        return there.isEmpty() || ItemStack.isSameItemSameComponents(there, result)
                && there.getCount() + result.getCount() <= there.getMaxStackSize();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TechBenchEntity bench) {
        if (bench.total <= 0) return;
        if (bench.progress % SOUND_EVERY == 0) {
            level.playSound(null, pos, ModSounds.BENCH_WORK.get(), SoundSource.BLOCKS, 0.55F, 0.95F + level.getRandom().nextFloat() * 0.1F);
        }
        if (++bench.progress < bench.total) {
            bench.setChanged();
            return;
        }
        ItemStack there = bench.output.getItem(0);
        if (there.isEmpty()) bench.output.setItem(0, bench.making.copy());
        else there.grow(bench.making.getCount());
        bench.making = ItemStack.EMPTY;
        bench.paid.clear();
        bench.progress = bench.total = 0;
        bench.setWorking(false);
        level.playSound(null, pos, ModSounds.BENCH_DONE.get(), SoundSource.BLOCKS, 0.7F, 1);
    }

    /** The two spots the arm welds at, across and into the bench. The "work" animation uses the same ones. */
    private static final double[][] WELDS = {{4.5 / 16, 7.3 / 16}, {7.4 / 16, 4.7 / 16}};
    private long startedWork = -1;

    /** Sparks at the tip of the arm while it welds. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, TechBenchEntity bench) {
        if (!state.getValue(TechBenchBlock.WORKING)) {
            bench.startedWork = -1;
            return;
        }
        if (bench.startedWork < 0) bench.startedWork = level.getGameTime();
        if (ClientConfig.EFFECTS.get() == ClientConfig.Effects.MINIMAL) return;
        int beat = (int) ((level.getGameTime() - bench.startedWork) % 40);
        var random = level.getRandom();
        if (beat % 20 > 9 || random.nextInt(ClientConfig.EFFECTS.get() == ClientConfig.Effects.FULL ? 1 : 3) != 0) return;
        double[] weld = WELDS[beat / 20];
        // Turn the spot to match the way the bench faces
        double side = weld[0] - 0.5, in = weld[1] - 0.5, x, z;
        switch (state.getValue(TechBenchBlock.FACING)) {
            case SOUTH -> { x = -side; z = -in; }
            case EAST -> { x = -in; z = side; }
            case WEST -> { x = in; z = -side; }
            default -> { x = side; z = in; }
        }
        x += pos.getX() + 0.5;
        z += pos.getZ() + 0.5;
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, pos.getY() + 0.83, z,
                    (random.nextDouble() - 0.5) * 1.6, 0.3 + random.nextDouble() * 0.9, (random.nextDouble() - 0.5) * 1.6);
        }
        if (random.nextInt(6) == 0) level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.9, z, 0, 0.02, 0);
    }

    private void setWorking(boolean working) {
        setChanged();
        if (level == null) return;
        BlockState state = getBlockState().setValue(TechBenchBlock.WORKING, working);
        level.setBlock(worldPosition, state, 3);
        level.sendBlockUpdated(worldPosition, state, state, 3); // tells players which item to show in the hologram
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel) {
            Containers.dropContents(level, pos, output);
            for (ItemStack stack : paid) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            paid.clear();
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("output", ItemStack.OPTIONAL_CODEC, output.getItem(0));
        out.store("making", ItemStack.OPTIONAL_CODEC, making);
        out.store("paid", ItemStack.CODEC.listOf(), List.copyOf(paid));
        out.putInt("progress", progress);
        out.putInt("total", total);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        output.getItems().set(0, in.read("output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        making = in.read("making", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        paid.clear();
        in.read("paid", ItemStack.CODEC.listOf()).ifPresent(paid::addAll);
        progress = in.getIntOr("progress", 0);
        total = in.getIntOr("total", 0);
    }

    @Override public CompoundTag getUpdateTag(HolderGetter.Provider lookup) { return saveCustomOnly(lookup); }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(0.5, 1, 0.5); }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<TechBenchEntity>("main", 8, state ->
                state.setAndContinue(getBlockState().getValue(TechBenchBlock.WORKING) ? WORK : IDLE)));
    }
}
