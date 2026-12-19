package dev.avectus.c2meextras;

import net.minecraft.server.level.WorldGenRegion;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Remembers which WorldGenRegion the current worldgen thread is working in
 * (port of FastChunkGen 0.51's CurrentWorldGenState). Used to answer mods that read
 * blocks from the real ServerLevel during world generation.
 */
public final class WorldGenRegionTracker {
    private static final ThreadLocal<WorldGenRegion> CURRENT = new ThreadLocal<>();
    private static final AtomicInteger ACTIVE = new AtomicInteger();

    private WorldGenRegionTracker() {
    }

    /** Starts tracking a region on this thread and returns the previous one, to restore later. */
    public static @Nullable WorldGenRegion push(WorldGenRegion region) {
        WorldGenRegion previous = CURRENT.get();
        CURRENT.set(region);
        ACTIVE.incrementAndGet();
        return previous;
    }

    public static void pop(@Nullable WorldGenRegion previous) {
        ACTIVE.decrementAndGet();
        if (previous == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(previous);
        }
    }

    /** Cheap check so normal block reads skip the ThreadLocal when no thread is generating. */
    public static boolean anyActive() {
        return ACTIVE.get() > 0;
    }

    public static @Nullable WorldGenRegion current() {
        return CURRENT.get();
    }
}
