package com.chromeneon.registry;

import com.chromeneon.ChromeNeon;
import com.chromeneon.cyberware.Augment;
import com.chromeneon.cyberware.Hack;
import com.chromeneon.weapon.Attachment;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Things the mod remembers on an item. */
public final class ModData {
    public static final DeferredRegister<DataComponentType<?>> TYPES = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ChromeNeon.MOD_ID);

    /** How many rounds are in a gun. */
    public static final RegistryObject<DataComponentType<Integer>> ROUNDS = TYPES.register("rounds",
            () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** What is slotted into an implant. */
    public static final RegistryObject<DataComponentType<List<Augment>>> AUGMENTS = TYPES.register("augments",
            () -> DataComponentType.<List<Augment>>builder().persistent(Augment.CODEC.listOf()).networkSynchronized(Augment.STREAM.apply(ByteBufCodecs.list())).build());

    /** The quickhacks in a Cyberdeck. */
    public static final RegistryObject<DataComponentType<List<Hack>>> HACKS = TYPES.register("hacks",
            () -> DataComponentType.<List<Hack>>builder().persistent(Hack.CODEC.listOf()).networkSynchronized(Hack.STREAM.apply(ByteBufCodecs.list())).build());

    /** What is fitted to a gun. */
    public static final RegistryObject<DataComponentType<List<Attachment>>> ATTACHMENTS = TYPES.register("attachments",
            () -> DataComponentType.<List<Attachment>>builder().persistent(Attachment.CODEC.listOf()).networkSynchronized(Attachment.STREAM.apply(ByteBufCodecs.list())).build());

    /** How full the battery of a bike is, from 0 to 1000. */
    public static final RegistryObject<DataComponentType<Integer>> CHARGE = TYPES.register("charge",
            () -> DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private ModData() {}
}
