package dev.avectus.c2meextras.mixin.compat.c2me_rewrites_chunk_system;

import dev.avectus.c2meextras.UnloadingChunkTracker;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A blocking getChunk on the server thread for a chunk whose unload callbacks are
 * running would wait for its own unload and freeze the server (C2ME-neoforge#98).
 * Hand out the chunk being unloaded instead, like vanilla does.
 */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheUnloadingMixin {
    @Shadow @Final Thread mainThread;
    @Shadow @Final ServerLevel level;

    @Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void c2me_extras$answerUnloadingChunk(int x, int z, ChunkStatus status, boolean load,
                                                 CallbackInfoReturnable<ChunkAccess> cir) {
        if (Thread.currentThread() != this.mainThread) return;
        LevelChunk unloading = UnloadingChunkTracker.get(this.level, x, z);
        if (unloading != null) {
            cir.setReturnValue(unloading);
        }
    }
}
