/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

public enum Tool {
    PAINT("Paint"),
    SCATTER("Scatter"),
    RAISE("Raise"),
    LOWER("Lower"),
    SMOOTH("Smooth"),
    FLATTEN("Flatten"),
    POINTS("Points"),
    PICK("Pick");

    public final String label;

    private Tool(String label) {
        this.label = label;
    }

    public Tool next() {
        return Tool.values()[(this.ordinal() + 1) % Tool.values().length];
    }
}

