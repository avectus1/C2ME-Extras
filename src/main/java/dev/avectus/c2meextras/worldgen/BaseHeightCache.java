package dev.avectus.c2meextras.worldgen;

import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Remembers recent results of NoiseBasedChunkGenerator.getBaseHeight for one
 * RandomState. Structures (villages, jigsaw pieces, most mod structures) ask for the
 * height of the same columns many times while a chunk and its neighbours generate,
 * and every miss computes a whole noise column.
 * <p>
 * The result only depends on the column, the heightmap type, the world's build range,
 * the generator and its RandomState, so a stored value is always the value vanilla
 * would compute. The cache is a fixed-size table: a new entry simply replaces
 * whatever shared its slot, so it never grows and needs no locks.
 */
public final class BaseHeightCache {
    public static final boolean ENABLED = !"false".equalsIgnoreCase(System.getProperty("c2meextras.heightCache"));
    private static final int BITS = 14; // 16384 columns x types per RandomState
    private static final int MASK = (1 << BITS) - 1;

    private record Entry(int x, int z, int type, int minY, int height, Object generator, int value) {
    }

    private final AtomicReferenceArray<Entry> table = new AtomicReferenceArray<>(1 << BITS);

    private static int slot(int x, int z, int type) {
        int h = x * 0x9E3779B1 ^ z * 0x85EBCA77 ^ type * 0xC2B2AE3D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 13;
        return h & MASK;
    }

    /** The stored height, or Integer.MIN_VALUE if this exact column isn't stored. */
    public int get(int x, int z, int type, int minY, int height, Object generator) {
        Entry e = this.table.get(slot(x, z, type));
        if (e != null && e.x == x && e.z == z && e.type == type && e.minY == minY && e.height == height && e.generator == generator) {
            return e.value;
        }
        return Integer.MIN_VALUE;
    }

    public void put(int x, int z, int type, int minY, int height, Object generator, int value) {
        this.table.set(slot(x, z, type), new Entry(x, z, type, minY, height, generator, value));
    }

    /** Implemented on RandomState so each world's noise state carries its own cache. */
    public interface Holder {
        BaseHeightCache c2me_extras$heightCache();
    }
}
