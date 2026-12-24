package dev.terrainpainter.client.gui;

import dev.terrainpainter.client.EditorSession;
import dev.terrainpainter.client.StructureLibrary;
import dev.terrainpainter.core.BrushSettings;
import dev.terrainpainter.core.Placement;
import dev.terrainpainter.core.Structure;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;

final class StructureScreen
extends BaseScreen {
    private static final int ROW = 20;
    private static final int TOP = Theme.TOOLBAR_HEIGHT + 6;
    private final EditorSession session = EditorSession.get();
    private List<StructureLibrary.Entry> entries = List.of();
    private IntSlider minSlider;
    private IntSlider maxSlider;
    private int page;

    StructureScreen(Screen parent) {
        super(parent, "Structures");
    }

    @Override
    protected void init() {
        BrushSettings b = this.session.brush;
        b.structureMode = true;
        this.entries = StructureLibrary.scan();
        int w = (this.width - 20) / 2;
        int right = 12 + w;

        this.button("< Blocks", this.width - 76, 3, 70, () -> this.client.setScreen(new ScatterScreen(this.parent)));

        int perPage = Math.max(1, (this.height - TOP - 30) / ROW);
        int pages = Math.max(1, (this.entries.size() + perPage - 1) / perPage);
        this.page = Math.floorMod(this.page, pages);
        for (int i = this.page * perPage; i < Math.min(this.entries.size(), (this.page + 1) * perPage); ++i) {
            StructureLibrary.Entry e = this.entries.get(i);
            Structure s = e.structure();
            boolean enabled = s != null && b.enabled.contains(e.file());
            String label = s == null
                    ? "BAD " + e.file()
                    : (enabled ? "● " : "○ ") + e.file().replace(".nbt", "") + "  " + s.sizeX + "×" + s.sizeY + "×" + s.sizeZ;
            ButtonWidget btn = this.button(this.fit(label, w - 8), 6, TOP + (i - this.page * perPage) * ROW, w, 18, enabled, false, () -> {
                if (s == null) {
                    return;
                }
                if (!b.enabled.remove(e.file())) {
                    b.enabled.add(e.file());
                }
                this.clearAndInit();
            });
            btn.active = s != null;
        }

        int step = Math.min(22, (this.height - TOP - 28) / 10);
        int y = TOP;
        this.minSlider = this.addDrawableChild(new IntSlider(right, y, w, 18, "Min distance", 1, 128, b.minDistance(), v -> {
            b.setMinDistance(v);
            this.maxSlider.set(b.maxDistance());
        }));
        y += step;
        this.maxSlider = this.addDrawableChild(new IntSlider(right, y, w, 18, "Max distance", 1, 128, b.maxDistance(), v -> {
            b.setMaxDistance(v);
            this.minSlider.set(b.minDistance());
        }));
        y += step;
        this.addDrawableChild(new IntSlider(right, y, w, 18, "Density %", 1, 100, b.density, v -> b.density = v));
        y += step;
        this.toggle("Random Rotation: " + onOff(b.rotate), right, y, w, () -> b.rotate = !b.rotate);
        y += step;
        this.toggle("Random Mirror: " + onOff(b.mirror), right, y, w, () -> b.mirror = !b.mirror);
        y += step;
        this.toggle("Allow Clipping: " + onOff(b.clipping), right, y, w, () -> b.clipping = !b.clipping);
        y += step;
        IntSlider depth = this.addDrawableChild(new IntSlider(right, y, w, 18, "Max clip depth", 1, 32, b.clipDepth, v -> b.clipDepth = v));
        depth.active = b.clipping;
        y += step;
        this.toggle("Align: " + b.align, right, y, w, () -> {
            Placement.Align[] all = Placement.Align.values();
            b.align = all[(b.align.ordinal() + 1) % all.length];
        });
        y += step;
        this.addDrawableChild(new IntSlider(right, y, w, 18, "Sink", 0, 16, b.sink, v -> b.sink = v));
        y += step;
        if (b.erase) {
            this.dangerButton("Brush: ERASE", right, y, w, () -> {
                b.erase = false;
                this.clearAndInit();
            });
        } else {
            this.toggle("Brush: PLACE", right, y, w, () -> b.erase = true);
        }

        int third = (w - 8) / 3;
        this.button("Refresh", 6, this.height - 22, third, this::clearAndInit);
        this.button("Page " + (this.page + 1) + "/" + pages, 10 + third, this.height - 22, third, () -> {
            ++this.page;
            this.clearAndInit();
        });
        this.accentButton("Done", 14 + third * 2, this.height - 22, third, this::close);
    }

    private void toggle(String label, int x, int y, int w, Runnable action) {
        this.button(label, x, y, w, () -> {
            action.run();
            this.clearAndInit();
        });
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        this.drawHeader(context, "Structures  (" + this.session.brush.enabled.size() + " enabled)");
        Theme.vLine(context, (this.width - 20) / 2 + 9, Theme.TOOLBAR_HEIGHT, this.height - Theme.TOOLBAR_HEIGHT, Theme.BORDER);
        if (this.entries.isEmpty()) {
            Theme.text(context, this.textRenderer, "Put .nbt files in", 10, TOP + 12, Theme.WARNING);
            Theme.text(context, this.textRenderer, "config/terrainpainter/", 10, TOP + 24, Theme.TEXT_MUTED);
            Theme.text(context, this.textRenderer, "structures, then Refresh", 10, TOP + 36, Theme.TEXT_MUTED);
        }
        for (var child : this.children()) {
            if (child instanceof Drawable d) {
                d.render(context, mouseX, mouseY, delta);
            }
        }
    }
}
