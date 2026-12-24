/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.MapSettings;
import dev.terrainpainter.core.Placement;
import dev.terrainpainter.core.ScatterList;
import dev.terrainpainter.core.Structure;
import dev.terrainpainter.core.TerrainMap;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.HashSet;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class ProjectIO {
    private static final int MAGIC = 1414549076;
    private static final int VERSION = 3;

    private ProjectIO() {
    }

    /*
     * WARNING - void declaration
     */
    public static void save(Path file, TerrainMap map, ScatterList scatter) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent(), new FileAttribute[0]);
        Path temp = file.resolveSibling(String.valueOf(file.getFileName()) + ".tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(temp, new OpenOption[0]))));){
            out.writeInt(1414549076);
            out.writeInt(3);
            out.writeInt(map.width);
            out.writeInt(map.length);
            MapSettings s = map.settings;
            out.writeInt(s.seaLevel);
            out.writeInt(s.baseHeight);
            out.writeInt(s.fillerDepth);
            out.writeUTF(s.stoneBlock);
            out.writeUTF(s.biome);
            out.writeUTF(s.edgeMode.name());
            out.writeBoolean(s.features);
            out.writeBoolean(s.structures);
            out.writeInt(map.paletteSize());
            for (int i = 0; i < map.paletteSize(); ++i) {
                out.writeUTF(map.paletteId(i));
            }
            for (short h : map.heights) {
                out.writeShort(h);
            }
            for (short b : map.blocks) {
                out.writeShort(b);
            }
            out.writeBoolean(map.depths != null);
            if (map.depths != null) {
                for (short d : map.depths) {
                    out.writeShort(d);
                }
                for (short u : map.unders) {
                    out.writeShort(u);
                }
            }
            out.writeInt(scatter.entries().size());
            for (ScatterList.Entry e : scatter.entries()) {
                out.writeUTF(e.block);
                out.writeInt(e.weight);
            }
            ProjectIO.writeExtras(out, map);
        }
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    public static Project load(Path file) throws IOException {
        Project project;
        DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(file, new OpenOption[0]))));
        try {
            int i;
            if (in.readInt() != 1414549076) {
                throw new IOException("Not a terrain project");
            }
            int version = in.readInt();
            if (version < 1 || version > 3) {
                throw new IOException("Unsupported project version");
            }
            int width = in.readInt();
            int length = in.readInt();
            MapSettings s = new MapSettings();
            s.seaLevel = in.readInt();
            s.baseHeight = in.readInt();
            s.fillerDepth = in.readInt();
            s.stoneBlock = in.readUTF();
            s.biome = in.readUTF();
            s.edgeMode = MapSettings.EdgeMode.valueOf(in.readUTF());
            s.features = in.readBoolean();
            s.structures = in.readBoolean();
            TerrainMap map = new TerrainMap(width, length, s);
            int paletteSize = in.readInt();
            if (paletteSize < 1 || paletteSize > Short.MAX_VALUE) {
                throw new IOException("Bad palette");
            }
            int[] remap = new int[paletteSize];
            for (i = 0; i < paletteSize; ++i) {
                remap[i] = map.paletteIndex(in.readUTF());
            }
            for (i = 0; i < map.heights.length; ++i) {
                map.heights[i] = (short)MapSettings.clampSurface(in.readShort());
            }
            for (i = 0; i < map.blocks.length; ++i) {
                short b = in.readShort();
                if (b < 0 || b >= paletteSize) {
                    throw new IOException("Bad block index");
                }
                map.blocks[i] = (short)remap[b];
            }
            if (version >= 2 && in.readBoolean()) {
                map.ensureLayers();
                for (i = 0; i < map.depths.length; ++i) {
                    short d = in.readShort();
                    if (d < -1 || d > 384) {
                        throw new IOException("Bad layer depth");
                    }
                    map.depths[i] = d;
                }
                for (i = 0; i < map.unders.length; ++i) {
                    short u = in.readShort();
                    if (u < -1 || u >= paletteSize) {
                        throw new IOException("Bad layer block");
                    }
                    map.unders[i] = (short)(u < 0 ? -1 : (short)remap[u]);
                }
            }
            ScatterList scatter = new ScatterList();
            int count = in.readInt();
            if (count < 0 || count > 32) {
                throw new IOException("Bad scatter list");
            }
            for (int i2 = 0; i2 < count; ++i2) {
                scatter.add(in.readUTF(), in.readInt());
            }
            if (version >= 3) {
                ProjectIO.readExtras(in, map, remap);
            }
            project = new Project(map, scatter);
        }
        catch (Throwable throwable) {
            try {
                try {
                    in.close();
                }
                catch (Throwable throwable2) {
                    throwable.addSuppressed(throwable2);
                }
                throw throwable;
            }
            catch (IllegalArgumentException e) {
                throw new IOException("Corrupt terrain project: " + e.getMessage(), e);
            }
        }
        in.close();
        return project;
    }

    private static void writeExtras(DataOutputStream out, TerrainMap map) throws IOException {
        Map<Long, short[]> sections = map.voxels.allSections();
        out.writeInt(sections.size());
        for (Map.Entry<Long, short[]> e : sections.entrySet()) {
            out.writeLong(e.getKey());
            for (short v : e.getValue()) {
                out.writeShort(v);
            }
        }
        HashSet<String> keys = new HashSet<String>();
        for (Placement p : map.placements()) {
            keys.add(p.key());
        }
        out.writeInt(keys.size());
        for (String key : keys) {
            Structure s = map.asset(key);
            out.writeUTF(s.name);
            out.writeInt(s.data.length);
            out.write(s.data);
        }
        out.writeInt(map.placements().size());
        for (Placement p : map.placements()) {
            out.writeUTF(p.key());
            out.writeInt(p.x());
            out.writeInt(p.z());
            out.writeInt(p.width());
            out.writeInt(p.length());
            out.writeByte(p.rotation());
            out.writeBoolean(p.mirror());
            out.writeUTF(p.align().name());
            out.writeInt(p.sink());
        }
    }

    private static void readExtras(DataInputStream in, TerrainMap map, int[] remap) throws IOException {
        int sections = in.readInt();
        if (sections < 0 || sections > 6000) {
            throw new IOException("Bad voxel data");
        }
        for (int i = 0; i < sections; ++i) {
            long id = in.readLong();
            if (id < 0L || id / 24L > Integer.MAX_VALUE) {
                throw new IOException("Bad voxel section");
            }
            short[] data = new short[4096];
            for (int c = 0; c < data.length; ++c) {
                int v = in.readShort();
                if (v < 0 || v - 2 >= remap.length) {
                    throw new IOException("Bad voxel block");
                }
                data[c] = (short)(v < 2 ? v : 2 + remap[v - 2]);
            }
            map.voxels.putSection(id, data);
        }
        int assets = in.readInt();
        if (assets < 0 || assets > 4000) {
            throw new IOException("Bad structure list");
        }
        for (int i = 0; i < assets; ++i) {
            String name = in.readUTF();
            int length = in.readInt();
            if (length < 0 || length > 0x400000) {
                throw new IOException("Bad structure size");
            }
            byte[] data = new byte[length];
            in.readFully(data);
            map.addAsset(Structure.parse(name, data));
        }
        int placements = in.readInt();
        if (placements < 0 || placements > 4000) {
            throw new IOException("Bad placement list");
        }
        for (int i = 0; i < placements; ++i) {
            map.placements().add(new Placement(in.readUTF(), in.readInt(), in.readInt(), in.readInt(), in.readInt(), in.readByte(), in.readBoolean(), Placement.Align.valueOf(in.readUTF()), in.readInt()));
        }
    }

    public record Project(TerrainMap map, ScatterList scatter) {
    }
}

