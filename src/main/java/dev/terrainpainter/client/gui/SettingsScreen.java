package dev.terrainpainter.client.gui;

import dev.terrainpainter.client.EditorSession;
import dev.terrainpainter.core.MapSettings;
import dev.terrainpainter.core.TerrainMap;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

final class SettingsScreen
extends BaseScreen {
    private static final List<Integer> SIZES = List.of(128, 256, 512, 1024, 2048);
    private static final List<String> BIOMES = List.of("minecraft:plains", "minecraft:forest", "minecraft:desert", "minecraft:savanna", "minecraft:jungle", "minecraft:swamp", "minecraft:snowy_plains", "minecraft:ocean");
    private final EditorSession session = EditorSession.get();
    private int newWidth;
    private int newLength;
    private boolean confirmClear;

    SettingsScreen(Screen parent) {
        super(parent, "Map Settings");
        this.newWidth = this.session.map.width;
        this.newLength = this.session.map.length;
    }

    @Override
    protected void init() {
        MapSettings s = this.session.map.settings;
        int w = Math.min(168, (this.width - 24) / 2);
        int a = this.width / 2 - w - 3;
        int b = this.width / 2 + 3;
        int step = Math.min(24, (this.height - Theme.TOOLBAR_HEIGHT - 16) / 7);
        int y = Theme.TOOLBAR_HEIGHT + 12;

        this.cycle("Width: " + this.newWidth, a, y, w, () -> this.newWidth = next(SIZES, this.newWidth));
        this.cycle("Length: " + this.newLength, b, y, w, () -> this.newLength = next(SIZES, this.newLength));

        y += step;
        this.cycle("Apply Size", a, y, w, () -> {
            this.session.map = this.session.map.resized(this.newWidth, this.newLength);
            this.session.replaced();
        });
        if (this.confirmClear) {
            this.dangerButton("Tap Again to Erase", b, y, w, () -> {
                this.session.map = new TerrainMap(this.newWidth, this.newLength, this.session.map.settings);
                this.session.replaced();
                this.confirmClear = false;
                if (this.client.currentScreen == this) {
                    this.clearAndInit();
                }
            });
        } else {
            this.cycle("New Blank Map", b, y, w, () -> this.confirmClear = true);
        }

        y += step;
        this.addDrawableChild(new IntSlider(a, y, w, 19, "Sea level", -48, 160, s.seaLevel, v -> {
            s.seaLevel = v;
            this.session.previewDirty = true;
        }));
        this.addDrawableChild(new IntSlider(b, y, w, 19, "Base height", -48, 200, s.baseHeight, v -> s.baseHeight = v));

        y += step;
        this.addDrawableChild(new IntSlider(a, y, w, 19, "Filler depth", 0, 12, s.fillerDepth, v -> s.fillerDepth = v));
        this.cycle("Biome: " + shortName(s.biome), b, y, w, () -> s.biome = next(BIOMES, s.biome));

        y += step;
        this.cycle("Outside: " + s.edgeMode, a, y, w, () -> {
            MapSettings.EdgeMode[] modes = MapSettings.EdgeMode.values();
            s.edgeMode = modes[(s.edgeMode.ordinal() + 1) % modes.length];
        });
        boolean auto = s.stoneBlock.equals("auto");
        this.cycle(this.fit("Stone: " + (auto ? "auto" : shortName(s.stoneBlock)), w - 8), b, y, w, () -> {
            if (auto) {
                this.client.setScreen(new BlockPickerScreen(this, id -> s.stoneBlock = id));
            } else {
                s.stoneBlock = "auto";
            }
        });

        y += step;
        this.cycle("Trees/Ores: " + (s.features ? "ON" : "OFF"), a, y, w, () -> s.features = !s.features);
        this.cycle("Structures: " + (s.structures ? "ON" : "OFF"), b, y, w, () -> s.structures = !s.structures);

        this.accentButton("Done", this.width - 66, 3, 60, this::close);
    }

    private void cycle(String label, int x, int y, int w, Runnable action) {
        this.button(label, x, y, w, () -> {
            action.run();
            if (this.client.currentScreen == this) {
                this.clearAndInit();
            }
        });
    }

    private static <T> T next(List<T> options, T current) {
        return options.get((options.indexOf(current) + 1) % options.size());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        this.drawHeader(context, "Map Settings  —  " + this.session.map.width + " × " + this.session.map.length);
        for (var child : this.children()) {
            if (child instanceof net.minecraft.client.gui.Drawable d) {
                d.render(context, mouseX, mouseY, delta);
            }
        }
    }
}
