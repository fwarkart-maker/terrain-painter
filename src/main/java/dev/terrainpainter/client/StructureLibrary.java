/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.client;

import dev.terrainpainter.TerrainPainterMod;
import dev.terrainpainter.core.Structure;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

public final class StructureLibrary {
    private static final Map<String, Cached> CACHE = new HashMap<String, Cached>();

    private StructureLibrary() {
    }

    public static List<Entry> scan() {
        ArrayList<Entry> result = new ArrayList<Entry>();
        try (Stream<Path> files = Files.list(TerrainPainterMod.structuresDir());){
            files.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".nbt")).sorted().forEach(p -> result.add(StructureLibrary.load(p)));
        }
        catch (IOException e) {
            TerrainPainterMod.LOGGER.error("Could not list structures", (Throwable)e);
        }
        return result;
    }

    public static List<Structure> enabled(Set<String> names) {
        return StructureLibrary.scan().stream().filter(e -> e.structure() != null && names.contains(e.file())).map(Entry::structure).toList();
    }

    private static Entry load(Path path) {
        String name = path.getFileName().toString();
        try {
            Entry entry;
            String stamp = Files.size(path) + ":" + Files.getLastModifiedTime(path, new LinkOption[0]).toMillis();
            Cached cached = CACHE.get(name);
            if (cached != null && cached.stamp.equals(stamp)) {
                return cached.entry;
            }
            try {
                if (Files.size(path) > 0x400000L) {
                    throw new IOException("File is larger than 4 MB");
                }
                entry = new Entry(name, Structure.parse(name, Files.readAllBytes(path)), null);
            }
            catch (IOException e) {
                TerrainPainterMod.LOGGER.warn("Skipping structure {}", (Object)name, (Object)e);
                entry = new Entry(name, null, e.getMessage());
            }
            CACHE.put(name, new Cached(stamp, entry));
            return entry;
        }
        catch (IOException e) {
            return new Entry(name, null, "Unreadable");
        }
    }

    private record Cached(String stamp, Entry entry) {
    }

    public record Entry(String file, Structure structure, String error) {
    }
}

