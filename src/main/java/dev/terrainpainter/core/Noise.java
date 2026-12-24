/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

public final class Noise {
    private Noise() {
    }

    public static long hash(int x, int z, long seed) {
        long h = seed + (long)x * -7046029254386353131L + (long)z * -4417276706812531889L;
        h = (h ^ h >>> 30) * -4658895280553007687L;
        h = (h ^ h >>> 27) * -7723592293110705685L;
        return h ^ h >>> 31;
    }

    public static double unit(int x, int z, long seed) {
        return (double)(Noise.hash(x, z, seed) >>> 11) * (double)1.110223E-16f;
    }

    public static double patch(int x, int z, int size, long seed) {
        if (size <= 1) {
            return Noise.unit(x, z, seed);
        }
        int cellX = Math.floorDiv(x, size);
        int cellZ = Math.floorDiv(z, size);
        double best = Double.MAX_VALUE;
        int bestX = cellX;
        int bestZ = cellZ;
        for (int dz = -1; dz <= 1; ++dz) {
            for (int dx = -1; dx <= 1; ++dx) {
                double pz;
                int cx = cellX + dx;
                int cz = cellZ + dz;
                double px = ((double)cx + Noise.unit(cx, cz, seed ^ 0x51L)) * (double)size;
                double d = (px - (double)x) * (px - (double)x) + ((pz = ((double)cz + Noise.unit(cx, cz, seed ^ 0xA7L)) * (double)size) - (double)z) * (pz - (double)z);
                if (!(d < best)) continue;
                best = d;
                bestX = cx;
                bestZ = cz;
            }
        }
        return Noise.unit(bestX, bestZ, seed ^ 0x3C9L);
    }
}

