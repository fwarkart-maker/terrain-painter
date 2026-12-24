/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.worldgen;

import dev.terrainpainter.TerrainPainterMod;
import dev.terrainpainter.core.ProjectIO;
import dev.terrainpainter.worldgen.LoadedTerrain;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TerrainStore {
    private static final Map<String, LoadedTerrain> CACHE = new HashMap<String, LoadedTerrain>();
    private static Path worldDir;

    private TerrainStore() {
    }

    public static Path bakedFile(String mapId) {
        return TerrainPainterMod.configDir().resolve("baked").resolve(mapId + ".tpm");
    }

    public static synchronized void open(Path world) {
        worldDir = world;
        CACHE.clear();
    }

    public static synchronized void close() {
        worldDir = null;
        CACHE.clear();
    }

    static synchronized LoadedTerrain get(String mapId) {
        LoadedTerrain cached = CACHE.get(mapId);
        if (cached != null) {
            return cached;
        }
        String safeId = UUID.fromString(mapId).toString();
        if (worldDir == null) {
            throw new IllegalStateException("No world is open");
        }
        Path local = worldDir.resolve("terrainpainter").resolve(safeId + ".tpm");
        try {
            if (!Files.exists(local, new LinkOption[0])) {
                Path baked = TerrainStore.bakedFile(safeId);
                if (!Files.exists(baked, new LinkOption[0])) {
                    throw new IOException("Terrain data missing for this world: " + String.valueOf(local));
                }
                Files.createDirectories(local.getParent(), new FileAttribute[0]);
                Files.copy(baked, local, new CopyOption[0]);
            }
            LoadedTerrain loaded = new LoadedTerrain(ProjectIO.load(local).map());
            CACHE.put(mapId, loaded);
            return loaded;
        }
        catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

