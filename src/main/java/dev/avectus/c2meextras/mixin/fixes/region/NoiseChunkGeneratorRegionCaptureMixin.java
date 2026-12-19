package dev.avectus.c2meextras.mixin.fixes.region;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.avectus.c2meextras.WorldGenRegionTracker;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;

/** Tracks the region while the first mobs of a new chunk spawn (mods' finalizeSpawn often reads the level). */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseChunkGeneratorRegionCaptureMixin {

    @WrapMethod(method = "spawnOriginalMobs", require = 0)
    private void c2me_extras$trackRegion(WorldGenRegion region, Operation<Void> original) {
        WorldGenRegion previous = WorldGenRegionTracker.push(region);
        try {
            original.call(region);
        } finally {
            WorldGenRegionTracker.pop(previous);
        }
    }
}
