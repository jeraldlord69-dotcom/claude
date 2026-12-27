package com.chromeneon.mob;

import com.chromeneon.registry.ModItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One job from the fixer: what to do, how often, how far you are, and what it pays. */
public record Job(long id, Kind kind, int goal, int done, ItemStack bring, List<ItemStack> pay) {
    /** Everything here is something you do with this mod. need: how hard it is, from 1 to 4. */
    public enum Kind {
        GANGERS(1), DRONES(2), GUNS(1), HEADSHOTS(2), KATANA(1), DEFLECT(2), BRING(1),
        SCAN(1), ARMS(2), SLOWED(2), HACKS(2), ROCKETS(2), RAGE(2), CYBERPSYCHO(3), ROOK(4);

        public final int level;

        Kind(int level) { this.level = level; }
        public String id() { return name().toLowerCase(Locale.ROOT); }
        public Component title() { return Component.translatable("job.chromeneon." + id()); }

        /** The picture beside it. */
        public Item icon() {
            return switch (this) {
                case GANGERS -> ModItems.PISTOL.get();
                case DRONES -> Items.PHANTOM_MEMBRANE;
                case GUNS -> ModItems.SHOTGUN.get();
                case HEADSHOTS -> ModItems.SMART_RIFLE.get();
                case KATANA, DEFLECT -> ModItems.KATANA.get();
                case BRING -> ModItems.NEUROBLOCKER.get();
                case SCAN -> implant("KIROSHI");
                case ARMS -> implant("MANTIS_BLADES");
                case SLOWED -> implant("SANDEVISTAN");
                case HACKS -> implant("CYBERDECK");
                case ROCKETS -> implant("PROJECTILE_LAUNCHER");
                case RAGE -> implant("BERSERK");
                case CYBERPSYCHO -> ModItems.CONTRACT.get();
                case ROOK -> ModItems.BLACK_CONTRACT.get();
            };
        }

        private static Item implant(String name) { return ModItems.IMPLANTS.get(com.chromeneon.cyberware.ImplantType.valueOf(name)).get(2).get(); }
    }

    private static final Codec<Kind> KIND = Codec.STRING.xmap(name -> { try { return Kind.valueOf(name); } catch (IllegalArgumentException e) { return Kind.GANGERS; } }, Kind::name);
    public static final Codec<Job> CODEC = RecordCodecBuilder.create(job -> job.group(Codec.LONG.fieldOf("id").forGetter(Job::id), KIND.fieldOf("kind").forGetter(Job::kind), Codec.INT.fieldOf("goal").forGetter(Job::goal),
            Codec.INT.optionalFieldOf("done", 0).forGetter(Job::done), ItemStack.OPTIONAL_CODEC.optionalFieldOf("bring", ItemStack.EMPTY).forGetter(Job::bring), ItemStack.CODEC.listOf().fieldOf("pay").forGetter(Job::pay)).apply(job, Job::new));

    public Job with(int now) { return new Job(id, kind, goal, Math.min(goal, now), bring, pay); }
    public boolean complete() { return done >= goal; }
    public ItemStack icon() { return kind == Kind.BRING ? bring : new ItemStack(kind.icon()); }
    public Component text() { return kind == Kind.BRING ? Component.translatable("job.chromeneon.bring.text", goal, bring.getHoverName()) : Component.translatable("job.chromeneon." + kind.id() + ".text", goal); }
}
