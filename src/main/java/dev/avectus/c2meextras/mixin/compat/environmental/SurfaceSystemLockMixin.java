package dev.avectus.c2meextras.mixin.compat.environmental;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.SurfaceSystem;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Same fix as Environmental Surface Fix 1.0.0. Before 5.1.0, Environmental's
 * SurfaceSystemMixin kept the Pine Barrens stone raises in fields of SurfaceSystem,
 * which is shared by every chunk of a dimension. With chunks generating in parallel,
 * one chunk used another chunk's heights and left floating stone. Surface building
 * runs one chunk at a time per dimension.
 * <p>
 * Only applied with Environmental older than 5.1.0 (see C2MEExtrasMixinPlugin):
 * 5.1.0+ keeps that data per call, so it is already safe and stays fully parallel.
 */
@Mixin(SurfaceSystem.class)
public abstract class SurfaceSystemLockMixin {

    @WrapMethod(method = "buildSurface", require = 0)
    private void c2me_extras$oneChunkAtATime(RandomState randomState, BiomeManager biomes, Registry<Biome> biomeRegistry,
                                            boolean legacyRandom, WorldGenerationContext context, ChunkAccess chunk,
                                            NoiseChunk noiseChunk, SurfaceRules.RuleSource rules, Operation<Void> original) {
        synchronized (this) {
            original.call(randomState, biomes, biomeRegistry, legacyRandom, context, chunk, noiseChunk, rules);
        }
    }
}
