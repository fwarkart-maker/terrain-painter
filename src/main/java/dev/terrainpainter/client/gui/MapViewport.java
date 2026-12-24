/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.MinecraftClient
 *  net.minecraft.client.gui.DrawContext
 *  net.minecraft.client.texture.AbstractTexture
 *  net.minecraft.client.texture.NativeImage
 *  net.minecraft.client.texture.NativeImageBackedTexture
 *  net.minecraft.util.Identifier
 */
package dev.terrainpainter.client.gui;

import dev.terrainpainter.client.EditorSession;
import dev.terrainpainter.client.gui.BlockColors;
import dev.terrainpainter.core.Composer;
import dev.terrainpainter.core.MapShader;
import dev.terrainpainter.core.TerrainMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

final class MapViewport {
    private final Identifier textureId;
    private NativeImageBackedTexture texture;
    int width;
    int height;

    MapViewport(String name) {
        this.textureId = Identifier.of((String)"terrainpainter", (String)name);
    }

    void resize(int newWidth, int newHeight) {
        newWidth = Math.max(1, newWidth);
        newHeight = Math.max(1, newHeight);
        if (this.texture != null && this.width == newWidth && this.height == newHeight) {
            return;
        }
        this.close();
        this.width = newWidth;
        this.height = newHeight;
        this.texture = new NativeImageBackedTexture(new NativeImage(this.width, this.height, false));
        MinecraftClient.getInstance().getTextureManager().registerTexture(this.textureId, (AbstractTexture)this.texture);
    }

    void draw(DrawContext context, int x, int y) {
        context.drawTexture(this.textureId, x, y, 0.0f, 0.0f, this.width, this.height, this.width, this.height);
    }

    void upload(int[] pixels) {
        NativeImage image = this.texture.getImage();
        if (image == null) {
            return;
        }
        for (int py = 0; py < this.height; ++py) {
            for (int px = 0; px < this.width; ++px) {
                int argb = pixels[py * this.width + px];
                image.setColor(px, py, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF);
            }
        }
        this.texture.upload();
    }

    void paintTopDown(EditorSession session) {
        TerrainMap map = session.map;
        Composer composer = new Composer(map);
        int[] pixels = new int[this.width * this.height];
        for (int py = 0; py < this.height; ++py) {
            int z = session.view.cellZ((double)py + 0.5, this.height);
            int lastX = Integer.MIN_VALUE;
            int color = 0;
            for (int px = 0; px < this.width; ++px) {
                int x = session.view.cellX((double)px + 0.5, this.width);
                if (!map.contains(x, z)) {
                    pixels[py * this.width + px] = (px / 8 + py / 8 & 1) == 0 ? Theme.BG_CHECKER_A : Theme.BG_CHECKER_B;
                    continue;
                }
                if (x != lastX) {
                    color = MapViewport.cellColor(composer, x, z);
                    lastX = x;
                }
                pixels[py * this.width + px] = color;
            }
        }
        this.upload(pixels);
    }

    private static int cellColor(Composer composer, int x, int z) {
        TerrainMap map = composer.map;
        int h = map.height(x, z);
        int north = z > 0 ? map.height(x, z - 1) : h;
        String id = map.block(x, z);
        if (!composer.simple(x, z)) {
            Composer.Column column = composer.column(x, z);
            h = composer.solidTop(column);
            north = z > 0 ? composer.solidTop(composer.column(x, z - 1)) : h;
            String top = composer.id(composer.at(column, h), h);
            if (top != null) {
                id = top;
            }
        }
        return MapShader.shade(BlockColors.rgb(id), h, north, map.settings.seaLevel);
    }

    void close() {
        if (this.texture != null) {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(this.textureId);
            this.texture = null;
        }
    }
}

