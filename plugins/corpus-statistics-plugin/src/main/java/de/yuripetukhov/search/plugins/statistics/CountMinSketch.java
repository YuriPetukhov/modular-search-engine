package de.yuripetukhov.search.plugins.statistics;

final class CountMinSketch {

    private final int depth;
    private final int width;
    private final long[][] table;

    CountMinSketch(int depth, int width) {
        if (depth <= 0 || width <= 0) {
            throw new IllegalArgumentException(
                    "Count-Min Sketch dimensions must be positive"
            );
        }
        this.depth = depth;
        this.width = width;
        this.table = new long[depth][width];
    }

    void add(String value) {
        for (int row = 0; row < depth; row++) {
            table[row][index(value, row)]++;
        }
    }

    long estimate(String value) {
        long result = Long.MAX_VALUE;
        for (int row = 0; row < depth; row++) {
            result = Math.min(result, table[row][index(value, row)]);
        }
        return result == Long.MAX_VALUE ? 0L : result;
    }

    long memoryBytesApprox() {
        return (long) depth * width * Long.BYTES;
    }

    String description() {
        return "Count-Min Sketch{depth=" + depth
                + ", width=" + width
                + "}";
    }

    private int index(String value, int row) {
        long hash = Hashing.hash64(
                value,
                0x632be59bd9b4e019L + 0x9e3779b97f4a7c15L * row
        );
        return Math.floorMod(hash, width);
    }
}
