package dev.avectus.c2meextras.mixin.compat.c2me_rewrites_chunk_system;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.avectus.c2meextras.UnloadingChunkTracker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps the chunk reachable while C2ME runs its unload callbacks (C2ME-neoforge#98).
 * Covers both the async (default) and the sync chunk unload paths.
 */
@Pseudo
@Mixin(targets = {
        "com.ishland.c2me.rewrites.chunksystem.common.statuses.ReadFromDiskAsync",
        "com.ishland.c2me.rewrites.chunksystem.common.statuses.ReadFromDisk"
})
public abstract class ReadFromDiskUnloadMixin {

    @WrapOperation(
            method = {"lambda$downgradeFromThis$1", "lambda$downgradeFromThis$0"},
            at = @At(value = "INVOKE",
                    target = "Lcom/ishland/c2me/rewrites/chunksystem/common/fapi/LifecycleEventInvoker;invokeChunkUnload(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/LevelChunk;)V"),
            require = 0
    )
    private void c2me_extras$trackChunkUnloadEvent(ServerLevel level, LevelChunk chunk, Operation<Void> original) {
        try (var ignored = UnloadingChunkTracker.begin(level, chunk)) {
            original.call(level, chunk);
        }
    }

    @WrapOperation(
            method = {"lambda$downgradeFromThis$1", "lambda$downgradeFromThis$0"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;unload(Lnet/minecraft/world/level/chunk/LevelChunk;)V"),
            require = 0
    )
    private void c2me_extras$trackEntityUnload(ServerLevel level, LevelChunk chunk, Operation<Void> original) {
        try (var ignored = UnloadingChunkTracker.begin(level, chunk)) {
            original.call(level, chunk);
        }
    }
}
