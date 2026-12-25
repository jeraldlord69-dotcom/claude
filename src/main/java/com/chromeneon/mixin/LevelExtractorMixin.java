package com.chromeneon.mixin;

import com.chromeneon.cyberware.TimeSlow;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Draws slowed things smoothly between their moves. */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {
    @ModifyVariable(method = "extractEntity", at = @At("HEAD"), argsOnly = true)
    private float chromeneon$stretchTime(float partial, Entity entity) {
        return TimeSlow.stretch(entity, partial);
    }
}
