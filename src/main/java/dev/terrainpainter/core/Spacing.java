/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.Noise;

public final class Spacing {
    private static final long SEED = 97155042L;

    private Spacing() {
    }

    private static int jitter(int min, int max) {
        if (max <= min) {
            return 0;
        }
        return (int)Math.floor((-4.0 * (double)min + Math.sqrt(20.0 * (double)max * (double)max - 4.0 * (double)min * (double)min)) / 10.0 + 1.0E-9);
    }

    public static boolean isPoint(int x, int z, int min, int max) {
        int jitter = Spacing.jitter(min, max);
        int cell = min + jitter;
        int cellX = Math.floorDiv(x, cell);
        int cellZ = Math.floorDiv(z, cell);
        int px = cellX * cell + (int)(Noise.unit(cellX, cellZ, 97155042L) * (double)(jitter + 1));
        int pz = cellZ * cell + (int)(Noise.unit(cellX, cellZ, 97183445L) * (double)(jitter + 1));
        return x == px && z == pz;
    }
}

