/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.block.BlockState
 *  net.minecraft.block.Blocks
 *  net.minecraft.util.math.BlockPos
 *  net.minecraft.world.BlockView
 *  net.minecraft.world.EmptyBlockView
 */
package dev.terrainpainter.client.gui;

import dev.terrainpainter.worldgen.BlockResolver;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.EmptyBlockView;

final class BlockColors {
    private static final Map<String, Integer> CACHE = new HashMap<String, Integer>();

    private BlockColors() {
    }

    static int rgb(String id) {
        return CACHE.computeIfAbsent(id, key -> {
            BlockState state = BlockResolver.state(key);
            if (state.isOf(Blocks.GRASS_BLOCK)) {
                return 7185221;
            }
            if (state.isOf(Blocks.WATER)) {
                return 4159204;
            }
            int color = state.getMapColor((BlockView)EmptyBlockView.INSTANCE, (BlockPos)BlockPos.ORIGIN).color;
            return color != 0 ? color : 0x909090 + (key.hashCode() & 0x3F) * 65793;
        });
    }
}

