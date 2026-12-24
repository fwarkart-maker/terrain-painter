/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.BrushSettings;
import dev.terrainpainter.core.BrushShape;
import dev.terrainpainter.core.ColumnRules;
import dev.terrainpainter.core.Edit;
import dev.terrainpainter.core.MapSettings;
import dev.terrainpainter.core.Noise;
import dev.terrainpainter.core.Placement;
import dev.terrainpainter.core.ScatterList;
import dev.terrainpainter.core.Spacing;
import dev.terrainpainter.core.Structure;
import dev.terrainpainter.core.TerrainMap;
import dev.terrainpainter.core.Tool;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;

public final class Stroke {
    private final TerrainMap map;
    private final BrushSettings brush;
    private final ScatterList scatter;
    private final long seed;
    private final short[] startHeights;
    private final short[] startBlocks;
    private final short[] startDepths;
    private final short[] startUnders;
    private final byte[] applied;
    private final BitSet touched;
    private boolean started;
    private final int[] lastSeen;
    private int travel;
    private List<Structure> structures = List.of();
    private final List<Placement> placementsBefore;
    private boolean placementsChanged;
    private final int tapsBefore;
    private int pointX;
    private int pointZ;
    private int pointRadius;
    private int lastX;
    private int lastZ;
    private int flattenTarget;

    public Stroke(TerrainMap map, BrushSettings brush, ScatterList scatter, long seed) {
        boolean deforms;
        this.map = map;
        this.brush = brush;
        this.scatter = scatter;
        this.seed = seed;
        this.startHeights = (short[])map.heights.clone();
        this.startBlocks = (short[])map.blocks.clone();
        boolean auto = brush.autoHeight != 0 && Stroke.supportsAutoHeight(brush.tool);
        this.lastSeen = auto ? new int[map.heights.length] : null;
        this.placementsBefore = new ArrayList<Placement>(map.placements());
        this.tapsBefore = map.taps.size();
        boolean bl = deforms = auto || brush.tool == Tool.RAISE || brush.tool == Tool.LOWER || brush.tool == Tool.POINTS;
        if (deforms) {
            map.ensureLayers();
        }
        this.startDepths = deforms ? (short[])map.depths.clone() : null;
        this.startUnders = deforms ? (short[])map.unders.clone() : null;
        this.applied = new byte[map.heights.length];
        this.touched = new BitSet(map.heights.length);
    }

    public static boolean supportsAutoHeight(Tool tool) {
        return tool == Tool.PAINT || tool == Tool.SCATTER || tool == Tool.POINTS;
    }

    public Stroke structures(List<Structure> list) {
        this.structures = list;
        return this;
    }

    private boolean structureScatter() {
        return this.brush.tool == Tool.SCATTER && this.brush.structureMode;
    }

    public void moveTo(int x, int z) {
        if (!this.started) {
            this.started = true;
            int n = this.flattenTarget = this.map.contains(x, z) ? this.map.height(x, z) : this.map.settings.baseHeight;
            if (this.structureScatter() && !this.brush.erase) {
                this.tryPlace(x, z, this.brush.maxDistance(), this.seed);
            }
            this.dab(x, z);
        } else {
            int distance = Math.max(Math.abs(x - this.lastX), Math.abs(z - this.lastZ));
            int spacing = Math.max(1, this.brush.radius / 3);
            int steps = (distance + spacing - 1) / spacing;
            for (int i = 1; i <= steps; ++i) {
                this.dab(this.lastX + Math.round((float)(x - this.lastX) * ((float)i / (float)steps)), this.lastZ + Math.round((float)(z - this.lastZ) * ((float)i / (float)steps)));
            }
        }
        this.lastX = x;
        this.lastZ = z;
    }

    private void dab(int cx, int cz) {
        int r = this.brush.radius;
        if (this.lastSeen != null) {
            int n = this.travel = this.started && (cx != this.lastX || cz != this.lastZ) ? this.travel + Math.max(1, r / 3) : this.travel;
        }
        if (this.brush.tool == Tool.POINTS) {
            this.point(cx, cz);
            if (this.lastSeen != null) {
                this.autoDab(cx, cz);
            }
            return;
        }
        if (this.lastSeen != null) {
            this.autoDab(cx, cz);
        }
        if (this.structureScatter() && this.brush.erase) {
            this.placementsChanged |= this.map.placements().removeIf(p -> this.brush.shape.weight(p.centreX() - cx, p.centreZ() - cz, r) > 0.0);
            return;
        }
        for (int z = Math.max(0, cz - r); z <= Math.min(this.map.length - 1, cz + r); ++z) {
            for (int x = Math.max(0, cx - r); x <= Math.min(this.map.width - 1, cx + r); ++x) {
                int i;
                int level;
                double weight = this.brush.shape.weight(x - cx, z - cz, r);
                if (weight <= 0.0 || (level = (int)Math.ceil(weight * 255.0)) <= (this.applied[i = this.map.index(x, z)] & 0xFF)) continue;
                this.applied[i] = (byte)level;
                this.apply(x, z, i, (double)level / 255.0);
            }
        }
    }

    private void apply(int x, int z, int i, double weight) {
        double strength = (double)this.brush.intensity / 100.0 * weight;
        short before = this.startHeights[i];
        switch (this.brush.tool) {
            case PAINT: {
                if (!(Noise.unit(x, z, this.seed) < strength)) break;
                this.set(i, this.brush.block);
                break;
            }
            case SCATTER: {
                String id;
                boolean allowed;
                if (this.brush.structureMode) {
                    this.scatterStructure(x, z, strength);
                    return;
                }
                boolean bl = allowed = !this.brush.spaced || Spacing.isPoint(x, z, this.brush.minSpacing(), this.brush.maxSpacing());
                if (!allowed || !(Noise.unit(x, z, this.seed) < strength) || (id = this.scatter.pick(Noise.patch(x, z, this.brush.patchSize, this.seed ^ 0x77777L))) == null) break;
                this.set(i, id);
                break;
            }
            case RAISE: 
            case LOWER: {
                int amount = (int)Math.floor(strength * 8.0 + Noise.unit(x, z, this.seed) * 0.999);
                if (this.brush.shape != BrushShape.SOFT) {
                    amount = Math.max(1, (int)Math.round(strength * 8.0));
                }
                this.setHeight(i, before + (this.brush.tool == Tool.RAISE ? amount : -amount));
                this.deformLayers(i, this.map.heights[i] - before);
                break;
            }
            case SMOOTH: {
                this.setHeight(i, (int)Math.round((double)before + (this.average(x, z) - (double)before) * strength));
                break;
            }
            case FLATTEN: {
                this.setHeight(i, (int)Math.round((double)before + (double)(this.flattenTarget - before) * strength));
                break;
            }
        }
    }

    private void autoDab(int cx, int cz) {
        int r = this.brush.radius;
        int now = this.travel + 1;
        for (int z = Math.max(0, cz - r); z <= Math.min(this.map.length - 1, cz + r); ++z) {
            for (int x = Math.max(0, cx - r); x <= Math.min(this.map.width - 1, cx + r); ++x) {
                double weight = this.brush.shape.weight(x - cx, z - cz, r);
                if (weight <= 0.0) continue;
                int i = this.map.index(x, z);
                boolean fresh = this.lastSeen[i] == 0 || now - this.lastSeen[i] > r / 2 + 1;
                this.lastSeen[i] = now;
                if (!fresh) continue;
                double amount = (double)(this.brush.autoStep * this.brush.intensity) / 100.0 * weight;
                int blocks = (int)Math.floor(amount + Noise.unit(x, z, this.seed + (long)now) * 0.999);
                this.setHeight(i, this.map.heights[i] + this.brush.autoHeight * blocks);
                this.deformLayers(i, this.map.heights[i] - this.startHeights[i]);
            }
        }
    }

    private void point(int cx, int cz) {
        if (this.started && this.pointRadius > 0 && Math.hypot(cx - this.pointX, cz - this.pointZ) < (double)this.pointRadius) {
            return;
        }
        int r = this.map.tap(cx, 0, cz, this.brush.radius, this.brush);
        this.pointX = cx;
        this.pointZ = cz;
        this.pointRadius = Math.max(1, r);
        double edge = (double)r + 0.5;
        for (int z = Math.max(0, cz - r); z <= Math.min(this.map.length - 1, cz + r); ++z) {
            for (int x = Math.max(0, cx - r); x <= Math.min(this.map.width - 1, cx + r); ++x) {
                double sq = edge * edge - (double)((x - cx) * (x - cx)) - (double)((z - cz) * (z - cz));
                if (sq <= 0.0) continue;
                int i = this.map.index(x, z);
                this.setHeight(i, this.map.heights[i] + (int)Math.round(Math.sqrt(sq) * (double)this.brush.intensity / 100.0));
                this.deformLayers(i, this.map.heights[i] - this.startHeights[i]);
            }
        }
    }

    private void scatterStructure(int x, int z, double strength) {
        if (Spacing.isPoint(x, z, this.brush.minDistance(), this.brush.maxDistance()) && Noise.unit(x, z, this.seed) < strength * (double)this.brush.density / 100.0) {
            this.tryPlace(x, z, this.brush.minDistance(), this.seed);
        }
    }

    private void tryPlace(int x, int z, int distance, long random) {
        if (this.structures.isEmpty() || !this.map.contains(x, z) || this.map.placements().size() >= 4000) {
            return;
        }
        long hash = Noise.hash(x, z, random ^ 0x51CEL);
        Structure s = this.structures.get((int)Math.floorMod(hash, (long)this.structures.size()));
        Placement p = Placement.centred(s, x, z, this.brush.rotate ? (int)(hash >>> 20 & 3L) : 0, this.brush.mirror && (hash >>> 30 & 1L) == 1L, this.brush.align, this.brush.sink);
        if (p.x() < 0 || p.z() < 0 || p.x() + p.width() > this.map.width || p.z() + p.length() > this.map.length) {
            return;
        }
        for (Placement other : this.map.placements()) {
            double dz;
            double dx = other.centreX() - p.centreX();
            if (dx * dx + (dz = (double)(other.centreZ() - p.centreZ())) * dz < (double)distance * (double)distance) {
                return;
            }
            int clip = p.clipDepth(other);
            if (clip <= 0 || this.brush.clipping && clip <= this.brush.clipDepth && !p.contains(other) && !other.contains(p)) continue;
            return;
        }
        this.map.addAsset(s);
        this.map.placements().add(p);
        this.placementsChanged = true;
    }

    private void deformLayers(int i, int moved) {
        int depth = this.startDepths[i] < 0 ? this.map.settings.fillerDepth : this.startDepths[i];
        int result = ColumnRules.deformDepth(depth, moved, this.brush.anchored, this.brush.anchorDepth);
        if (result == depth) {
            this.map.depths[i] = this.startDepths[i];
            this.map.unders[i] = this.startUnders[i];
            return;
        }
        this.map.depths[i] = (short)result;
        this.map.unders[i] = this.startUnders[i] >= 0 ? this.startUnders[i] : (short)this.map.paletteIndex(ColumnRules.fillerFor(this.map.paletteId(this.startBlocks[i])));
    }

    private double average(int x, int z) {
        long sum = 0L;
        int count = 0;
        for (int dz = -2; dz <= 2; ++dz) {
            for (int dx = -2; dx <= 2; ++dx) {
                if (!this.map.contains(x + dx, z + dz)) continue;
                sum += (long)this.startHeights[this.map.index(x + dx, z + dz)];
                ++count;
            }
        }
        return (double)sum / (double)count;
    }

    private void set(int i, String block) {
        this.map.blocks[i] = (short)this.map.paletteIndex(block);
        this.touched.set(i);
    }

    private void setHeight(int i, int y) {
        this.map.heights[i] = (short)MapSettings.clampSurface(y);
        this.touched.set(i);
    }

    public Edit finish() {
        int count = 0;
        int i = this.touched.nextSetBit(0);
        while (i >= 0) {
            if (this.changed(i)) {
                ++count;
            }
            i = this.touched.nextSetBit(i + 1);
        }
        int[] cells = new int[count];
        short[] oldH = new short[count];
        short[] newH = new short[count];
        short[] oldB = new short[count];
        short[] newB = new short[count];
        int n = 0;
        int i2 = this.touched.nextSetBit(0);
        while (i2 >= 0) {
            if (this.changed(i2)) {
                cells[n] = i2;
                oldH[n] = this.startHeights[i2];
                newH[n] = this.map.heights[i2];
                oldB[n] = this.startBlocks[i2];
                newB[n] = this.map.blocks[i2];
                ++n;
            }
            i2 = this.touched.nextSetBit(i2 + 1);
        }
        Edit.Layers layers = null;
        if (this.startDepths != null) {
            layers = new Edit.Layers(new short[count], new short[count], new short[count], new short[count]);
            for (int k = 0; k < count; ++k) {
                int i3 = cells[k];
                layers.oldDepths()[k] = this.startDepths[i3];
                layers.newDepths()[k] = this.map.depths[i3];
                layers.oldUnders()[k] = this.startUnders[i3];
                layers.newUnders()[k] = this.map.unders[i3];
            }
        }
        Edit edit = new Edit(cells, oldH, newH, oldB, newB, layers);
        if (!this.placementsChanged && this.map.taps.size() == this.tapsBefore) {
            return edit;
        }
        return edit.with(new Edit.Extras(Map.of(), Map.of(), this.placementsChanged ? this.placementsBefore : null, this.placementsChanged ? new ArrayList<Placement>(this.map.placements()) : null, Edit.added(this.map.taps, this.tapsBefore)));
    }

    private boolean changed(int i) {
        return this.map.heights[i] != this.startHeights[i] || this.map.blocks[i] != this.startBlocks[i] || this.startDepths != null && (this.map.depths[i] != this.startDepths[i] || this.map.unders[i] != this.startUnders[i]);
    }
}

