package de.yuripetukhov.search.plugins.statistics;

import java.util.Arrays;

final class HyperLogLog {

    private final int precision;
    private final int registerCount;
    private final byte[] registers;

    HyperLogLog(int precision) {
        if (precision < 4 || precision > 16) {
            throw new IllegalArgumentException(
                    "HyperLogLog precision must be from 4 to 16"
            );
        }
        this.precision = precision;
        this.registerCount = 1 << precision;
        this.registers = new byte[registerCount];
    }

    void add(String value) {
        long hash = Hashing.hash64(value, 0x9e3779b97f4a7c15L);
        int index = (int) (hash & (registerCount - 1));
        long remaining = hash >>> precision;
        int rank = rank(remaining, 64 - precision);
        if (rank > registers[index]) {
            registers[index] = (byte) rank;
        }
    }

    long estimate() {
        double alpha = alpha(registerCount);
        double harmonicSum = 0.0;
        int zeroRegisters = 0;

        for (byte register : registers) {
            int value = Byte.toUnsignedInt(register);
            harmonicSum += Math.pow(2.0, -value);
            if (value == 0) {
                zeroRegisters++;
            }
        }

        double rawEstimate = alpha * registerCount * registerCount
                / harmonicSum;

        if (rawEstimate <= 2.5 * registerCount && zeroRegisters > 0) {
            rawEstimate = registerCount
                    * Math.log((double) registerCount / zeroRegisters);
        }

        return Math.max(0L, Math.round(rawEstimate));
    }

    long memoryBytesApprox() {
        return registers.length;
    }

    @Override
    public String toString() {
        return "HyperLogLog{m=" + registerCount
                + ", nonZero=" + (registerCount - zeroRegisters())
                + "}";
    }

    private int zeroRegisters() {
        int result = 0;
        for (byte register : registers) {
            if (register == 0) {
                result++;
            }
        }
        return result;
    }

    private int rank(long value, int maxBits) {
        if (value == 0L) {
            return maxBits + 1;
        }
        return Long.numberOfLeadingZeros(value) - precision + 1;
    }

    private double alpha(int m) {
        return switch (m) {
            case 16 -> 0.673;
            case 32 -> 0.697;
            case 64 -> 0.709;
            default -> 0.7213 / (1.0 + 1.079 / m);
        };
    }
}
