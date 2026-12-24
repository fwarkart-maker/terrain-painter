package dev.terrainpainter.client.gui;

import dev.terrainpainter.core.BrushShape;
import dev.terrainpainter.core.Tool;
import dev.terrainpainter.core.VolumeStroke;
import net.minecraft.client.gui.DrawContext;

/**
 * Procedural monochrome 9x9 / 7x7 vector icons drawn via exact DrawContext fills
 * so they remain razor-sharp at every GUI scale and on mobile launchers with no
 * external texture dependencies.
 */
final class Icons {
    private Icons() {
    }

    static void forTool(DrawContext ctx, Tool tool, int x, int y, int color) {
        switch (tool) {
            case PAINT -> brush(ctx, x, y, color);
            case SCATTER -> scatter(ctx, x, y, color);
            case RAISE -> raise(ctx, x, y, color);
            case LOWER -> lower(ctx, x, y, color);
            case SMOOTH -> smooth(ctx, x, y, color);
            case FLATTEN -> flatten(ctx, x, y, color);
            case POINTS -> points(ctx, x, y, color);
            case PICK -> picker(ctx, x, y, color);
        }
    }

    static void forShape3D(DrawContext ctx, VolumeStroke.Shape shape, int x, int y, int color) {
        switch (shape) {
            case SPHERE -> sphere(ctx, x, y, color);
            case CUBE -> cube(ctx, x, y, color);
            case SMOOTH -> smoothSphere(ctx, x, y, color);
            case POINTS -> points(ctx, x, y, color);
        }
    }

    static void forBrushShape(DrawContext ctx, BrushShape shape, int x, int y, int color) {
        switch (shape) {
            case CIRCLE -> sphere(ctx, x, y, color);
            case SOFT -> smoothSphere(ctx, x, y, color);
            case SQUARE -> {
                ctx.drawBorder(x + 1, y + 1, 7, 7, color);
            }
        }
    }

    /** 9x9 diagonal brush icon. */
    static void brush(DrawContext ctx, int x, int y, int c) {
        // Handle
        ctx.fill(x + 6, y + 1, x + 8, y + 2, c);
        ctx.fill(x + 5, y + 2, x + 7, y + 3, c);
        ctx.fill(x + 4, y + 3, x + 6, y + 4, c);
        ctx.fill(x + 3, y + 4, x + 5, y + 5, c);
        // Brush tip
        ctx.fill(x + 2, y + 5, x + 4, y + 7, c);
        ctx.fill(x + 1, y + 6, x + 3, y + 8, c);
        ctx.fill(x + 0, y + 7, x + 2, y + 8, c);
    }

    /** 9x9 stipple/scatter dots icon. */
    static void scatter(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 1, y + 1, x + 3, y + 3, c);
        ctx.fill(x + 6, y + 1, x + 8, y + 3, c);
        ctx.fill(x + 4, y + 4, x + 6, y + 6, c);
        ctx.fill(x + 1, y + 6, x + 3, y + 8, c);
        ctx.fill(x + 7, y + 7, x + 8, y + 8, c);
    }

    /** 9x9 raise terrain (up arrow over slope). */
    static void raise(DrawContext ctx, int x, int y, int c) {
        // Up arrow tip
        ctx.fill(x + 4, y + 1, x + 5, y + 2, c);
        ctx.fill(x + 3, y + 2, x + 6, y + 3, c);
        ctx.fill(x + 2, y + 3, x + 7, y + 4, c);
        ctx.fill(x + 4, y + 3, x + 5, y + 6, c);
        // Baseline mound
        ctx.fill(x + 0, y + 7, x + 9, y + 8, c);
        ctx.fill(x + 2, y + 6, x + 7, y + 7, c);
    }

    /** 9x9 lower terrain (down arrow toward trough). */
    static void lower(DrawContext ctx, int x, int y, int c) {
        // Down arrow
        ctx.fill(x + 4, y + 1, x + 5, y + 4, c);
        ctx.fill(x + 2, y + 3, x + 7, y + 4, c);
        ctx.fill(x + 3, y + 4, x + 6, y + 5, c);
        ctx.fill(x + 4, y + 5, x + 5, y + 6, c);
        // Baseline
        ctx.fill(x + 0, y + 7, x + 9, y + 8, c);
    }

    /** 9x9 smooth sine wave icon. */
    static void smooth(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 0, y + 5, x + 1, y + 6, c);
        ctx.fill(x + 1, y + 3, x + 2, y + 5, c);
        ctx.fill(x + 2, y + 2, x + 4, y + 3, c);
        ctx.fill(x + 4, y + 3, x + 5, y + 6, c);
        ctx.fill(x + 5, y + 6, x + 7, y + 7, c);
        ctx.fill(x + 7, y + 4, x + 8, y + 6, c);
        ctx.fill(x + 8, y + 3, x + 9, y + 4, c);
    }

    /** 9x9 flatten plateau icon. */
    static void flatten(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 0, y + 4, x + 9, y + 5, c);
        ctx.fill(x + 2, y + 6, x + 7, y + 7, c);
        ctx.fill(x + 4, y + 1, x + 5, y + 3, c);
        ctx.fill(x + 3, y + 2, x + 6, y + 3, c);
    }

    /** 9x9 connected points / diminishing nodes icon. */
    static void points(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 1, y + 1, x + 4, y + 4, c);
        ctx.fill(x + 5, y + 2, x + 7, y + 4, c);
        ctx.fill(x + 3, y + 5, x + 5, y + 7, c);
        ctx.fill(x + 7, y + 6, x + 8, y + 7, c);
    }

    /** 9x9 eyedropper icon. */
    static void picker(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 6, y + 1, x + 8, y + 3, c);
        ctx.fill(x + 5, y + 2, x + 7, y + 4, c);
        ctx.fill(x + 4, y + 3, x + 5, y + 4, c);
        ctx.fill(x + 3, y + 4, x + 4, y + 5, c);
        ctx.fill(x + 2, y + 5, x + 3, y + 6, c);
        ctx.fill(x + 4, y + 5, x + 5, y + 6, c);
        ctx.fill(x + 1, y + 6, x + 2, y + 8, c);
        ctx.fill(x + 2, y + 7, x + 4, y + 8, c);
        // Pipette tip
        ctx.fill(x + 0, y + 8, x + 1, y + 9, c);
    }

    /** 9x9 circle/sphere icon. */
    static void sphere(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 2, y + 1, x + 7, y + 2, c);
        ctx.fill(x + 2, y + 7, x + 7, y + 8, c);
        ctx.fill(x + 1, y + 2, x + 2, y + 7, c);
        ctx.fill(x + 7, y + 2, x + 8, y + 7, c);
    }

    /** 9x9 smooth/concentric circle icon. */
    static void smoothSphere(DrawContext ctx, int x, int y, int c) {
        sphere(ctx, x, y, c);
        ctx.fill(x + 3, y + 3, x + 6, y + 6, c);
    }

    /** 9x9 wireframe cube icon. */
    static void cube(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 2, y + 1, x + 8, y + 2, c);
        ctx.fill(x + 1, y + 3, x + 7, y + 4, c);
        ctx.fill(x + 1, y + 7, x + 7, y + 8, c);
        ctx.fill(x + 1, y + 3, x + 2, y + 8, c);
        ctx.fill(x + 6, y + 3, x + 7, y + 8, c);
        ctx.fill(x + 7, y + 1, x + 8, y + 6, c);
        ctx.fill(x + 1, y + 2, x + 2, y + 3, c);
        ctx.fill(x + 6, y + 2, x + 7, y + 3, c);
        ctx.fill(x + 7, y + 6, x + 8, y + 7, c);
    }

    /** 9x9 undo arrow icon. */
    static void undo(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 2, y + 2, x + 3, y + 3, c);
        ctx.fill(x + 1, y + 3, x + 2, y + 4, c);
        ctx.fill(x + 2, y + 4, x + 3, y + 5, c);
        ctx.fill(x + 2, y + 3, x + 7, y + 4, c);
        ctx.fill(x + 7, y + 4, x + 8, y + 7, c);
        ctx.fill(x + 4, y + 6, x + 7, y + 7, c);
    }

    /** 9x9 redo arrow icon. */
    static void redo(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 6, y + 2, x + 7, y + 3, c);
        ctx.fill(x + 7, y + 3, x + 8, y + 4, c);
        ctx.fill(x + 6, y + 4, x + 7, y + 5, c);
        ctx.fill(x + 2, y + 3, x + 7, y + 4, c);
        ctx.fill(x + 1, y + 4, x + 2, y + 7, c);
        ctx.fill(x + 2, y + 6, x + 5, y + 7, c);
    }

    /** 9x9 fit-to-screen frame corners icon. */
    static void fit(DrawContext ctx, int x, int y, int c) {
        // Top-left
        ctx.fill(x + 1, y + 1, x + 4, y + 2, c);
        ctx.fill(x + 1, y + 1, x + 2, y + 4, c);
        // Top-right
        ctx.fill(x + 5, y + 1, x + 8, y + 2, c);
        ctx.fill(x + 7, y + 1, x + 8, y + 4, c);
        // Bottom-left
        ctx.fill(x + 1, y + 7, x + 4, y + 8, c);
        ctx.fill(x + 1, y + 5, x + 2, y + 8, c);
        // Bottom-right
        ctx.fill(x + 5, y + 7, x + 8, y + 8, c);
        ctx.fill(x + 7, y + 5, x + 8, y + 8, c);
    }

    /** 9x9 zoom in (+) icon. */
    static void plus(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 4, y + 1, x + 5, y + 8, c);
        ctx.fill(x + 1, y + 4, x + 8, y + 5, c);
    }

    /** 9x9 zoom out (-) icon. */
    static void minus(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 1, y + 4, x + 8, y + 5, c);
    }

    /** 9x9 sidebar split panel toggle icon. */
    static void sidebarToggle(DrawContext ctx, int x, int y, int c, boolean open) {
        ctx.drawBorder(x + 0, y + 1, 9, 7, c);
        ctx.fill(x + 3, y + 2, x + 4, y + 7, c);
        if (open) {
            ctx.fill(x + 1, y + 2, x + 3, y + 7, c);
        }
    }

    /** 7x5 chevron pointing down (for dropdowns & expanded sections). */
    static void chevronDown(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 0, y + 0, x + 1, y + 1, c);
        ctx.fill(x + 4, y + 0, x + 5, y + 1, c);
        ctx.fill(x + 1, y + 1, x + 2, y + 2, c);
        ctx.fill(x + 3, y + 1, x + 4, y + 2, c);
        ctx.fill(x + 2, y + 2, x + 3, y + 3, c);
    }

    /** 5x5 chevron pointing right (for collapsed sections). */
    static void chevronRight(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 1, y + 0, x + 2, y + 1, c);
        ctx.fill(x + 2, y + 1, x + 3, y + 2, c);
        ctx.fill(x + 3, y + 2, x + 4, y + 3, c);
        ctx.fill(x + 2, y + 3, x + 3, y + 4, c);
        ctx.fill(x + 1, y + 4, x + 2, y + 5, c);
    }

    /** 7x7 checkmark icon. */
    static void check(DrawContext ctx, int x, int y, int c) {
        ctx.fill(x + 0, y + 3, x + 1, y + 4, c);
        ctx.fill(x + 1, y + 4, x + 2, y + 5, c);
        ctx.fill(x + 2, y + 5, x + 3, y + 6, c);
        ctx.fill(x + 3, y + 4, x + 4, y + 5, c);
        ctx.fill(x + 4, y + 3, x + 5, y + 4, c);
        ctx.fill(x + 5, y + 2, x + 6, y + 3, c);
        ctx.fill(x + 6, y + 1, x + 7, y + 2, c);
    }
}
