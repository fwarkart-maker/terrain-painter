/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

public final class MapShader {
    private static final int WATER = 4159204;

    private MapShader() {
    }

    public static int shade(int rgb, int height, int northHeight, int seaLevel) {
        double light = 1.0 + (double)Math.max(-4, Math.min(4, height - northHeight)) * 0.07 + (double)Math.max(-40, Math.min(80, height - 64)) * 0.003;
        int r = MapShader.channel(rgb >> 16 & 0xFF, light);
        int g = MapShader.channel(rgb >> 8 & 0xFF, light);
        int b = MapShader.channel(rgb & 0xFF, light);
        if (height < seaLevel) {
            double depth = Math.min(0.9, 0.45 + (double)(seaLevel - height) * 0.025);
            r = MapShader.mix(r, 63, depth);
            g = MapShader.mix(g, 118, depth);
            b = MapShader.mix(b, 228, depth);
        }
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int channel(int value, double light) {
        return (int)Math.max(0.0, Math.min(255.0, (double)value * light));
    }

    private static int mix(int a, int b, double amount) {
        return (int)((double)a + (double)(b - a) * amount);
    }
}

