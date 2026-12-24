package dev.terrainpainter.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

abstract class BaseScreen
extends Screen {
    protected final Screen parent;

    BaseScreen(Screen parent, String title) {
        super(Text.literal(title));
        this.parent = parent;
    }

    protected ButtonWidget button(String label, int x, int y, int w, Runnable action) {
        return this.button(label, x, y, w, 18, false, false, action);
    }

    protected ButtonWidget accentButton(String label, int x, int y, int w, Runnable action) {
        return this.button(label, x, y, w, 18, true, false, action);
    }

    protected ButtonWidget dangerButton(String label, int x, int y, int w, Runnable action) {
        return this.button(label, x, y, w, 18, false, true, action);
    }

    protected ButtonWidget button(String label, int x, int y, int w, int h, boolean primary, boolean danger, Runnable action) {
        return this.addDrawableChild(new FlatButton(x, y, w, h, Text.literal(label), primary, danger, action));
    }

    /** Renders a dark charcoal modal header bar matching the main editor toolbar. */
    protected void drawHeader(DrawContext context, String title) {
        context.fill(0, 0, this.width, Theme.TOOLBAR_HEIGHT, Theme.BG_TOOLBAR);
        Theme.hLine(context, 0, Theme.TOOLBAR_HEIGHT - 1, this.width, Theme.BORDER);
        Theme.text(context, this.textRenderer, title, 8, 8, Theme.TEXT);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, Theme.BG_MODAL);
    }

    @Override
    public void close() {
        this.client.setScreen(this.parent);
    }

    protected String fit(String text, int maxWidth) {
        return Theme.fit(this.textRenderer, text, maxWidth);
    }

    protected static String shortName(String id) {
        return id.substring(id.indexOf(':') + 1).replace('_', ' ');
    }

    /** Flat dark ButtonWidget replacing vanilla Minecraft textured buttons. */
    static final class FlatButton extends ButtonWidget {
        private final boolean primary;
        private final boolean danger;

        FlatButton(int x, int y, int width, int height, Text message, boolean primary, boolean danger, Runnable onPress) {
            super(x, y, width, height, message, btn -> onPress.run(), DEFAULT_NARRATION_SUPPLIER);
            this.primary = primary;
            this.danger = danger;
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            boolean hov = this.active && this.isHovered();
            int bg;
            int border;
            int fg;
            if (!this.active) {
                bg = Theme.BG_SURFACE;
                border = Theme.BORDER;
                fg = Theme.TEXT_DIM;
            } else if (this.primary) {
                bg = hov ? Theme.ACCENT_HOVER : Theme.ACCENT;
                border = 0;
                fg = 0xFFFFFFFF;
            } else if (this.danger) {
                bg = hov ? 0x55E05252 : Theme.DANGER_SOFT;
                border = Theme.DANGER;
                fg = hov ? 0xFFFFFFFF : Theme.DANGER;
            } else {
                bg = hov ? Theme.BG_CONTROL_HOVER : Theme.BG_CONTROL;
                border = hov ? Theme.BORDER_STRONG : Theme.BORDER;
                fg = Theme.TEXT;
            }
            Theme.softRect(context, this.getX(), this.getY(), this.getWidth(), this.getHeight(), bg, border);
            TextRenderer font = MinecraftClient.getInstance().textRenderer;
            String label = Theme.fit(font, this.getMessage().getString(), this.getWidth() - 8);
            Theme.textCentered(context, font, label, this.getX() + this.getWidth() / 2, this.getY() + (this.getHeight() - 8) / 2, fg);
        }
    }
}
