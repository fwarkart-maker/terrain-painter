package dev.terrainpainter.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Scrollable left sidebar containing collapsible sections and custom minimalist
 * dark controls (tool buttons, sliders, segmented toggles, block swatches, and
 * action buttons). Replaces Minecraft's default grey widgets inside the editor.
 */
final class SidebarPanel {
    private static final int PAD_X = 7;
    private static final int ROW_GAP = 4;

    private final List<Entry> entries = new ArrayList<>();
    private final Set<String> collapsedSections;
    private final Runnable onRelayout;

    private int x;
    private int y;
    private int width;
    private int height;
    private int scroll;
    private int contentHeight;
    private SliderEntry draggingSlider;
    private boolean draggingScroll;
    private double lastDragY;
    private String footerLabel;
    private Runnable footerAction;
    private boolean footerAccent;
    private static final int FOOTER_HEIGHT = 26;

    SidebarPanel(Set<String> collapsedSections, Runnable onRelayout) {
        this.collapsedSections = collapsedSections;
        this.onRelayout = onRelayout;
    }

    void setBounds(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.clampScroll();
    }

    void clear() {
        this.entries.clear();
        this.draggingSlider = null;
        this.footerLabel = null;
        this.footerAction = null;
        this.footerAccent = false;
    }

    void footer(String label, boolean accent, Runnable action) {
        this.footerLabel = label;
        this.footerAccent = accent;
        this.footerAction = action;
    }

    private int bodyHeight() {
        return this.footerAction != null ? Math.max(0, this.height - FOOTER_HEIGHT) : this.height;
    }

    private int innerWidth() {
        return Math.max(40, this.width - PAD_X * 2);
    }

    /** Adds a collapsible section header. Returns true if the section is currently expanded. */
    boolean section(String key, String title) {
        boolean collapsed = this.collapsedSections.contains(key);
        this.entries.add(new SectionHeader(key, title, collapsed));
        return !collapsed;
    }

    void toolGrid(List<ToolTile> tiles, int minTileWidth) {
        this.entries.add(new ToolGridEntry(tiles, minTileWidth));
    }

    void slider(String label, int min, int max, int value, String suffix, IntConsumer onChange) {
        this.entries.add(new SliderEntry(label, min, max, value, suffix, onChange));
    }

    void slider(String label, int min, int max, int value, IntConsumer onChange) {
        this.slider(label, min, max, value, "", onChange);
    }

    void segmented(String[] labels, int activeIndex, boolean dangerActive, IntConsumer onSelect) {
        this.entries.add(new SegmentedEntry(labels, activeIndex, dangerActive, onSelect));
    }

    void segmented(String[] labels, int activeIndex, IntConsumer onSelect) {
        this.segmented(labels, activeIndex, false, onSelect);
    }

    void button(String label, boolean primary, Runnable action) {
        this.entries.add(new ButtonEntry(label, primary, action));
    }

    void swatchButton(String label, int rgb, Runnable action) {
        this.entries.add(new SwatchEntry(label, rgb, action));
    }

    void hint(String text) {
        this.entries.add(new HintEntry(text));
    }

    void finishLayout() {
        int cy = 6;
        int iw = this.innerWidth();
        for (Entry e : this.entries) {
            if (e instanceof SectionHeader && cy > 6) {
                cy += 3;
            }
            e.relY = cy;
            e.height = e.measureHeight(iw);
            cy += e.height + (e instanceof SectionHeader ? 3 : ROW_GAP);
        }
        this.contentHeight = cy + 4;
        this.clampScroll();
    }

    private void clampScroll() {
        int max = Math.max(0, this.contentHeight - this.bodyHeight());
        this.scroll = Math.max(0, Math.min(max, this.scroll));
    }

    private boolean hasFooter() {
        return this.footerAction != null && this.height >= FOOTER_HEIGHT + 20;
    }

    void render(DrawContext ctx, TextRenderer font, int mouseX, int mouseY) {
        // Near-black sidebar background
        ctx.fill(this.x, this.y, this.x + this.width, this.y + this.height, Theme.BG_SIDEBAR);

        int bh = this.bodyHeight();
        int iw = this.innerWidth();
        int ix = this.x + PAD_X;
        boolean insideBody = Theme.hit(mouseX, mouseY, this.x, this.y, this.width, bh);

        ctx.enableScissor(this.x, this.y, this.x + this.width, this.y + bh);
        for (Entry e : this.entries) {
            int ey = this.y + e.relY - this.scroll;
            if (ey + e.height < this.y || ey > this.y + bh) {
                continue;
            }
            e.render(ctx, font, ix, ey, iw, insideBody ? mouseX : -1, insideBody ? mouseY : -1);
        }
        ctx.disableScissor();

        // Thin minimalist scrollbar when content exceeds viewport height
        if (this.contentHeight > bh && bh > 12) {
            int trackH = bh - 4;
            int thumbH = Math.max(16, (int)((double)bh / this.contentHeight * trackH));
            int maxScroll = this.contentHeight - bh;
            int thumbY = this.y + 2 + (int)((double)this.scroll / Math.max(1, maxScroll) * (trackH - thumbH));
            ctx.fill(this.x + this.width - 3, thumbY, this.x + this.width - 1, thumbY + thumbH, Theme.BORDER_LIGHT);
        }

        // Pinned footer action (e.g. "Use for World")
        if (this.hasFooter()) {
            int fy = this.y + this.height - FOOTER_HEIGHT;
            ctx.fill(this.x, fy, this.x + this.width, this.y + this.height, Theme.BG_SIDEBAR);
            Theme.hLine(ctx, this.x, fy, this.width, Theme.BORDER);
            int bx = this.x + PAD_X;
            int by = fy + 4;
            int bw = this.innerWidth();
            int btnH = 18;
            boolean hov = Theme.hit(mouseX, mouseY, bx, by, bw, btnH);
            int bg = this.footerAccent ? (hov ? Theme.ACCENT_HOVER : Theme.ACCENT) : (hov ? Theme.BG_CONTROL_HOVER : Theme.BG_CONTROL);
            int border = this.footerAccent ? 0 : Theme.BORDER_STRONG;
            Theme.softRect(ctx, bx, by, bw, btnH, bg, border);
            Theme.textCentered(ctx, font, Theme.fit(font, this.footerLabel, bw - 8), bx + bw / 2, by + 5, this.footerAccent ? 0xFFFFFFFF : Theme.TEXT);
        }
    }

    boolean mouseClicked(double mx, double my, int button) {
        if (!Theme.hit(mx, my, this.x, this.y, this.width, this.height)) {
            return false;
        }
        if (button != 0) {
            return true;
        }
        if (this.hasFooter()) {
            int fy = this.y + this.height - FOOTER_HEIGHT;
            if (my >= fy) {
                int bx = this.x + PAD_X;
                int by = fy + 4;
                if (Theme.hit(mx, my, bx, by, this.innerWidth(), 18) && this.footerAction != null) {
                    this.footerAction.run();
                }
                return true;
            }
        }
        int bh = this.bodyHeight();
        int ix = this.x + PAD_X;
        int iw = this.innerWidth();
        for (Entry e : this.entries) {
            int ey = this.y + e.relY - this.scroll;
            if (my >= ey && my < ey + e.height && my < this.y + bh) {
                if (e.mouseClicked(mx, my, ix, ey, iw)) {
                    if (e instanceof SliderEntry se) {
                        this.draggingSlider = se;
                    }
                    return true;
                }
            }
        }
        // Touch-friendly drag scrolling on empty sidebar space
        if (this.contentHeight > bh) {
            this.draggingScroll = true;
            this.lastDragY = my;
        }
        return true;
    }

    boolean mouseDragged(double mx, double my, double dy) {
        if (this.draggingSlider != null) {
            this.draggingSlider.updateFromMouse(mx, this.x + PAD_X, this.innerWidth());
            return true;
        }
        if (this.draggingScroll) {
            this.scroll -= (int)Math.round(my - this.lastDragY);
            this.lastDragY = my;
            this.clampScroll();
            return true;
        }
        return false;
    }

    boolean mouseReleased() {
        boolean handled = this.draggingSlider != null || this.draggingScroll;
        this.draggingSlider = null;
        this.draggingScroll = false;
        return handled;
    }

    boolean mouseScrolled(double mx, double my, double vertical) {
        if (!Theme.hit(mx, my, this.x, this.y, this.width, this.height) || vertical == 0.0) {
            return false;
        }
        this.scroll -= (int)Math.round(vertical * 18.0);
        this.clampScroll();
        return true;
    }

    String tooltipAt(int mouseX, int mouseY) {
        int bh = this.bodyHeight();
        if (!Theme.hit(mouseX, mouseY, this.x, this.y, this.width, bh)) {
            return null;
        }
        int ix = this.x + PAD_X;
        int iw = this.innerWidth();
        for (Entry e : this.entries) {
            int ey = this.y + e.relY - this.scroll;
            if (mouseY >= ey && mouseY < ey + e.height) {
                String tip = e.tooltipAt(mouseX, mouseY, ix, ey, iw);
                if (tip != null) {
                    return tip;
                }
            }
        }
        return null;
    }

    record ToolTile(String label, DropdownMenu.IconDrawer icon, boolean selected, Runnable action) {
    }

    private abstract static class Entry {
        int relY;
        int height;

        abstract int measureHeight(int innerWidth);

        abstract void render(DrawContext ctx, TextRenderer font, int x, int y, int w, int mx, int my);

        boolean mouseClicked(double mx, double my, int x, int y, int w) {
            return false;
        }

        String tooltipAt(int mx, int my, int x, int y, int w) {
            return null;
        }
    }

    private final class SectionHeader extends Entry {
        private final String key;
        private final String title;
        private final boolean collapsed;

        SectionHeader(String key, String title, boolean collapsed) {
            this.key = key;
            this.title = title;
            this.collapsed = collapsed;
        }

        @Override
        int measureHeight(int innerWidth) {
            return 14;
        }

        @Override
        void render(DrawContext ctx, TextRenderer font, int x, int y, int w, int mx, int my) {
            boolean hov = Theme.hit(mx, my, x - PAD_X, y, w + PAD_X * 2, this.height);
            Theme.hLine(ctx, x - PAD_X, y, w + PAD_X * 2, Theme.BORDER);
            if (hov) {
                ctx.fill(x - PAD_X, y + 1, x + w + PAD_X, y + this.height, Theme.BG_SECTION);
            }
            int iconColor = hov ? Theme.TEXT : Theme.TEXT_MUTED;
            if (this.collapsed) {
                Icons.chevronRight(ctx, x + 1, y + 5, iconColor);
            } else {
                Icons.chevronDown(ctx, x, y + 6, iconColor);
            }
            Theme.text(ctx, font, this.title, x + 9, y + 3, hov ? Theme.TEXT : Theme.TEXT_MUTED);
        }

        @Override
        boolean mouseClicked(double mx, double my, int x, int y, int w) {
            if (!SidebarPanel.this.collapsedSections.remove(this.key)) {
                SidebarPanel.this.collapsedSections.add(this.key);
            }
            SidebarPanel.this.onRelayout.run();
            return true;
        }
    }

    private static final class ToolGridEntry extends Entry {
        private static final int TILE_H = 22;
        private static final int GAP = 2;
        private final List<ToolTile> tiles;
        private final int minTileWidth;

        ToolGridEntry(List<ToolTile> tiles, int minTileWidth) {
            this.tiles = tiles;
            this.minTileWidth = minTileWidth;
        }

        private int cols(int w) {
            int maxCols = Math.max(2, (w + GAP) / (this.minTileWidth + GAP));
            return Math.max(1, Math.min(4, Math.min(this.tiles.size(), maxCols)));
        }

        @Override
        int measureHeight(int innerWidth) {
            int cols = this.cols(innerWidth);
            int rows = (this.tiles.size() + cols - 1) / cols;
            return rows * TILE_H + Math.max(0, rows - 1) * GAP;
        }

        @Override
        void render(DrawContext ctx, TextRenderer font, int x, int y, int w, int mx, int my) {
            int cols = this.cols(w);
            int tileW = (w - (cols - 1) * GAP) / cols;
            for (int i = 0; i < this.tiles.size(); i++) {
                ToolTile tile = this.tiles.get(i);
                int col = i % cols;
                int row = i / cols;
                int tx = x + col * (tileW + GAP);
                int ty = y + row * (TILE_H + GAP);
                boolean hov = Theme.hit(mx, my, tx, ty, tileW, TILE_H);
                int bg = tile.selected ? Theme.ACCENT_SOFT : (hov ? Theme.BG_CONTROL_HOVER : Theme.BG_CONTROL);
                int border = tile.selected ? Theme.ACCENT : (hov ? Theme.BORDER_STRONG : Theme.BORDER);
                Theme.softRect(ctx, tx, ty, tileW, TILE_H, bg, border);
                int fg = tile.selected ? Theme.ACCENT_HOVER : (hov ? Theme.TEXT : Theme.TEXT_MUTED);
                tile.icon.draw(ctx, tx + (tileW - 9) / 2, ty + (TILE_H - 9) / 2, fg);
            }
        }

        @Override
        boolean mouseClicked(double mx, double my, int x, int y, int w) {
            int cols = this.cols(w);
            int tileW = (w - (cols - 1) * GAP) / cols;
            for (int i = 0; i < this.tiles.size(); i++) {
                int col = i % cols;
                int row = i / cols;
                int tx = x + col * (tileW + GAP);
                int ty = y + row * (TILE_H + GAP);
                if (Theme.hit(mx, my, tx, ty, tileW, TILE_H)) {
                    this.tiles.get(i).action.run();
                    return true;
                }
            }
            return false;
        }

        @Override
        String tooltipAt(int mx, int my, int x, int y, int w) {
            int cols = this.cols(w);
            int tileW = (w - (cols - 1) * GAP) / cols;
            for (int i = 0; i < this.tiles.size(); i++) {
                int col = i % cols;
                int row = i / cols;
                int tx = x + col * (tileW + GAP);
                int ty = y + row * (TILE_H + GAP);
                if (Theme.hit(mx, my, tx, ty, tileW, TILE_H)) {
                    return this.tiles.get(i).label;
                }
            }
            return null;
        }
    }

    private static final class SliderEntry extends Entry {
        private final String label;
        private final int min;
        private final int max;
        private int value;
        private final String suffix;
        private final IntConsumer onChange;

        SliderEntry(String label, int min, int max, int value, String suffix, IntConsumer onChange) {
            this.label = label;
            this.min = min;
            this.max = Math.max(min + 1, max);
            this.value = Math.max(min, Math.min(this.max, value));
            this.suffix = suffix;
            this.onChange = onChange;
        }

        @Override
        int measureHeight(int innerWidth) {
            return 20;
        }

        @Override
        void render(DrawContext ctx, TextRenderer font, int x, int y, int w, int mx, int my) {
            boolean hov = Theme.hit(mx, my, x, y, w, this.height);
            Theme.text(ctx, font, this.label, x, y + 1, hov ? Theme.TEXT : Theme.TEXT_MUTED);
            Theme.textRight(ctx, font, this.value + this.suffix, x + w, y + 1, Theme.TEXT);

            int trackY = y + 13;
            int trackH = 3;
            ctx.fill(x, trackY, x + w, trackY + trackH, Theme.BG_TRACK);
            double frac = (double)(this.value - this.min) / (double)(this.max - this.min);
            int fillW = (int)Math.round(frac * w);
            if (fillW > 0) {
                ctx.fill(x, trackY, x + fillW, trackY + trackH, hov ? Theme.ACCENT_HOVER : Theme.ACCENT);
            }
            int thumbX = Math.max(x + 2, Math.min(x + w - 3, x + fillW));
            ctx.fill(thumbX - 2, trackY - 2, thumbX + 3, trackY + trackH + 2, hov ? 0xFFFFFFFF : Theme.TEXT);
        }

        void updateFromMouse(double mx, int x, int w) {
            double frac = Math.max(0.0, Math.min(1.0, (mx - x) / Math.max(1, w)));
            int next = this.min + (int)Math.round(frac * (this.max - this.min));
            if (next != this.value) {
                this.value = next;
                this.onChange.accept(next);
            }
        }

        @Override
        boolean mouseClicked(double mx, double my, int x, int y, int w) {
            this.updateFromMouse(mx, x, w);
            return true;
        }
    }

    private static final class SegmentedEntry extends Entry {
        private final String[] labels;
        private final int active;
        private final boolean dangerActive;
        private final IntConsumer onSelect;

        SegmentedEntry(String[] labels, int active, boolean dangerActive, IntConsumer onSelect) {
            this.labels = labels;
            this.active = active;
            this.dangerActive = dangerActive;
            this.onSelect = onSelect;
        }

        @Override
        int measureHeight(int innerWidth) {
            return 17;
        }

        @Override
        void render(DrawContext ctx, TextRenderer font, int x, int y, int w, int mx, int my) {
            Theme.softRect(ctx, x, y, w, this.height, Theme.BG_CONTROL, Theme.BORDER);
            int count = this.labels.length;
            for (int i = 0; i < count; i++) {
                int sx = x + i * w / count;
                int ex = x + (i + 1) * w / count;
                int sw = ex - sx;
                boolean isActive = i == this.active;
                boolean hov = Theme.hit(mx, my, sx, y, sw, this.height);
                if (isActive) {
                    int fill = this.dangerActive ? Theme.DANGER_SOFT : Theme.ACCENT_SOFT;
                    int bar = this.dangerActive ? Theme.DANGER : Theme.ACCENT;
                    ctx.fill(sx + 1, y + 1, ex - 1, y + this.height - 1, fill);
                    ctx.fill(sx + 1, y + this.height - 2, ex - 1, y + this.height - 1, bar);
                } else if (hov) {
                    ctx.fill(sx + 1, y + 1, ex - 1, y + this.height - 1, Theme.BG_CONTROL_HOVER);
                }
                if (i > 0) {
                    Theme.vLine(ctx, sx, y + 2, this.height - 4, Theme.BORDER);
                }
                int fg = isActive ? Theme.TEXT : (hov ? Theme.TEXT : Theme.TEXT_MUTED);
                Theme.textCentered(ctx, font, Theme.fit(font, this.labels[i], sw - 4), sx + sw / 2, y + 5, fg);
            }
        }

        @Override
        boolean mouseClicked(double mx, double my, int x, int y, int w) {
            int count = this.labels.length;
            int idx = (int)((mx - x) * count / Math.max(1, w));
            idx = Math.max(0, Math.min(count - 1, idx));
            this.onSelect.accept(idx);
            return true;
        }
    }

    private static final class ButtonEntry extends Entry {
        private final String label;
        private final boolean primary;
        private final Runnable action;

        ButtonEntry(String label, boolean primary, Runnable action) {
            this.label = label;
            this.primary = primary;
            this.action = action;
        }

        @Override
        int measureHeight(int innerWidth) {
            return 17;
        }

        @Override
        void render(DrawContext ctx, TextRenderer font, int x, int y, int w, int mx, int my) {
            boolean hov = Theme.hit(mx, my, x, y, w, this.height);
            int bg = this.primary ? (hov ? Theme.ACCENT_HOVER : Theme.ACCENT) : (hov ? Theme.BG_CONTROL_HOVER : Theme.BG_CONTROL);
            int border = this.primary ? 0 : (hov ? Theme.BORDER_STRONG : Theme.BORDER);
            Theme.softRect(ctx, x, y, w, this.height, bg, border);
            Theme.textCentered(ctx, font, Theme.fit(font, this.label, w - 8), x + w / 2, y + 5, this.primary ? 0xFFFFFFFF : Theme.TEXT);
        }

        @Override
        boolean mouseClicked(double mx, double my, int x, int y, int w) {
            this.action.run();
            return true;
        }
    }

    private static final class SwatchEntry extends Entry {
        private final String label;
        private final int rgb;
        private final Runnable action;

        SwatchEntry(String label, int rgb, Runnable action) {
            this.label = label;
            this.rgb = rgb;
            this.action = action;
        }

        @Override
        int measureHeight(int innerWidth) {
            return 18;
        }

        @Override
        void render(DrawContext ctx, TextRenderer font, int x, int y, int w, int mx, int my) {
            boolean hov = Theme.hit(mx, my, x, y, w, this.height);
            Theme.softRect(ctx, x, y, w, this.height, hov ? Theme.BG_CONTROL_HOVER : Theme.BG_CONTROL, hov ? Theme.BORDER_STRONG : Theme.BORDER);
            int sw = 10;
            ctx.fill(x + 4, y + 4, x + 4 + sw, y + 4 + sw, 0xFF000000 | this.rgb);
            ctx.drawBorder(x + 4, y + 4, sw, sw, Theme.BORDER_LIGHT);
            Theme.text(ctx, font, Theme.fit(font, this.label, w - 28), x + 18, y + 5, Theme.TEXT);
            Icons.chevronRight(ctx, x + w - 9, y + 6, Theme.TEXT_MUTED);
        }

        @Override
        boolean mouseClicked(double mx, double my, int x, int y, int w) {
            this.action.run();
            return true;
        }
    }

    private static final class HintEntry extends Entry {
        private final String text;

        HintEntry(String text) {
            this.text = text;
        }

        @Override
        int measureHeight(int innerWidth) {
            return 12;
        }

        @Override
        void render(DrawContext ctx, TextRenderer font, int x, int y, int w, int mx, int my) {
            Theme.text(ctx, font, Theme.fit(font, this.text, w), x, y + 2, Theme.TEXT_MUTED);
        }
    }
}
