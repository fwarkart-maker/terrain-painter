/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import java.util.ArrayList;
import java.util.List;

public final class ScatterList {
    public static final int MAX_ENTRIES = 32;
    public static final int MAX_WEIGHT = 100;
    private final List<Entry> entries = new ArrayList<Entry>();

    public List<Entry> entries() {
        return this.entries;
    }

    public boolean add(String block, int weight) {
        if (this.entries.size() >= 32) {
            return false;
        }
        for (Entry e : this.entries) {
            if (!e.block.equals(block)) continue;
            return false;
        }
        this.entries.add(new Entry(block, ScatterList.clampWeight(weight)));
        return true;
    }

    public void changeWeight(int i, int delta) {
        Entry e = this.entries.get(i);
        e.weight = ScatterList.clampWeight(e.weight + delta);
    }

    private static int clampWeight(int w) {
        return Math.max(1, Math.min(100, w));
    }

    public int totalWeight() {
        int sum = 0;
        for (Entry e : this.entries) {
            sum += e.weight;
        }
        return sum;
    }

    public String pick(double unit) {
        double target = unit * (double)this.totalWeight();
        for (Entry e : this.entries) {
            if (!((target -= (double)e.weight) < 0.0)) continue;
            return e.block;
        }
        return this.entries.isEmpty() ? null : this.entries.get((int)(this.entries.size() - 1)).block;
    }

    public static final class Entry {
        public final String block;
        public int weight;

        Entry(String block, int weight) {
            this.block = block;
            this.weight = weight;
        }
    }
}

