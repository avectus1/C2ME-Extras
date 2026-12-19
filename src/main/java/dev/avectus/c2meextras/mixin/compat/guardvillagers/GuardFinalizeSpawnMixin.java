package dev.avectus.c2meextras.mixin.compat.guardvillagers;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Guard Villagers spawns guards inside village pieces while the structure is
 * being placed. With C2ME that runs on a worldgen worker thread, and
 * {@code Guard#finalizeSpawn} looks up the biome on {@code this.level()} (the real
 * ServerLevel) instead of the WorldGenRegion it was given. Reading the ServerLevel
 * from a worker thread asks the server thread for the chunk and blocks the worker,
 * which can stall or deadlock chunk generation.
 * <p>
 * Fix: do the biome lookup on the level passed to finalizeSpawn. For normal spawns
 * that is the same ServerLevel, so nothing changes outside world generation.
 */
@Pseudo
@Mixin(targets = "tallestegg.guardvillagers.common.entities.Guard")
public abstract class GuardFinalizeSpawnMixin {

    @WrapOperation(
            method = "finalizeSpawn",
            at = @At(value = "INVOKE",
                    target = "Ltallestegg/guardvillagers/common/entities/Guard;getVariantFromBiome(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Ljava/lang/String;"),
            require = 0
    )
    private String c2me_extras$biomeFromSpawnLevel(LevelAccessor level, BlockPos pos, Operation<String> original,
                                                   @Local(argsOnly = true) ServerLevelAccessor spawnLevel) {
        return original.call(spawnLevel != null ? spawnLevel : level, pos);
    }
}
