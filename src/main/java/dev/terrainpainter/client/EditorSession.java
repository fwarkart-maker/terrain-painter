/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.screen.world.CreateWorldScreen
 *  net.minecraft.registry.DynamicRegistryManager
 *  net.minecraft.registry.RegistryKey
 *  net.minecraft.registry.RegistryKeys
 *  net.minecraft.registry.entry.RegistryEntry
 *  net.minecraft.util.Identifier
 *  net.minecraft.world.biome.source.BiomeSource
 *  net.minecraft.world.biome.source.FixedBiomeSource
 *  net.minecraft.world.gen.chunk.ChunkGenerator
 */
package dev.terrainpainter.client;

import dev.terrainpainter.TerrainPainterMod;
import dev.terrainpainter.core.BrushSettings;
import dev.terrainpainter.core.History;
import dev.terrainpainter.core.MapSettings;
import dev.terrainpainter.core.ProjectIO;
import dev.terrainpainter.core.Renderer3D;
import dev.terrainpainter.core.ScatterList;
import dev.terrainpainter.core.TerrainMap;
import dev.terrainpainter.core.ViewTransform;
import dev.terrainpainter.worldgen.PaintedChunkGenerator;
import dev.terrainpainter.worldgen.TerrainStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.biome.source.FixedBiomeSource;
import net.minecraft.world.gen.chunk.ChunkGenerator;

public final class EditorSession {
    private static EditorSession instance;
    public TerrainMap map;
    public ScatterList scatter;
    public final History history = new History();
    public final BrushSettings brush = new BrushSettings();
    public final ViewTransform view = new ViewTransform();
    public final Renderer3D.Camera camera = new Renderer3D.Camera();
    public boolean cameraNeedsFit = true;
    public boolean panMode;
    public boolean needsFit = true;
    public boolean previewDirty = true;
    public String message = "";
    public int sidebarWidth = 136;
    public boolean sidebarCollapsed;
    public final Set<String> collapsedSections = new HashSet<String>();

    public static EditorSession get() {
        if (instance == null) {
            instance = new EditorSession();
        }
        return instance;
    }

    private EditorSession() {
        if (Files.exists(EditorSession.autosaveFile(), new LinkOption[0])) {
            try {
                this.load(EditorSession.autosaveFile());
                return;
            }
            catch (IOException e) {
                TerrainPainterMod.LOGGER.error("Could not read autosave", (Throwable)e);
                this.message = "Autosave was unreadable";
            }
        }
        this.map = new TerrainMap(512, 512, new MapSettings());
        this.scatter = new ScatterList();
        for (String id : new String[]{"stone", "cobblestone", "mossy_cobblestone", "andesite"}) {
            this.scatter.add("minecraft:" + id, 10);
        }
    }

    public static Path projectsDir() {
        return TerrainPainterMod.configDir().resolve("projects");
    }

    private static Path autosaveFile() {
        return EditorSession.projectsDir().resolve("autosave.tpm");
    }

    public void load(Path file) throws IOException {
        ProjectIO.Project project = ProjectIO.load(file);
        this.map = project.map();
        this.scatter = project.scatter();
        this.replaced();
    }

    public void replaced() {
        this.history.clear();
        this.needsFit = true;
        this.cameraNeedsFit = true;
        this.previewDirty = true;
    }

    public void autosave() {
        try {
            ProjectIO.save(EditorSession.autosaveFile(), this.map, this.scatter);
        }
        catch (IOException e) {
            TerrainPainterMod.LOGGER.error("Autosave failed", (Throwable)e);
            this.message = "Autosave failed";
        }
    }

    public void applyTo(CreateWorldScreen screen) throws IOException {
        String id = UUID.randomUUID().toString();
        ProjectIO.save(TerrainStore.bakedFile(id), this.map, this.scatter);
        MapSettings settings = this.map.settings;
        Identifier biome = Identifier.of((String)settings.biome);
        screen.getWorldCreator().applyModifier((registries, dimensions) -> dimensions.with((DynamicRegistryManager)registries, (ChunkGenerator)new PaintedChunkGenerator((BiomeSource)new FixedBiomeSource((RegistryEntry)registries.getWrapperOrThrow(RegistryKeys.BIOME).getOrThrow(RegistryKey.of((RegistryKey)RegistryKeys.BIOME, (Identifier)biome))), id, settings.seaLevel, settings.features, settings.structures)));
    }
}

