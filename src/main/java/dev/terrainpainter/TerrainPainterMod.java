/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.ModInitializer
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
 *  net.fabricmc.loader.api.FabricLoader
 *  net.minecraft.registry.Registries
 *  net.minecraft.registry.Registry
 *  net.minecraft.util.Identifier
 *  net.minecraft.util.WorldSavePath
 *  org.slf4j.Logger
 *  org.slf4j.LoggerFactory
 */
package dev.terrainpainter;

import dev.terrainpainter.worldgen.PaintedChunkGenerator;
import dev.terrainpainter.worldgen.TerrainStore;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.WorldSavePath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TerrainPainterMod
implements ModInitializer {
    public static final String MOD_ID = "terrainpainter";
    public static final Logger LOGGER = LoggerFactory.getLogger((String)"terrainpainter");

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
    }

    public static Path structuresDir() {
        return TerrainPainterMod.configDir().resolve("structures");
    }

    public void onInitialize() {
        try {
            Files.createDirectories(TerrainPainterMod.structuresDir(), new FileAttribute[0]);
        }
        catch (IOException e) {
            LOGGER.error("Could not create the structures folder", (Throwable)e);
        }
        Registry.register((Registry)Registries.CHUNK_GENERATOR, (Identifier)Identifier.of((String)MOD_ID, (String)"painted"), PaintedChunkGenerator.CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> TerrainStore.open(server.getSavePath(WorldSavePath.ROOT)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> TerrainStore.close());
    }
}

