package dev.avectus.c2meextras.mixin.fixes.height;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.avectus.c2meextras.worldgen.BaseHeightCache;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Serves repeated getBaseHeight calls for the same column from the RandomState's
 * cache instead of computing the noise column again. Idea from Three Dash Structure
 * Optimizer (DIVI, MIT); rewritten as a bounded, lock-free cache.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorHeightCacheMixin {

    @WrapMethod(method = "getBaseHeight")
    private int c2me_extras$cachedBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState, Operation<Integer> original) {
        if (!BaseHeightCache.ENABLED || !((Object) randomState instanceof BaseHeightCache.Holder holder) || level == null) {
            return original.call(x, z, type, level, randomState);
        }
        BaseHeightCache cache = holder.c2me_extras$heightCache();
        int minY = level.getMinBuildHeight();
        int height = level.getHeight();
        int t = type.ordinal();
        int stored = cache.get(x, z, t, minY, height, this);
        if (stored != Integer.MIN_VALUE) return stored;
        int value = original.call(x, z, type, level, randomState);
        cache.put(x, z, t, minY, height, this, value);
        return value;
    }
}
