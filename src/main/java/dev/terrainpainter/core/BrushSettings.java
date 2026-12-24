/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.BrushShape;
import dev.terrainpainter.core.Placement;
import dev.terrainpainter.core.Tool;
import dev.terrainpainter.core.VolumeStroke;
import java.util.LinkedHashSet;
import java.util.Set;

public final class BrushSettings {
    public static final int MAX_RADIUS = 64;
    public Tool tool = Tool.PAINT;
    public BrushShape shape = BrushShape.CIRCLE;
    public int radius = 6;
    public int intensity = 100;
    public int patchSize = 1;
    public String block = "minecraft:sand";
    public static final int MAX_ANCHOR_DEPTH = 64;
    public static final int MAX_SPACING = 32;
    public boolean anchored = true;
    public int anchorDepth = 4;
    public boolean spaced;
    private int minSpacing = 3;
    private int maxSpacing = 6;
    public int autoHeight;
    public int autoStep = 2;
    public int pointsMin = 1;
    public int pointsShrink = 35;
    public static final int MAX_STRUCTURE_DISTANCE = 128;
    public boolean structureMode;
    public boolean erase;
    public int density = 100;
    public boolean rotate = true;
    public boolean mirror;
    public boolean clipping;
    public int clipDepth = 1;
    public Placement.Align align = Placement.Align.LOWEST;
    public int sink;
    public final Set<String> enabled = new LinkedHashSet<String>();
    private int minDistance = 12;
    private int maxDistance = 24;
    public VolumeStroke.Shape shape3d = VolumeStroke.Shape.SPHERE;
    public boolean removing;
    public int radius3d = 5;

    public int minSpacing() {
        return this.minSpacing;
    }

    public int maxSpacing() {
        return this.maxSpacing;
    }

    public void setMinSpacing(int value) {
        this.minSpacing = Math.max(1, Math.min(32, value));
        this.maxSpacing = Math.max(this.maxSpacing, this.minSpacing);
    }

    public void setMaxSpacing(int value) {
        this.maxSpacing = Math.max(1, Math.min(32, value));
        this.minSpacing = Math.min(this.minSpacing, this.maxSpacing);
    }

    public int minDistance() {
        return this.minDistance;
    }

    public int maxDistance() {
        return this.maxDistance;
    }

    public void setMinDistance(int value) {
        this.minDistance = Math.max(1, Math.min(128, value));
        this.maxDistance = Math.max(this.maxDistance, this.minDistance);
    }

    public void setMaxDistance(int value) {
        this.maxDistance = Math.max(1, Math.min(128, value));
        this.minDistance = Math.min(this.minDistance, this.maxDistance);
    }
}

