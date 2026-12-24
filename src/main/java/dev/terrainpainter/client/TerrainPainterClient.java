/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.api.ClientModInitializer
 *  net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
 *  net.fabricmc.fabric.api.client.screen.v1.Screens
 *  net.minecraft.client.gui.screen.Screen
 *  net.minecraft.client.gui.screen.world.CreateWorldScreen
 *  net.minecraft.client.gui.widget.ButtonWidget
 *  net.minecraft.text.Text
 */
package dev.terrainpainter.client;

import dev.terrainpainter.client.gui.EditorScreen;
import dev.terrainpainter.worldgen.PaintedChunkGenerator;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class TerrainPainterClient
implements ClientModInitializer {
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof CreateWorldScreen)) {
                return;
            }
            CreateWorldScreen createWorld = (CreateWorldScreen)screen;
            int margin = (width - 316) / 2 - 6;
            int buttonWidth = Math.max(56, Math.min(100, margin));
            int y = margin >= 56 ? height - 26 : 26;
            boolean active = createWorld.getWorldCreator().getGeneratorOptionsHolder().selectedDimensions().getChunkGenerator() instanceof PaintedChunkGenerator;
            String label = active ? "\u2714 Painted" : "Paint Map";
            Screens.getButtons((Screen)screen).removeIf(widget -> {
                String text = widget.getMessage().getString();
                return text.equals("Paint Map") || text.equals("\u2714 Painted");
            });
            Screens.getButtons((Screen)screen).add(ButtonWidget.builder((Text)Text.literal((String)label), button -> client.setScreen((Screen)new EditorScreen(createWorld))).dimensions(width - buttonWidth - 3, y, buttonWidth, 20).build());
        });
    }
}

