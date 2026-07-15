package de.yuripetukhov.search.plugins.statistics;

import java.nio.charset.StandardCharsets;

final class Hashing {

    private static final long FNV_OFFSET_BASIS = 0xcbf29ce484222325L;
    private static final long FNV_PRIME = 0x100000001b3L;

    private Hashing() {
    }

    static long hash64(String value, long seed) {
        long hash = FNV_OFFSET_BASIS ^ seed;
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        for (byte current : bytes) {
            hash ^= current & 0xffL;
            hash *= FNV_PRIME;
        }
        return mix64(hash);
    }

    static long mix64(long value) {
        long result = value;
        result ^= result >>> 33;
        result *= 0xff51afd7ed558ccdL;
        result ^= result >>> 33;
        result *= 0xc4ceb9fe1a85ec53L;
        result ^= result >>> 33;
        return result;
    }
}
