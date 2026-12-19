package dev.avectus.c2meextras.mixin.fixes.region;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.avectus.c2meextras.WorldGenRegionTracker;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;

/** Tracks the region while features and structures are placed (FastChunkGen 0.51 region capture). */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorRegionCaptureMixin {

    @WrapMethod(method = "applyBiomeDecoration", require = 0)
    private void c2me_extras$trackRegion(WorldGenLevel level, ChunkAccess chunk, StructureManager structures,
                                        Operation<Void> original) {
        if (!(level instanceof WorldGenRegion region)) {
            original.call(level, chunk, structures);
            return;
        }
        WorldGenRegion previous = WorldGenRegionTracker.push(region);
        try {
            original.call(level, chunk, structures);
        } finally {
            WorldGenRegionTracker.pop(previous);
        }
    }
}
