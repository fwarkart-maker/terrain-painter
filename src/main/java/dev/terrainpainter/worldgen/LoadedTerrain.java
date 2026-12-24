/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.block.Block
 *  net.minecraft.block.BlockState
 *  net.minecraft.block.Blocks
 *  net.minecraft.nbt.NbtCompound
 *  net.minecraft.nbt.NbtIo
 *  net.minecraft.nbt.NbtList
 *  net.minecraft.nbt.NbtSizeTracker
 *  net.minecraft.registry.Registries
 *  net.minecraft.state.property.Property
 *  net.minecraft.util.BlockMirror
 *  net.minecraft.util.BlockRotation
 *  net.minecraft.util.Identifier
 *  net.minecraft.util.math.BlockPos
 */
package dev.terrainpainter.worldgen;

import dev.terrainpainter.TerrainPainterMod;
import dev.terrainpainter.core.ColumnRules;
import dev.terrainpainter.core.Composer;
import dev.terrainpainter.core.Structure;
import dev.terrainpainter.core.TerrainMap;
import dev.terrainpainter.worldgen.BlockResolver;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

final class LoadedTerrain {
    private final TerrainMap map;
    private final Composer composer;
    private final BlockState[] surface;
    private final BlockState[] filler;
    private final BlockState baseUpper;
    private final BlockState baseLower;
    private final BlockState edgeSurface;
    private final BlockState edgeFiller;
    private final BlockState[][] structureStates;
    private final Map<Structure, NbtCompound> structureNbt = new HashMap<Structure, NbtCompound>();

    LoadedTerrain(TerrainMap map) {
        this.map = map;
        this.composer = new Composer(map);
        this.surface = new BlockState[map.paletteSize()];
        this.filler = new BlockState[map.paletteSize()];
        for (int i = 0; i < this.surface.length; ++i) {
            this.surface[i] = BlockResolver.state(map.paletteId(i));
            this.filler[i] = BlockResolver.state(ColumnRules.fillerFor(map.paletteId(i)));
        }
        this.baseUpper = BlockResolver.state(ColumnRules.baseFor(0, map.settings));
        this.baseLower = BlockResolver.state(ColumnRules.baseFor(-1, map.settings));
        this.edgeSurface = BlockResolver.state(this.composer.edgeBlock());
        this.edgeFiller = BlockResolver.state(ColumnRules.fillerFor(this.composer.edgeBlock()));
        this.structureStates = new BlockState[this.composer.placed.size()][];
        HashMap<String, BlockState[]> variants = new HashMap<String, BlockState[]>();
        for (Composer.Placed p : this.composer.placed) {
            Structure s = p.structure();
            int rotation = p.placement().rotation();
            boolean mirror = p.placement().mirror();
            this.structureStates[p.number()] = variants.computeIfAbsent(s.key + rotation + mirror, k -> {
                BlockState[] states = new BlockState[s.palette.size()];
                for (int i = 0; i < states.length; ++i) {
                    states[i] = LoadedTerrain.structureState(s.palette.get(i)).mirror(mirror ? BlockMirror.FRONT_BACK : BlockMirror.NONE).rotate(BlockRotation.values()[rotation & 3]);
                }
                return states;
            });
            this.structureNbt.computeIfAbsent(s, LoadedTerrain::readNbt);
        }
    }

    private static BlockState structureState(Structure.State saved) {
        Identifier id = Identifier.tryParse((String)saved.name());
        if (id == null || !Registries.BLOCK.containsId(id)) {
            TerrainPainterMod.LOGGER.warn("Unknown block {} in a structure, leaving air", (Object)saved.name());
            return Blocks.AIR.getDefaultState();
        }
        Block block = (Block)Registries.BLOCK.get(id);
        BlockState state = block.getDefaultState();
        for (Map.Entry<String, String> e : saved.properties().entrySet()) {
            Property property = block.getStateManager().getProperty(e.getKey());
            if (property == null) continue;
            state = LoadedTerrain.with(state, property, e.getValue());
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return property.parse(value).map(v -> (BlockState)state.with(property, v)).orElse(state);
    }

    private static NbtCompound readNbt(Structure s) {
        try {
            return NbtIo.readCompressed((InputStream)new ByteArrayInputStream(s.data), (NbtSizeTracker)NbtSizeTracker.ofUnlimitedBytes());
        }
        catch (IOException e) {
            TerrainPainterMod.LOGGER.warn("No block entity data for {}", (Object)s.name, (Object)e);
            return new NbtCompound();
        }
    }

    Composer.Column column(int worldX, int worldZ) {
        return this.composer.column(worldX + this.map.width / 2, worldZ + this.map.length / 2);
    }

    BlockState stateAt(int y, Composer.Column column) {
        int code = this.composer.at(column, y);
        int index = code & 0xFFFFFFF;
        return switch (code & 0xF0000000) {
            case 0x10000000 -> this.surface[index];
            case 0x20000000 -> this.filler[index];
            case 0x50000000 -> this.structureStates[index >> 12][index & 0xFFF];
            case 0x30000000 -> this.edgeSurface;
            case 0x40000000 -> this.edgeFiller;
            default -> {
                switch (code) {
                    case 1: {
                        yield Blocks.BEDROCK.getDefaultState();
                    }
                    case 2: {
                        yield Blocks.WATER.getDefaultState();
                    }
                    case 3: {
                        yield this.baseLower;
                    }
                    case 4: {
                        yield this.baseUpper;
                    }
                }
                yield Blocks.AIR.getDefaultState();
            }
        };
    }

    Map<BlockPos, NbtCompound> blockEntities(int startX, int startZ) {
        HashMap<BlockPos, NbtCompound> found = new HashMap<BlockPos, NbtCompound>();
        for (Composer.Placed p : this.composer.placed) {
            int minX = p.placement().x() - this.map.width / 2;
            int minZ = p.placement().z() - this.map.length / 2;
            if (minX > startX + 15 || minZ > startZ + 15 || minX + p.placement().width() <= startX || minZ + p.placement().length() <= startZ) continue;
            NbtList blocks = this.structureNbt.get(p.structure()).getList("blocks", 10);
            for (int i = 0; i < blocks.size(); ++i) {
                NbtCompound block = blocks.getCompound(i);
                if (!block.contains("nbt", 10)) continue;
                NbtList pos = block.getList("pos", 3);
                int[] cell = p.placement().toMap(p.structure(), pos.getInt(0), pos.getInt(2));
                int x = cell[0] - this.map.width / 2;
                int z = cell[1] - this.map.length / 2;
                if (x < startX || z < startZ || x > startX + 15 || z > startZ + 15) continue;
                int y = p.baseY() + pos.getInt(1);
                int code = this.composer.at(this.composer.column(cell[0], cell[1]), y);
                if ((code & 0xF0000000) != 0x50000000 || (code & 0xFFFFFFF) >> 12 != p.number()) continue;
                NbtCompound data = block.getCompound("nbt").copy();
                data.putInt("x", x);
                data.putInt("y", y);
                data.putInt("z", z);
                found.put(new BlockPos(x, y, z), data);
            }
        }
        return found;
    }
}

