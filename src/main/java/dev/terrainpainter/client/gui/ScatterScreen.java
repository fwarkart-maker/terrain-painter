package dev.terrainpainter.client.gui;

import dev.terrainpainter.client.EditorSession;
import dev.terrainpainter.core.BrushSettings;
import dev.terrainpainter.core.ScatterList;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

final class ScatterScreen
extends BaseScreen {
    private static final int ROW = 22;
    private static final int LIST_TOP = Theme.TOOLBAR_HEIGHT + 6;
    private final EditorSession session = EditorSession.get();
    private int page;

    ScatterScreen(Screen parent) {
        super(parent, "Block Mix");
    }

    private int perPage() {
        return Math.max(1, (this.height - LIST_TOP - 72) / ROW);
    }

    @Override
    protected void init() {
        this.session.brush.structureMode = false;
        this.button("Structures >", this.width - 86, 3, 80, () -> this.client.setScreen(new StructureScreen(this.parent)));

        ScatterList list = this.session.scatter;
        int pages = Math.max(1, (list.entries().size() + this.perPage() - 1) / this.perPage());
        this.page = Math.min(this.page, pages - 1);
        int right = this.width - 8;
        for (int i = this.page * this.perPage(); i < Math.min(list.entries().size(), (this.page + 1) * this.perPage()); ++i) {
            int index = i;
            int y = LIST_TOP + (i - this.page * this.perPage()) * ROW;
            this.button("-", right - 96, y + 1, 20, () -> this.weight(index, -5));
            this.button("+", right - 50, y + 1, 20, () -> this.weight(index, 5));
            this.dangerButton("×", right - 24, y + 1, 20, () -> {
                list.entries().remove(index);
                this.clearAndInit();
            });
        }

        BrushSettings brush = this.session.brush;
        int third = (this.width - 20) / 3;
        int quarter = (this.width - 12 - third - 16) / 4;
        int spacingY = this.height - 66;
        this.button(brush.spaced ? "Gap " + brush.minSpacing() + "–" + brush.maxSpacing() : "Spacing: OFF", 6, spacingY, third, () -> {
            brush.spaced = !brush.spaced;
            this.clearAndInit();
        });
        String[] labels = new String[]{"Min -", "Min +", "Max -", "Max +"};
        for (int i = 0; i < labels.length; ++i) {
            int which = i;
            this.button(labels[i], 10 + third + i * (quarter + 4), spacingY, quarter, () -> {
                int change = which % 2 == 0 ? -1 : 1;
                if (which < 2) {
                    brush.setMinSpacing(brush.minSpacing() + change);
                } else {
                    brush.setMaxSpacing(brush.maxSpacing() + change);
                }
                brush.spaced = true;
                this.clearAndInit();
            });
        }

        int y = this.height - 44;
        this.button("Add Block", 6, y, third, () -> this.client.setScreen(new BlockPickerScreen(this, id -> list.add(id, 10))));
        this.button("Patch Size: " + brush.patchSize, 10 + third, y, third, () -> {
            brush.patchSize = brush.patchSize >= 8 ? 1 : brush.patchSize * 2;
            this.clearAndInit();
        });
        this.accentButton("Done", 14 + third * 2, y, third, this::close);

        this.button("< Prev", 6, this.height - 22, 60, () -> {
            this.page = Math.max(0, this.page - 1);
            this.clearAndInit();
        });
        this.button("Next >", this.width - 66, this.height - 22, 60, () -> {
            this.page = Math.min(pages - 1, this.page + 1);
            this.clearAndInit();
        });
    }

    private void weight(int index, int delta) {
        this.session.scatter.changeWeight(index, delta);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        this.drawHeader(context, "Block Mix");
        Theme.hLine(context, 0, this.height - 72, this.width, Theme.BORDER);

        ScatterList list = this.session.scatter;
        int total = Math.max(1, list.totalWeight());
        for (int i = this.page * this.perPage(); i < Math.min(list.entries().size(), (this.page + 1) * this.perPage()); ++i) {
            ScatterList.Entry e = list.entries().get(i);
            int y = LIST_TOP + (i - this.page * this.perPage()) * ROW;
            Theme.softRect(context, 6, y, this.width - 12, ROW - 2, Theme.BG_SURFACE, Theme.BORDER);
            context.fill(10, y + 4, 22, y + 16, 0xFF000000 | BlockColors.rgb(e.block));
            context.drawBorder(10, y + 4, 12, 12, Theme.BORDER_LIGHT);
            String label = shortName(e.block) + "  (" + Math.round((float)e.weight * 100.0f / (float)total) + "%)";
            Theme.text(context, this.textRenderer, this.fit(label, this.width - 140), 27, y + 6, Theme.TEXT);
            Theme.textCentered(context, this.textRenderer, Integer.toString(e.weight), this.width - 71, y + 6, Theme.TEXT_MUTED);
        }
        int pages = Math.max(1, (list.entries().size() + this.perPage() - 1) / this.perPage());
        Theme.textCentered(context, this.textRenderer, "Page " + (this.page + 1) + "/" + pages, this.width / 2, this.height - 17, Theme.TEXT_MUTED);
        // Render widgets on top of header & rows
        for (var drawable : this.children()) {
            if (drawable instanceof net.minecraft.client.gui.Drawable d) {
                d.render(context, mouseX, mouseY, delta);
            }
        }
    }
}
