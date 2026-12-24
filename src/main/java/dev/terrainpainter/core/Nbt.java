/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

final class Nbt {
    private static final int MAX_DEPTH = 64;
    private static final int MAX_ELEMENTS = 4000000;
    private final DataInputStream in;
    private int elements;

    private Nbt(DataInputStream in) {
        this.in = in;
    }

    static Map<?, ?> read(byte[] data) throws IOException {
        InputStream raw = new ByteArrayInputStream(data);
        if (data.length > 2 && data[0] == 31 && data[1] == -117) {
            raw = new GZIPInputStream(raw);
        }
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(raw));){
            if (in.readByte() != 10) {
                throw new IOException("Not an NBT compound");
            }
            in.readUTF();
            Map map = (Map)new Nbt(in).value(10, 0);
            return map;
        }
    }

    private int length() throws IOException {
        int n = this.in.readInt();
        if (n < 0 || (this.elements += n) > 4000000 || this.elements < 0) {
            throw new IOException("NBT data too large");
        }
        return n;
    }

    private Object value(int type, int depth) throws IOException {
        if (depth > 64 || ++this.elements > 4000000) {
            throw new IOException("NBT data too large");
        }
        switch (type) {
            case 1: {
                return this.in.readByte();
            }
            case 2: {
                return this.in.readShort();
            }
            case 3: {
                return this.in.readInt();
            }
            case 4: {
                return this.in.readLong();
            }
            case 5: {
                return Float.valueOf(this.in.readFloat());
            }
            case 6: {
                return this.in.readDouble();
            }
            case 7: {
                byte[] bytes = new byte[this.length()];
                this.in.readFully(bytes);
                return bytes;
            }
            case 8: {
                return this.in.readUTF();
            }
            case 9: {
                byte child = this.in.readByte();
                int n = this.length();
                ArrayList<Object> list = new ArrayList<Object>(Math.min(n, 1024));
                for (int i = 0; i < n; ++i) {
                    list.add(this.value(child, depth + 1));
                }
                return list;
            }
            case 10: {
                LinkedHashMap<String, Object> map = new LinkedHashMap<String, Object>();
                byte child = this.in.readByte();
                while (child != 0) {
                    String name = this.in.readUTF();
                    map.put(name, this.value(child, depth + 1));
                    child = this.in.readByte();
                }
                return map;
            }
            case 11: {
                int[] ints = new int[this.length()];
                for (int i = 0; i < ints.length; ++i) {
                    ints[i] = this.in.readInt();
                }
                return ints;
            }
            case 12: {
                long[] longs = new long[this.length()];
                for (int i = 0; i < longs.length; ++i) {
                    longs[i] = this.in.readLong();
                }
                return longs;
            }
        }
        throw new IOException("Unknown NBT tag " + type);
    }
}

