/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.BrushSettings;
import dev.terrainpainter.core.ColumnRules;
import dev.terrainpainter.core.MapSettings;
import dev.terrainpainter.core.Placement;
import dev.terrainpainter.core.Structure;
import dev.terrainpainter.core.VoxelLayer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TerrainMap {
    public static final int MIN_SIZE = 16;
    public static final int MAX_SIZE = 2048;
    public static final String DEFAULT_BLOCK = "minecraft:grass_block";
    public final int width;
    public final int length;
    public final MapSettings settings;
    final short[] heights;
    final short[] blocks;
    short[] depths;
    short[] unders;
    private final List<String> palette = new ArrayList<String>();
    private final Map<String, Integer> paletteLookup = new HashMap<String, Integer>();
    public final VoxelLayer voxels = new VoxelLayer();
    private List<Placement> placements = new ArrayList<Placement>();
    private final Map<String, Structure> assets = new HashMap<String, Structure>();
    final List<int[]> taps = new ArrayList<int[]>();

    public TerrainMap(int width, int length, MapSettings settings) {
        if (width < 16 || width > 2048 || length < 16 || length > 2048) {
            throw new IllegalArgumentException("Unsupported map size " + width + "x" + length);
        }
        this.width = width;
        this.length = length;
        this.settings = settings;
        this.heights = new short[width * length];
        this.blocks = new short[width * length];
        Arrays.fill(this.heights, (short)MapSettings.clampSurface(settings.baseHeight));
        this.paletteIndex(DEFAULT_BLOCK);
    }

    public boolean contains(int x, int z) {
        return x >= 0 && z >= 0 && x < this.width && z < this.length;
    }

    public int index(int x, int z) {
        return z * this.width + x;
    }

    public int height(int x, int z) {
        return this.heights[this.index(x, z)];
    }

    public void setHeight(int x, int z, int y) {
        this.heights[this.index((int)x, (int)z)] = (short)MapSettings.clampSurface(y);
    }

    public int blockIndex(int x, int z) {
        return this.blocks[this.index(x, z)];
    }

    public String block(int x, int z) {
        return this.palette.get(this.blocks[this.index(x, z)]);
    }

    public void setBlock(int x, int z, String id) {
        this.blocks[this.index((int)x, (int)z)] = (short)this.paletteIndex(id);
    }

    void ensureLayers() {
        if (this.depths != null) {
            return;
        }
        this.depths = new short[this.width * this.length];
        this.unders = new short[this.width * this.length];
        Arrays.fill(this.depths, (short)-1);
        Arrays.fill(this.unders, (short)-1);
    }

    public int depth(int x, int z) {
        int stored = this.depths == null ? -1 : this.depths[this.index(x, z)];
        return stored < 0 ? this.settings.fillerDepth : stored;
    }

    public int underIndex(int x, int z) {
        return this.unders == null ? -1 : this.unders[this.index(x, z)];
    }

    public String underBlock(int x, int z) {
        if (this.depth(x, z) == 0) {
            return ColumnRules.baseFor(this.height(x, z) - 1, this.settings);
        }
        int under = this.underIndex(x, z);
        return under < 0 ? ColumnRules.fillerFor(this.block(x, z)) : this.palette.get(under);
    }

    public int paletteIndex(String id) {
        Integer existing = this.paletteLookup.get(id);
        if (existing != null) {
            return existing;
        }
        if (this.palette.size() >= Short.MAX_VALUE) {
            throw new IllegalStateException("Palette full");
        }
        this.palette.add(id);
        this.paletteLookup.put(id, this.palette.size() - 1);
        return this.palette.size() - 1;
    }

    public int paletteSize() {
        return this.palette.size();
    }

    public String paletteId(int i) {
        return this.palette.get(i);
    }

    public List<Placement> placements() {
        return this.placements;
    }

    void setPlacements(List<Placement> list) {
        this.placements = new ArrayList<Placement>(list);
    }

    public Structure asset(String key) {
        return this.assets.get(key);
    }

    public void addAsset(Structure s) {
        this.assets.put(s.key, s);
    }

    int tap(int x, int y, int z, int base, BrushSettings brush) {
        double near = Math.max(3.0, (double)base / 2.0);
        int repeats = 0;
        for (int[] t : this.taps) {
            double d = (t[0] - x) * (t[0] - x) + (t[1] - y) * (t[1] - y) + (t[2] - z) * (t[2] - z);
            if (!(d <= near * near)) continue;
            ++repeats;
        }
        this.taps.add(new int[]{x, y, z});
        double radius = (double)base * Math.pow(1.0 - (double)brush.pointsShrink / 100.0, repeats);
        return (int)Math.max((long)Math.min(brush.pointsMin, base), Math.round(radius));
    }

    public TerrainMap resized(int newWidth, int newLength) {
        TerrainMap out = new TerrainMap(newWidth, newLength, this.settings);
        int offsetX = (newWidth - this.width) / 2;
        int offsetZ = (newLength - this.length) / 2;
        for (int z = 0; z < this.length; ++z) {
            for (int x = 0; x < this.width; ++x) {
                if (!out.contains(x + offsetX, z + offsetZ)) continue;
                out.setHeight(x + offsetX, z + offsetZ, this.height(x, z));
                out.setBlock(x + offsetX, z + offsetZ, this.block(x, z));
                if (this.depths == null) continue;
                out.ensureLayers();
                int from = this.index(x, z);
                int to = out.index(x + offsetX, z + offsetZ);
                out.depths[to] = this.depths[from];
                out.unders[to] = (short)(this.unders[from] < 0 ? -1 : (short)out.paletteIndex(this.palette.get(this.unders[from])));
            }
        }
        VoxelLayer from = this.voxels;
        HashMap unused = new HashMap();
        from.allSections().forEach((id, data) -> {
            int key = (int)(id / 24L);
            int baseY = -64 + (int)(id % 24L) * 16;
            for (int c = 0; c < 4096; ++c) {
                int v = data[c];
                int x = (key & 0xFFFF) * 16 + (c & 0xF) + offsetX;
                int z = (key >> 16) * 16 + (c >> 4 & 0xF) + offsetZ;
                if (v == 0 || !out.contains(x, z)) continue;
                if (v >= 2) {
                    v = 2 + out.paletteIndex(this.palette.get(v - 2));
                }
                out.voxels.set(x, baseY + (c >> 8), z, v, unused);
            }
        });
        out.assets.putAll(this.assets);
        for (Placement p : this.placements) {
            Placement moved = new Placement(p.key(), p.x() + offsetX, p.z() + offsetZ, p.width(), p.length(), p.rotation(), p.mirror(), p.align(), p.sink());
            if (moved.x() < 0 || moved.z() < 0 || moved.x() + moved.width() > newWidth || moved.z() + moved.length() > newLength) continue;
            out.placements.add(moved);
        }
        return out;
    }
}

