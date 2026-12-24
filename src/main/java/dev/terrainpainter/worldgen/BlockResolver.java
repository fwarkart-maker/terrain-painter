/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.block.Block
 *  net.minecraft.block.BlockState
 *  net.minecraft.block.Blocks
 *  net.minecraft.registry.Registries
 *  net.minecraft.util.Identifier
 */
package dev.terrainpainter.worldgen;

import dev.terrainpainter.TerrainPainterMod;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public final class BlockResolver {
    private BlockResolver() {
    }

    public static BlockState state(String id) {
        Identifier identifier = Identifier.tryParse((String)id);
        if (identifier == null || !Registries.BLOCK.containsId(identifier)) {
            TerrainPainterMod.LOGGER.warn("Unknown block {} in terrain map, using stone", (Object)id);
            return Blocks.STONE.getDefaultState();
        }
        return ((Block)Registries.BLOCK.get(identifier)).getDefaultState();
    }
}

