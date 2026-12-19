package dev.avectus.c2meextras;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;

/**
 * Fix for RelativityMC/C2ME-neoforge#98 (based on RhineJTG's patch, MIT).
 * <p>
 * C2ME runs chunk unload callbacks (ChunkEvent.Unload, BlockEntity#onChunkUnloaded,
 * entity unloading) on the server thread while the chunk is mid-downgrade, and that
 * can happen nested inside a blocking getChunk. If a callback asks for the chunk that
 * is being unloaded (AE2 cables notifying neighbours, Mekanism, FTB Chunks...), the
 * blocking getChunk waits for the downgrade that is further up the same stack and the
 * server thread parks forever.
 * <p>
 * While those callbacks run, the chunk is tracked here and sync getChunk calls for it
 * get the chunk directly, as in vanilla. Server thread only.
 */
public final class UnloadingChunkTracker {
    private static final IdentityHashMap<ServerLevel, Long2ObjectOpenHashMap<LevelChunk>> UNLOADING = new IdentityHashMap<>();

    private UnloadingChunkTracker() {
    }

    public static Scope begin(ServerLevel level, LevelChunk chunk) {
        Long2ObjectOpenHashMap<LevelChunk> map = UNLOADING.computeIfAbsent(level, k -> new Long2ObjectOpenHashMap<>());
        long pos = chunk.getPos().toLong();
        LevelChunk previous = map.put(pos, chunk);
        return new Scope(level, pos, previous);
    }

    public static @Nullable LevelChunk get(ServerLevel level, int x, int z) {
        if (UNLOADING.isEmpty()) return null;
        Long2ObjectOpenHashMap<LevelChunk> map = UNLOADING.get(level);
        return map == null ? null : map.get(ChunkPos.asLong(x, z));
    }

    public static final class Scope implements AutoCloseable {
        private final ServerLevel level;
        private final long pos;
        private final @Nullable LevelChunk previous;

        private Scope(ServerLevel level, long pos, @Nullable LevelChunk previous) {
            this.level = level;
            this.pos = pos;
            this.previous = previous;
        }

        @Override
        public void close() {
            Long2ObjectOpenHashMap<LevelChunk> map = UNLOADING.get(this.level);
            if (map == null) return;
            if (this.previous != null) {
                map.put(this.pos, this.previous);
            } else {
                map.remove(this.pos);
                if (map.isEmpty()) UNLOADING.remove(this.level);
            }
        }
    }
}
