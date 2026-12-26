package com.chromeneon.mixin;

import com.chromeneon.registry.ModBlocks;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the names of blocks and items this mod no longer has stand for the vanilla thing they became. Without this, old chunks would have holes where our ores were. */
@Mixin(targets = "net.minecraftforge.registries.NamespacedWrapper", remap = false)
public abstract class NamespacedWrapperMixin<T> {
    @SuppressWarnings("unchecked")
    @Inject(method = "get(Lnet/minecraft/resources/Identifier;)Ljava/util/Optional;", at = @At("RETURN"), cancellable = true, remap = false)
    private void chromeneon$oldName(Identifier name, CallbackInfoReturnable<Optional<Holder.Reference<T>>> info) {
        if (name == null || info.getReturnValue().isPresent()) return;
        Registry<T> registry = (Registry<T>) (Object) this;
        Identifier now = ModBlocks.now(registry.key(), name);
        if (now != null) info.setReturnValue(registry.get(now));
    }

    @SuppressWarnings("unchecked")
    @Inject(method = "get(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;", at = @At("RETURN"), cancellable = true, remap = false)
    private void chromeneon$oldKey(ResourceKey<T> key, CallbackInfoReturnable<Optional<Holder.Reference<T>>> info) {
        if (key == null || info.getReturnValue().isPresent()) return;
        Registry<T> registry = (Registry<T>) (Object) this;
        Identifier now = ModBlocks.now(registry.key(), key.identifier());
        if (now != null) info.setReturnValue(registry.get(now));
    }
}
