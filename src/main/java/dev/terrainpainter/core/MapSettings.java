/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

public final class MapSettings {
    public static final int MIN_Y = -64;
    public static final int WORLD_HEIGHT = 384;
    public static final int MIN_SURFACE = -60;
    public static final int MAX_SURFACE = 300;
    public static final String AUTO = "auto";
    public int seaLevel = 62;
    public int baseHeight = 64;
    public int fillerDepth = 4;
    public String stoneBlock = "auto";
    public String biome = "minecraft:plains";
    public EdgeMode edgeMode = EdgeMode.OCEAN;
    public boolean features = false;
    public boolean structures = false;

    public static int clampSurface(int y) {
        return Math.max(-60, Math.min(300, y));
    }

    public static enum EdgeMode {
        OCEAN,
        FLAT,
        VOID;

    }
}

