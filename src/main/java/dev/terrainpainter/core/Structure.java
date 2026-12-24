/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.Nbt;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Structure {
    public static final int MAX_VOLUME = 1000000;
    public static final int MAX_FILE_BYTES = 0x400000;
    public final String name;
    public final String key;
    public final byte[] data;
    public final int sizeX;
    public final int sizeY;
    public final int sizeZ;
    public final List<State> palette = new ArrayList<State>();
    private final short[] cells;

    private Structure(String name, byte[] data, int x, int y, int z) {
        this.name = name;
        this.data = data;
        this.key = name + "#" + Integer.toHexString(Arrays.hashCode(data));
        this.sizeX = x;
        this.sizeY = y;
        this.sizeZ = z;
        this.cells = new short[x * y * z];
    }

    public int stateAt(int x, int y, int z) {
        return this.cells[(y * this.sizeZ + z) * this.sizeX + x] - 1;
    }

    public static Structure parse(String name, byte[] data) throws IOException {
        if (data.length > 0x400000) {
            throw new IOException("File is larger than 4 MB");
        }
        try {
            Map<?, ?> root = Nbt.read(data);
            List size = (List)root.get("size");
            int x = (Integer)size.get(0);
            int y = (Integer)size.get(1);
            int z = (Integer)size.get(2);
            if (x < 1 || y < 1 || z < 1 || x > 256 || y > 256 || z > 256 || (long)x * (long)y * (long)z > 1000000L) {
                throw new IOException("Unsupported size " + x + "x" + y + "x" + z);
            }
            Structure s = new Structure(name, data, x, y, z);
            List palette = (List)root.get("palette");
            if (palette == null) {
                palette = (List)((List)root.get("palettes")).get(0);
            }
            if (palette.size() > 4095) {
                throw new IOException("Too many block states");
            }
            for (Object entry : palette) {
                Map tag = (Map)entry;
                LinkedHashMap<String, String> properties = new LinkedHashMap<String, String>();
                Object v2 = tag.get("Properties");
                if (v2 instanceof Map) {
                    Map p = (Map)v2;
                    p.forEach((k, v) -> properties.put((String)k, (String)v));
                }
                s.palette.add(new State((String)tag.get("Name"), properties));
            }
            for (Object entry : (List)root.get("blocks")) {
                Map block = (Map)entry;
                List pos = (List)block.get("pos");
                int bx = (Integer)pos.get(0);
                int by = (Integer)pos.get(1);
                int bz = (Integer)pos.get(2);
                int state = (Integer)block.get("state");
                if (bx < 0 || by < 0 || bz < 0 || bx >= x || by >= y || bz >= z || state < 0 || state >= s.palette.size()) {
                    throw new IOException("Block outside the structure");
                }
                String id = s.palette.get(state).name();
                if (id.equals("minecraft:structure_void") || id.equals("minecraft:jigsaw") || id.equals("minecraft:structure_block")) continue;
                s.cells[(by * z + bz) * x + bx] = (short)(state + 1);
            }
            return s;
        }
        catch (RuntimeException e) {
            throw new IOException("Not a valid structure file", e);
        }
    }

    public record State(String name, Map<String, String> properties) {
    }
}

