package dev.terrainpainter.client.gui;

import java.util.function.IntConsumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

final class IntSlider
extends SliderWidget {
    private final String label;
    private final int min;
    private final int max;
    private final IntConsumer onChange;

    IntSlider(int x, int y, int width, int height, String label, int min, int max, int initial, IntConsumer onChange) {
        super(x, y, width, height, Text.empty(), (double)(initial - min) / (double)(Math.max(min + 1, max) - min));
        this.label = label;
        this.min = min;
        this.max = Math.max(min + 1, max);
        this.onChange = onChange;
        this.updateMessage();
    }

    private int current() {
        return this.min + (int)Math.round(this.value * (double)(this.max - this.min));
    }

    void set(int newValue) {
        this.value = Math.max(0.0, Math.min(1.0, (double)(newValue - this.min) / (double)(this.max - this.min)));
        this.updateMessage();
    }

    @Override
    protected void updateMessage() {
        this.setMessage(Text.literal(this.label + " " + this.current()));
    }

    @Override
    protected void applyValue() {
        this.onChange.accept(this.current());
    }

    @Override
    public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        int x = this.getX();
        int y = this.getY();
        int w = this.getWidth();
        int h = this.getHeight();
        boolean hov = this.active && this.isHovered();

        Theme.softRect(context, x, y, w, h, hov ? Theme.BG_CONTROL_HOVER : Theme.BG_CONTROL, hov ? Theme.BORDER_STRONG : Theme.BORDER);

        // Minimalist blue filled bar along the bottom edge of the compact control
        int pad = 4;
        int trackW = Math.max(1, w - pad * 2);
        int trackX = x + pad;
        int trackY = y + h - 4;
        context.fill(trackX, trackY, trackX + trackW, trackY + 2, this.active ? Theme.BG_TRACK : Theme.BG_SURFACE);
        if (this.active) {
            int fillW = (int)Math.round(this.value * trackW);
            if (fillW > 0) {
                context.fill(trackX, trackY, trackX + fillW, trackY + 2, hov ? Theme.ACCENT_HOVER : Theme.ACCENT);
            }
            int thumbX = Math.max(trackX + 1, Math.min(trackX + trackW - 2, trackX + fillW));
            context.fill(thumbX - 1, trackY - 1, thumbX + 2, trackY + 3, hov ? 0xFFFFFFFF : Theme.TEXT);
        }

        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int labelColor = !this.active ? Theme.TEXT_DIM : (hov ? Theme.TEXT : Theme.TEXT_MUTED);
        int valueColor = !this.active ? Theme.TEXT_DIM : Theme.TEXT;
        String valStr = Integer.toString(this.current());
        int valW = font.getWidth(valStr);
        Theme.text(context, font, Theme.fit(font, this.label, w - valW - 14), x + 5, y + 3, labelColor);
        Theme.textRight(context, font, valStr, x + w - 5, y + 3, valueColor);
    }
}
