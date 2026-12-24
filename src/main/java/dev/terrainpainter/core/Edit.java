/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.Placement;
import dev.terrainpainter.core.TerrainMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Edit {
    private Extras extras;
    private final Layers layers;
    private final int[] cells;
    private final short[] oldHeights;
    private final short[] newHeights;
    private final short[] oldBlocks;
    private final short[] newBlocks;

    Edit(int[] cells, short[] oldHeights, short[] newHeights, short[] oldBlocks, short[] newBlocks, Layers layers) {
        this.layers = layers;
        this.cells = cells;
        this.oldHeights = oldHeights;
        this.newHeights = newHeights;
        this.oldBlocks = oldBlocks;
        this.newBlocks = newBlocks;
    }

    static Edit of(Extras extras) {
        Edit e = new Edit(new int[0], new short[0], new short[0], new short[0], new short[0], null);
        e.extras = extras;
        return e;
    }

    Edit with(Extras more) {
        this.extras = more;
        return this;
    }

    static List<int[]> added(List<int[]> taps, int from) {
        return new ArrayList<int[]>(taps.subList(from, taps.size()));
    }

    public int size() {
        return this.cells.length + (this.extras == null ? 0 : this.extras.cost());
    }

    int cost() {
        return (this.layers == null ? this.cells.length : this.cells.length * 2) + (this.extras == null ? 0 : this.extras.cost());
    }

    void apply(TerrainMap map, boolean forward) {
        short[] h = forward ? this.newHeights : this.oldHeights;
        short[] b = forward ? this.newBlocks : this.oldBlocks;
        for (int i = 0; i < this.cells.length; ++i) {
            map.heights[this.cells[i]] = h[i];
            map.blocks[this.cells[i]] = b[i];
        }
        if (this.extras != null) {
            List<Placement> placed;
            Map<Long, short[]> sections = forward ? this.extras.newSections() : this.extras.oldSections();
            sections.forEach((id, data) -> map.voxels.putSection((long)id, data == null ? null : (short[])data.clone()));
            List<Placement> list = placed = forward ? this.extras.newPlacements() : this.extras.oldPlacements();
            if (placed != null) {
                map.setPlacements(placed);
            }
            if (forward) {
                map.taps.addAll(this.extras.taps());
            } else {
                map.taps.subList(map.taps.size() - this.extras.taps().size(), map.taps.size()).clear();
            }
        }
        if (this.layers == null) {
            return;
        }
        map.ensureLayers();
        short[] d = forward ? this.layers.newDepths() : this.layers.oldDepths();
        short[] u = forward ? this.layers.newUnders() : this.layers.oldUnders();
        for (int i = 0; i < this.cells.length; ++i) {
            map.depths[this.cells[i]] = d[i];
            map.unders[this.cells[i]] = u[i];
        }
    }

    record Layers(short[] oldDepths, short[] newDepths, short[] oldUnders, short[] newUnders) {
    }

    record Extras(Map<Long, short[]> oldSections, Map<Long, short[]> newSections, List<Placement> oldPlacements, List<Placement> newPlacements, List<int[]> taps) {
        int cost() {
            return (this.oldSections.size() + this.newSections.size()) * 2048 + (this.newPlacements == null ? 0 : this.newPlacements.size()) + this.taps.size();
        }
    }
}

