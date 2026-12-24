package dev.terrainpainter.client.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Shared dark palette and minimalist drawing helpers inspired by Blender,
 * Roblox Studio, and Axiom.
 */
final class Theme {
    // Surfaces
    static final int BG_VIEWPORT = 0xFF0E0E10;
    static final int BG_SIDEBAR = 0xFF141417;
    static final int BG_TOOLBAR = 0xFF222226;
    static final int BG_SURFACE = 0xFF1B1B1F;
    static final int BG_CONTROL = 0xFF1E1E23;
    static final int BG_CONTROL_HOVER = 0xFF2B2B32;
    static final int BG_CONTROL_ACTIVE = 0xFF33333C;
    static final int BG_SECTION = 0xFF19191D;
    static final int BG_POPOVER = 0xF519191D;
    static final int BG_STATUS = 0xCC121215;
    static final int BG_MODAL = 0xFF141417;
    static final int BG_MODAL_CARD = 0xFF1B1B1F;
    static final int BG_TRACK = 0xFF2C2C33;
    static final int BG_CHECKER_A = 0xFF18181B;
    static final int BG_CHECKER_B = 0xFF1E1E22;

    // Borders / separators
    static final int BORDER = 0xFF2E2E35;
    static final int BORDER_STRONG = 0xFF3F3F48;
    static final int BORDER_LIGHT = 0xFF52525C;

    // Typography
    static final int TEXT = 0xFFE6E6EA;
    static final int TEXT_MUTED = 0xFF9C9CA6;
    static final int TEXT_DIM = 0xFF62626B;

    // Accent (restrained blue)
    static final int ACCENT = 0xFF3B82F6;
    static final int ACCENT_HOVER = 0xFF5294FA;
    static final int ACCENT_SOFT = 0x333B82F6;
    static final int ACCENT_BORDER = 0x883B82F6;

    // Semantic colors (used sparingly)
    static final int DANGER = 0xFFE05252;
    static final int DANGER_SOFT = 0x33E05252;
    static final int SUCCESS = 0xFF4ADE80;
    static final int WARNING = 0xFFFACC15;
    static final int INFO = 0xFF38BDF8;

    // Layout metrics
    static final int TOOLBAR_HEIGHT = 24;
    static final int STATUS_HEIGHT = 14;
    static final int SIDEBAR_DEFAULT_WIDTH = 136;
    static final int SIDEBAR_MIN_WIDTH = 104;
    static final int SIDEBAR_MAX_WIDTH = 240;
    static final int RESIZE_HANDLE_HALF = 4;

    private Theme() {
    }

    /** Draws a flat rectangle with a subtle 1px border. */
    static void panel(DrawContext ctx, int x, int y, int w, int h, int bg, int border) {
        if (w <= 0 || h <= 0) {
            return;
        }
        ctx.fill(x, y, x + w, y + h, bg);
        if (border != 0 && w >= 2 && h >= 2) {
            ctx.drawBorder(x, y, w, h, border);
        }
    }

    /** Draws a flat 1px-chamfered button/card for a crisp modern look without Minecraft bevels. */
    static void softRect(DrawContext ctx, int x, int y, int w, int h, int bg, int border) {
        if (w <= 2 || h <= 2) {
            panel(ctx, x, y, w, h, bg, border);
            return;
        }
        // Inner body excluding the 4 corner pixels
        ctx.fill(x + 1, y, x + w - 1, y + h, bg);
        ctx.fill(x, y + 1, x + w, y + h - 1, bg);
        if (border != 0) {
            ctx.fill(x + 1, y, x + w - 1, y + 1, border);
            ctx.fill(x + 1, y + h - 1, x + w - 1, y + h, border);
            ctx.fill(x, y + 1, x + 1, y + h - 1, border);
            ctx.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
        }
    }

    static void hLine(DrawContext ctx, int x, int y, int w, int color) {
        if (w > 0) {
            ctx.fill(x, y, x + w, y + 1, color);
        }
    }

    static void vLine(DrawContext ctx, int x, int y, int h, int color) {
        if (h > 0) {
            ctx.fill(x, y, x + 1, y + h, color);
        }
    }

    static void text(DrawContext ctx, TextRenderer font, String text, int x, int y, int color) {
        ctx.drawText(font, text, x, y, color, false);
    }

    static void textCentered(DrawContext ctx, TextRenderer font, String text, int cx, int y, int color) {
        int tw = font.getWidth(text);
        ctx.drawText(font, text, cx - tw / 2, y, color, false);
    }

    static void textRight(DrawContext ctx, TextRenderer font, String text, int rightX, int y, int color) {
        int tw = font.getWidth(text);
        ctx.drawText(font, text, rightX - tw, y, color, false);
    }

    static String fit(TextRenderer font, String text, int maxWidth) {
        if (maxWidth <= 0) {
            return "";
        }
        if (font.getWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int ellW = font.getWidth(ellipsis);
        if (maxWidth <= ellW) {
            return "";
        }
        return font.trimToWidth(text, maxWidth - ellW) + ellipsis;
    }

    /** Renders a compact dark tooltip near the cursor, clamped inside screen bounds. */
    static void tooltip(DrawContext ctx, TextRenderer font, String label, int mouseX, int mouseY, int screenW, int screenH) {
        if (label == null || label.isEmpty()) {
            return;
        }
        int padX = 5;
        int w = font.getWidth(label) + padX * 2;
        int h = 15;
        int x = mouseX + 8;
        int y = mouseY + 12;
        if (x + w > screenW - 2) {
            x = screenW - w - 2;
        }
        if (y + h > screenH - 2) {
            y = mouseY - h - 4;
        }
        x = Math.max(2, x);
        y = Math.max(2, y);
        softRect(ctx, x, y, w, h, BG_POPOVER, BORDER_STRONG);
        text(ctx, font, label, x + padX, y + 4, TEXT);
    }

    static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static int maxSidebarWidth(int screenWidth) {
        return Math.max(SIDEBAR_MIN_WIDTH, Math.min(SIDEBAR_MAX_WIDTH, screenWidth - 160));
    }

    static int clampSidebarWidth(int width, int screenWidth) {
        return Math.max(SIDEBAR_MIN_WIDTH, Math.min(maxSidebarWidth(screenWidth), width));
    }
}
