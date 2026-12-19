package dev.avectus.c2meextras.mixin.fixes;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.LongPredicate;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * From FastChunkGen 0.51. processUnloads runs chunksToUnload.removeIf(...), and the
 * predicate unloads entities. Mod callbacks fired while unloading can add or remove
 * chunks from that same set, which throws ConcurrentModificationException in the
 * middle of the iteration. Iterate over a snapshot instead.
 */
@Mixin(PersistentEntitySectionManager.class)
public abstract class PersistentEntitySectionManagerMixin {

    @WrapOperation(
            method = "processUnloads",
            at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/LongSet;removeIf(Lit/unimi/dsi/fastutil/longs/LongPredicate;)Z"),
            require = 0
    )
    private boolean c2me_extras$removeIfOnSnapshot(LongSet set, LongPredicate predicate, Operation<Boolean> original) {
        if (set.isEmpty()) return false;
        boolean changed = false;
        for (long key : set.toLongArray()) {
            if (set.contains(key) && predicate.test(key)) {
                set.remove(key);
                changed = true;
            }
        }
        return changed;
    }
}
