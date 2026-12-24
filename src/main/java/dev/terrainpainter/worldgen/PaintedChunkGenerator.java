/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.datafixers.kinds.App
 *  com.mojang.datafixers.kinds.Applicative
 *  com.mojang.serialization.Codec
 *  com.mojang.serialization.MapCodec
 *  com.mojang.serialization.codecs.RecordCodecBuilder
 *  net.minecraft.block.Block
 *  net.minecraft.block.BlockEntityProvider
 *  net.minecraft.block.BlockState
 *  net.minecraft.block.entity.BlockEntity
 *  net.minecraft.nbt.NbtCompound
 *  net.minecraft.registry.DynamicRegistryManager
 *  net.minecraft.registry.entry.RegistryEntry
 *  net.minecraft.structure.StructureTemplateManager
 *  net.minecraft.util.math.BlockPos
 *  net.minecraft.util.math.BlockPos$Mutable
 *  net.minecraft.util.math.ChunkPos
 *  net.minecraft.util.math.random.CheckedRandom
 *  net.minecraft.util.math.random.ChunkRandom
 *  net.minecraft.util.math.random.Random
 *  net.minecraft.util.math.random.RandomSeed
 *  net.minecraft.world.ChunkRegion
 *  net.minecraft.world.HeightLimitView
 *  net.minecraft.world.Heightmap
 *  net.minecraft.world.Heightmap$Type
 *  net.minecraft.world.ServerWorldAccess
 *  net.minecraft.world.SpawnHelper
 *  net.minecraft.world.StructureWorldAccess
 *  net.minecraft.world.biome.source.BiomeAccess
 *  net.minecraft.world.biome.source.BiomeSource
 *  net.minecraft.world.chunk.Chunk
 *  net.minecraft.world.gen.GenerationStep$Carver
 *  net.minecraft.world.gen.StructureAccessor
 *  net.minecraft.world.gen.chunk.Blender
 *  net.minecraft.world.gen.chunk.ChunkGenerator
 *  net.minecraft.world.gen.chunk.VerticalBlockSample
 *  net.minecraft.world.gen.chunk.placement.StructurePlacementCalculator
 *  net.minecraft.world.gen.noise.NoiseConfig
 */
package dev.terrainpainter.worldgen;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.terrainpainter.core.Composer;
import dev.terrainpainter.worldgen.LoadedTerrain;
import dev.terrainpainter.worldgen.TerrainStore;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.CheckedRandom;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.math.random.RandomSeed;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.Blender;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.VerticalBlockSample;
import net.minecraft.world.gen.chunk.placement.StructurePlacementCalculator;
import net.minecraft.world.gen.noise.NoiseConfig;

public final class PaintedChunkGenerator
extends ChunkGenerator {
    public static final MapCodec<PaintedChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.getBiomeSource()),
            Codec.STRING.fieldOf("map_id").forGetter(g -> g.mapId),
            Codec.INT.fieldOf("sea_level").forGetter(g -> g.seaLevel),
            Codec.BOOL.fieldOf("features").forGetter(g -> g.features),
            Codec.BOOL.fieldOf("structures").forGetter(g -> g.structures)
    ).apply(instance, PaintedChunkGenerator::new));
    private final String mapId;
    private final int seaLevel;
    private final boolean features;
    private final boolean structures;

    public PaintedChunkGenerator(BiomeSource biomeSource, String mapId, int seaLevel, boolean features, boolean structures) {
        super(biomeSource);
        this.mapId = mapId;
        this.seaLevel = seaLevel;
        this.features = features;
        this.structures = structures;
    }

    protected MapCodec<? extends ChunkGenerator> getCodec() {
        return CODEC;
    }

    public CompletableFuture<Chunk> populateNoise(Blender blender, NoiseConfig noiseConfig, StructureAccessor structureAccessor, Chunk chunk) {
        LoadedTerrain terrain = TerrainStore.get(this.mapId);
        Heightmap ocean = chunk.getHeightmap(Heightmap.Type.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE_WG);
        ChunkPos chunkPos = chunk.getPos();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        Map<BlockPos, NbtCompound> saved = terrain.blockEntities(chunkPos.getStartX(), chunkPos.getStartZ());
        for (int x = 0; x < 16; ++x) {
            for (int z = 0; z < 16; ++z) {
                int worldX = chunkPos.getStartX() + x;
                int worldZ = chunkPos.getStartZ() + z;
                Composer.Column column = terrain.column(worldX, worldZ);
                int top = Math.min(column.top, chunk.getTopY() - 1);
                for (int y = chunk.getBottomY(); y <= top; ++y) {
                    Block block;
                    BlockState state = terrain.stateAt(y, column);
                    if (state.isAir()) continue;
                    chunk.setBlockState((BlockPos)pos.set(x, y, z), state, false);
                    ocean.trackUpdate(x, y, z, state);
                    surface.trackUpdate(x, y, z, state);
                    if (!state.hasBlockEntity() || !((block = state.getBlock()) instanceof BlockEntityProvider)) continue;
                    BlockEntityProvider provider = (BlockEntityProvider)block;
                    BlockPos worldPos = new BlockPos(worldX, y, worldZ);
                    NbtCompound data = saved.get(worldPos);
                    if (data != null) {
                        chunk.addPendingBlockEntityNbt(data);
                        continue;
                    }
                    BlockEntity entity = provider.createBlockEntity(worldPos, state);
                    if (entity == null) continue;
                    chunk.setBlockEntity(entity);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    public int getHeight(int x, int z, Heightmap.Type heightmap, HeightLimitView world, NoiseConfig noiseConfig) {
        LoadedTerrain terrain = TerrainStore.get(this.mapId);
        Composer.Column column = terrain.column(x, z);
        for (int y = Math.min(column.top, world.getTopY() - 1); y >= world.getBottomY(); --y) {
            if (!heightmap.getBlockPredicate().test(terrain.stateAt(y, column))) continue;
            return y + 1;
        }
        return world.getBottomY();
    }

    public VerticalBlockSample getColumnSample(int x, int z, HeightLimitView world, NoiseConfig noiseConfig) {
        LoadedTerrain terrain = TerrainStore.get(this.mapId);
        Composer.Column column = terrain.column(x, z);
        BlockState[] states = new BlockState[world.getHeight()];
        for (int i = 0; i < states.length; ++i) {
            states[i] = terrain.stateAt(world.getBottomY() + i, column);
        }
        return new VerticalBlockSample(world.getBottomY(), states);
    }

    public void generateFeatures(StructureWorldAccess world, Chunk chunk, StructureAccessor structureAccessor) {
        if (this.features) {
            super.generateFeatures(world, chunk, structureAccessor);
        }
    }

    public void setStructureStarts(DynamicRegistryManager registryManager, StructurePlacementCalculator placementCalculator, StructureAccessor structureAccessor, Chunk chunk, StructureTemplateManager structureTemplateManager) {
        if (this.structures) {
            super.setStructureStarts(registryManager, placementCalculator, structureAccessor, chunk, structureTemplateManager);
        }
    }

    public void populateEntities(ChunkRegion region) {
        ChunkPos pos = region.getCenterPos();
        ChunkRandom random = new ChunkRandom((Random)new CheckedRandom(RandomSeed.getSeed()));
        random.setPopulationSeed(region.getSeed(), pos.getStartX(), pos.getStartZ());
        SpawnHelper.populateEntities((ServerWorldAccess)region, (RegistryEntry)region.getBiome(pos.getStartPos().withY(region.getTopY() - 1)), (ChunkPos)pos, (Random)random);
    }

    public void buildSurface(ChunkRegion region, StructureAccessor structures, NoiseConfig noiseConfig, Chunk chunk) {
    }

    public void carve(ChunkRegion chunkRegion, long seed, NoiseConfig noiseConfig, BiomeAccess biomeAccess, StructureAccessor structureAccessor, Chunk chunk, GenerationStep.Carver carverStep) {
    }

    public int getWorldHeight() {
        return 384;
    }

    public int getSeaLevel() {
        return this.seaLevel;
    }

    public int getMinimumY() {
        return -64;
    }

    public void getDebugHudText(List<String> text, NoiseConfig noiseConfig, BlockPos pos) {
        text.add("Terrain Painter map " + this.mapId);
    }
}

