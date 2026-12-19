package dev.avectus.c2meextras.mixin.fixes;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2BooleanFunction;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import net.minecraft.world.level.levelgen.structure.StructureCheck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * From FastChunkGen 0.51. C2ME makes StructureCheck's outer maps synchronized, but
 * each structure's inner Long2BooleanOpenHashMap is still written by checkStart on
 * many worldgen threads at once while storeFullResults removes from it, which can
 * corrupt the map (wrong structure placement checks, hangs or crashes).
 * <p>
 * Every access to an inner map now locks on that map. The expensive structure check
 * itself runs outside the lock, so structure checks still run in parallel.
 */
@Mixin(StructureCheck.class)
public abstract class StructureCheckMixin {

    @WrapOperation(
            method = "checkStart",
            at = @At(value = "INVOKE",
                    target = "Lit/unimi/dsi/fastutil/longs/Long2BooleanMap;computeIfAbsent(JLit/unimi/dsi/fastutil/longs/Long2BooleanFunction;)Z"),
            require = 0
    )
    private boolean c2me_extras$lockedFeatureCheck(Long2BooleanMap map, long key, Long2BooleanFunction compute,
                                                   Operation<Boolean> original) {
        synchronized (map) {
            if (map.containsKey(key)) return map.get(key);
        }
        boolean value = compute.get(key);
        synchronized (map) {
            if (map.containsKey(key)) return map.get(key);
            map.put(key, value);
            return value;
        }
    }

    @WrapOperation(
            method = "*",
            at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2BooleanMap;remove(J)Z"),
            require = 0
    )
    private static boolean c2me_extras$lockedRemove(Long2BooleanMap map, long key, Operation<Boolean> original) {
        synchronized (map) {
            return original.call(map, key);
        }
    }
}
