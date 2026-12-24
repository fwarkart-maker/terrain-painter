/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.ColumnRules;
import dev.terrainpainter.core.MapSettings;
import dev.terrainpainter.core.Placement;
import dev.terrainpainter.core.Structure;
import dev.terrainpainter.core.TerrainMap;
import dev.terrainpainter.core.VoxelLayer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Composer {
    public static final int AIR = 0;
    public static final int BEDROCK = 1;
    public static final int WATER = 2;
    public static final int BASE_LOW = 3;
    public static final int BASE_UP = 4;
    public static final int BLOCK = 0x10000000;
    public static final int AUTO_FILLER = 0x20000000;
    public static final int EDGE_SURFACE = 0x30000000;
    public static final int EDGE_FILLER = 0x40000000;
    public static final int STRUCTURE = 0x50000000;
    public final TerrainMap map;
    public final List<Placed> placed = new ArrayList<Placed>();
    private final Map<Integer, List<Placed>> buckets = new HashMap<Integer, List<Placed>>();

    public Composer(TerrainMap map) {
        this.map = map;
        for (Placement p : map.placements()) {
            Structure s = map.asset(p.key());
            if (s == null) continue;
            Placed entry = new Placed(p, s, p.baseY(map), this.placed.size());
            this.placed.add(entry);
            for (int cz = p.z() >> 4; cz <= p.z() + p.length() - 1 >> 4; ++cz) {
                for (int cx = p.x() >> 4; cx <= p.x() + p.width() - 1 >> 4; ++cx) {
                    this.buckets.computeIfAbsent(cz << 16 | cx & 0xFFFF, k -> new ArrayList()).add(entry);
                }
            }
        }
    }

    public Column column(int x, int z) {
        ColumnRules.Column ground = ColumnRules.column(this.map, x - this.map.width / 2, z - this.map.length / 2);
        boolean inside = this.map.contains(x, z);
        return new Column(x, z, ground, inside ? this.map.voxels.column(x, z) : null, this.buckets.get(z >> 4 << 16 | x >> 4 & 0xFFFF), this.map.settings.seaLevel);
    }

    public boolean simple(int x, int z) {
        return this.map.voxels.column(x, z) == null && !this.buckets.containsKey(z >> 4 << 16 | x >> 4 & 0xFFFF);
    }

    public int solidTop(Column c) {
        for (int y = c.top; y > -64; --y) {
            int code = this.at(c, y);
            if (code == 2 || this.id(code, y) == null) continue;
            return y;
        }
        return -64;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public int at(Column c, int y) {
        if (c.placed != null && y > -64) {
            for (int i = c.placed.size() - 1; i >= 0; --i) {
                Placed p = c.placed.get(i);
                int state = p.placement.stateAt(p.structure, c.x, y - p.baseY, c.z);
                if (state >= 0) {
                    return 0x50000000 | p.number << 12 | state;
                }
                if (y >= p.baseY || y <= c.ground.surface() || !this.supports(p, c)) continue;
                return Composer.filler(c.ground);
            }
        }
        if (y > -64 && c.voxels != null) {
            int v = VoxelLayer.get(c.voxels, c.x, y, c.z);
            if (v >= 2) {
                return 0x10000000 | v - 2;
            }
            if (v == 1) {
                if (y <= c.ground.surface()) return 0;
                if (y > this.map.settings.seaLevel) return 0;
                return 2;
            }
        }
        switch (ColumnRules.layerAt(y, c.ground, this.map.settings)) {
            default: {
                throw new MatchException(null, null);
            }
            case BEDROCK: {
                return 1;
            }
            case BASE: {
                if (y >= 0) return 4;
                return 3;
            }
            case FILLER: {
                int n = Composer.filler(c.ground);
                return n;
            }
            case SURFACE: {
                if (c.ground.paletteIndex() < 0) return 0x30000000;
                int n = 0x10000000 | c.ground.paletteIndex();
                return n;
            }
            case WATER: {
                return 2;
            }
            case AIR: {
                return 0;
            }
        }
    }

    private boolean supports(Placed p, Column c) {
        int state = p.placement.stateAt(p.structure, c.x, 0, c.z);
        return state >= 0 && !p.structure.palette.get(state).name().equals("minecraft:air");
    }

    private static int filler(ColumnRules.Column ground) {
        if (ground.under() >= 0) {
            return 0x10000000 | ground.under();
        }
        return ground.paletteIndex() >= 0 ? 0x20000000 | ground.paletteIndex() : 0x40000000;
    }

    public String id(int code, int y) {
        int index = code & 0xFFFFFFF;
        return switch (code & 0xF0000000) {
            case 0x10000000 -> this.map.paletteId(index);
            case 0x20000000 -> ColumnRules.fillerFor(this.map.paletteId(index));
            case 0x30000000 -> this.edgeBlock();
            case 0x40000000 -> ColumnRules.fillerFor(this.edgeBlock());
            case 0x50000000 -> {
                String name = this.placed.get((int)(index >> 12)).structure.palette.get(index & 0xFFF).name();
                if (name.endsWith(":air") || name.endsWith("_air")) {
                    yield null;
                }
                yield name;
            }
            default -> {
                switch (code) {
                    case 1: {
                        yield "minecraft:bedrock";
                    }
                    case 2: {
                        yield "minecraft:water";
                    }
                    case 3: {
                        yield ColumnRules.baseFor(-1, this.map.settings);
                    }
                    case 4: {
                        yield ColumnRules.baseFor(y, this.map.settings);
                    }
                }
                yield null;
            }
        };
    }

    public String edgeBlock() {
        return this.map.settings.edgeMode == MapSettings.EdgeMode.OCEAN ? "minecraft:sand" : "minecraft:grass_block";
    }

    public record Placed(Placement placement, Structure structure, int baseY, int number) {
    }

    public static final class Column {
        final int x;
        final int z;
        final ColumnRules.Column ground;
        final short[][] voxels;
        final List<Placed> placed;
        public final int top;

        private Column(int x, int z, ColumnRules.Column ground, short[][] voxels, List<Placed> placed, int sea) {
            this.x = x;
            this.z = z;
            this.ground = ground;
            this.voxels = voxels;
            this.placed = placed;
            int highest = ground.isVoid() ? -64 : Math.max(ground.surface(), sea);
            highest = Math.max(highest, VoxelLayer.top(voxels));
            if (placed != null) {
                for (Placed p : placed) {
                    highest = Math.max(highest, p.baseY + p.structure.sizeY - 1);
                }
            }
            this.top = Math.min(highest, 319);
        }
    }
}

