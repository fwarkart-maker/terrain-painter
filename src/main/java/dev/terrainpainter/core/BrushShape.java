/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

public enum BrushShape {
    CIRCLE("Circle"),
    SOFT("Soft circle"),
    SQUARE("Square");

    public final String label;

    private BrushShape(String label) {
        this.label = label;
    }

    public BrushShape next() {
        return BrushShape.values()[(this.ordinal() + 1) % BrushShape.values().length];
    }

    public double weight(int dx, int dz, int radius) {
        if (this == SQUARE) {
            return Math.abs(dx) <= radius && Math.abs(dz) <= radius ? 1.0 : 0.0;
        }
        double distanceSq = (double)dx * (double)dx + (double)dz * (double)dz;
        double limit = (double)radius + 0.5;
        if (distanceSq > limit * limit) {
            return 0.0;
        }
        if (this == CIRCLE) {
            return 1.0;
        }
        double edge = (double)radius + 1.0;
        return Math.max(0.05, 1.0 - distanceSq / (edge * edge));
    }
}

