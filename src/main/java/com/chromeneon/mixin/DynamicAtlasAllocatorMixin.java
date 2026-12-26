package com.chromeneon.mixin;

import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import net.minecraft.client.gui.render.DynamicAtlasAllocator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The game draws all icons on one sheet. When it makes room for new ones, it forgets the places that are still free, and then leaves icons out.
 * Many moving icons at once, like our page in the creative inventory, run into that. This counts the free places too.
 */
@Mixin(DynamicAtlasAllocator.class)
public abstract class DynamicAtlasAllocatorMixin<K> {
    @Shadow private Map<K, ?> usedSlotByKey;
    @Shadow private java.util.BitSet freeSlots;
    @Shadow protected abstract void freeSlotIf(BiPredicate<K, ?> which);

    @Inject(method = "reclaimSpaceFor", at = @At("HEAD"), cancellable = true)
    private void chromeneon$countFreePlaces(Set<K> keys, CallbackInfoReturnable<Boolean> info) {
        int[] need = {-freeSlots.cardinality()};
        for (K key : keys) if (!usedSlotByKey.containsKey(key)) need[0]++;
        if (need[0] > 0) freeSlotIf((key, slot) -> need[0] > 0 && !keys.contains(key) && need[0]-- > 0);
        info.setReturnValue(need[0] <= 0);
    }
}
