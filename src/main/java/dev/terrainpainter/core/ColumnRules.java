/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.MapSettings;
import dev.terrainpainter.core.TerrainMap;
import java.util.Set;

public final class ColumnRules {
    private static final Set<String> SOIL = Set.of("grass_block", "dirt", "coarse_dirt", "rooted_dirt", "podzol", "mycelium", "farmland", "dirt_path", "moss_block", "snow_block", "snow");
    private static final Set<String> SELF = Set.of("netherrack", "end_stone", "deepslate", "sandstone", "red_sandstone", "blackstone", "basalt", "mud", "terracotta", "clay");

    private ColumnRules() {
    }

    public static Column column(TerrainMap map, int worldX, int worldZ) {
        int x = worldX + map.width / 2;
        int z = worldZ + map.length / 2;
        if (map.contains(x, z)) {
            return new Column(map.height(x, z), map.blockIndex(x, z), null, map.depth(x, z), map.underIndex(x, z));
        }
        int filler = map.settings.fillerDepth;
        return switch (map.settings.edgeMode) {
            default -> throw new MatchException(null, null);
            case MapSettings.EdgeMode.OCEAN -> new Column(MapSettings.clampSurface(map.settings.seaLevel - 20), -1, "minecraft:sand", filler, -1);
            case MapSettings.EdgeMode.FLAT -> new Column(MapSettings.clampSurface(map.settings.baseHeight), -1, "minecraft:grass_block", filler, -1);
            case MapSettings.EdgeMode.VOID -> new Column(-65, -1, null, 0, -1);
        };
    }

    public static Layer layerAt(int y, Column column, MapSettings settings) {
        if (column.isVoid()) {
            return Layer.AIR;
        }
        if (y <= -64) {
            return Layer.BEDROCK;
        }
        if (y > column.surface()) {
            return y <= settings.seaLevel ? Layer.WATER : Layer.AIR;
        }
        if (y == column.surface()) {
            return Layer.SURFACE;
        }
        return y >= column.surface() - column.depth() ? Layer.FILLER : Layer.BASE;
    }

    public static int deformDepth(int depth, int moved, boolean anchored, int anchorDepth) {
        if (depth == 0) {
            return 0;
        }
        int result = !anchored ? depth + moved : (moved >= 0 ? (depth > anchorDepth ? depth + moved : depth) : depth - Math.max(0, Math.min(depth, anchorDepth - moved) - anchorDepth));
        return Math.max(0, Math.min(384, result));
    }

    public static String fillerFor(String surface) {
        String path = surface.substring(surface.indexOf(58) + 1);
        if (SOIL.contains(path)) {
            return "minecraft:dirt";
        }
        if (path.equals("sand")) {
            return "minecraft:sandstone";
        }
        if (path.equals("red_sand")) {
            return "minecraft:red_sandstone";
        }
        if (SELF.contains(path) || path.endsWith("_terracotta") && !path.endsWith("glazed_terracotta")) {
            return surface;
        }
        return "minecraft:stone";
    }

    public static String baseFor(int y, MapSettings settings) {
        if (!settings.stoneBlock.equals("auto")) {
            return settings.stoneBlock;
        }
        return y < 0 ? "minecraft:deepslate" : "minecraft:stone";
    }

    public record Column(int surface, int paletteIndex, String edgeBlock, int depth, int under) {
        public boolean isVoid() {
            return this.paletteIndex < 0 && this.edgeBlock == null;
        }
    }

    public static enum Layer {
        BEDROCK,
        BASE,
        FILLER,
        SURFACE,
        WATER,
        AIR;

    }
}

