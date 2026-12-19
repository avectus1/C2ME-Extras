package dev.avectus.c2meextras.mixin.compat.industrialupgrade;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * C2ME-neoforge#43. Industrial Upgrade's gas and oil features keep per-placement
 * state in fields of the feature itself (WorldGenGas: block/typeGas, WorldGenOil:
 * spreadBlock). A Feature is a single shared instance, so with C2ME two worldgen
 * threads overwrite each other's state mid-placement. These features are rare, so
 * running one placement at a time per feature costs almost nothing.
 */
@Pseudo
@Mixin(targets = {"com.denfop.world.WorldGenGas", "com.denfop.world.WorldGenOil"})
public abstract class FeaturePlaceLockMixin {

    @WrapMethod(method = "place", require = 0)
    private boolean c2me_extras$placeOneAtATime(FeaturePlaceContext<?> context, Operation<Boolean> original) {
        synchronized (this) {
            return original.call(context);
        }
    }
}
