/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class VoxelLayer {
    public static final int AIR = 1;
    public static final int SECTIONS = 24;
    public static final int MAX_SECTIONS = 6000;
    private final Map<Integer, short[][]> columns = new HashMap<Integer, short[][]>();
    private int sections;

    static int columnKey(int x, int z) {
        return z >> 4 << 16 | x >> 4;
    }

    private static int cell(int x, int y, int z) {
        return (y & 0xF) << 8 | (z & 0xF) << 4 | x & 0xF;
    }

    short[][] column(int x, int z) {
        return this.columns.get(VoxelLayer.columnKey(x, z));
    }

    static int get(short[][] column, int x, int y, int z) {
        int dy = y - -64;
        if (column == null || dy < 0 || dy >= 384) {
            return 0;
        }
        short[] s = column[dy >> 4];
        return s == null ? 0 : s[VoxelLayer.cell(x, dy, z)];
    }

    public int get(int x, int y, int z) {
        return VoxelLayer.get(this.column(x, z), x, y, z);
    }

    static int top(short[][] column) {
        if (column != null) {
            for (int i = 23; i >= 0; --i) {
                if (column[i] == null) continue;
                return -64 + i * 16 + 15;
            }
        }
        return -64;
    }

    short[] section(long id) {
        short[][] column = this.columns.get((int)(id / 24L));
        return column == null ? null : column[(int)(id % 24L)];
    }

    void putSection(long id, short[] data) {
        int i;
        int key = (int)(id / 24L);
        short[][] column = this.columns.computeIfAbsent(key, k -> new short[24][]);
        if (column[i = (int)(id % 24L)] != null) {
            --this.sections;
        }
        column[i] = data;
        if (data != null) {
            ++this.sections;
        } else if (Arrays.stream(column).allMatch(a -> a == null)) {
            this.columns.remove(key);
        }
    }

    static long sectionId(int x, int y, int z) {
        return (long)VoxelLayer.columnKey(x, z) * 24L + (long)(y - -64 >> 4);
    }

    void set(int x, int y, int z, int value, Map<Long, short[]> before) {
        long id = VoxelLayer.sectionId(x, y, z);
        short[] s = this.section(id);
        if (s == null) {
            if (value == 0 || this.sections >= 6000) {
                return;
            }
            if (!before.containsKey(id)) {
                before.put(id, null);
            }
            s = new short[4096];
            this.putSection(id, s);
        } else if (!before.containsKey(id)) {
            before.put(id, (short[])s.clone());
        }
        s[VoxelLayer.cell((int)x, (int)(y - -64), (int)z)] = (short)value;
    }

    Map<Long, short[]> allSections() {
        HashMap<Long, short[]> out = new HashMap<Long, short[]>();
        this.columns.forEach((key, column) -> {
            for (int i = 0; i < 24; ++i) {
                if (column[i] == null) continue;
                out.put((long)key.intValue() * 24L + (long)i, column[i]);
            }
        });
        return out;
    }

    public int sectionCount() {
        return this.sections;
    }
}

