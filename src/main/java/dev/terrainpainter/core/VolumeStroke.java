/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.BrushSettings;
import dev.terrainpainter.core.Edit;
import dev.terrainpainter.core.TerrainMap;
import java.util.HashMap;
import java.util.Map;

public final class VolumeStroke {
    private final TerrainMap map;
    private final BrushSettings brush;
    private final Map<Long, short[]> before = new HashMap<Long, short[]>();
    private final int tapsBefore;
    private boolean started;
    private int lastX;
    private int lastY;
    private int lastZ;
    private int lastRadius;

    public VolumeStroke(TerrainMap map, BrushSettings brush) {
        this.map = map;
        this.brush = brush;
        this.tapsBefore = map.taps.size();
    }

    public void moveTo(int x, int y, int z) {
        if (this.started) {
            double spacing;
            double moved = Math.sqrt(VolumeStroke.sq(x - this.lastX) + VolumeStroke.sq(y - this.lastY) + VolumeStroke.sq(z - this.lastZ));
            double d = spacing = this.brush.shape3d == Shape.POINTS ? (double)Math.max(1, this.lastRadius) : Math.max(1.0, (double)this.lastRadius / 3.0);
            if (moved < spacing) {
                return;
            }
            if (this.brush.shape3d != Shape.POINTS) {
                int steps = (int)Math.ceil(moved / spacing);
                for (int i = 1; i < steps; ++i) {
                    float t = (float)i / (float)steps;
                    this.apply(Math.round((float)this.lastX + (float)(x - this.lastX) * t), Math.round((float)this.lastY + (float)(y - this.lastY) * t), Math.round((float)this.lastZ + (float)(z - this.lastZ) * t), this.brush.radius3d);
                }
            }
        }
        int radius = this.brush.shape3d == Shape.POINTS ? this.map.tap(x, y, z, this.brush.radius3d, this.brush) : this.brush.radius3d;
        this.apply(x, y, z, radius);
        this.started = true;
        this.lastX = x;
        this.lastY = y;
        this.lastZ = z;
        this.lastRadius = radius;
    }

    private static double sq(double v) {
        return v * v;
    }

    private void apply(int cx, int cy, int cz, int r) {
        double limit = ((double)r + 0.5) * ((double)r + 0.5);
        for (int y = cy - r; y <= cy + r; ++y) {
            for (int z = cz - r; z <= cz + r; ++z) {
                for (int x = cx - r; x <= cx + r; ++x) {
                    if (this.brush.shape3d != Shape.CUBE && VolumeStroke.sq(x - cx) + VolumeStroke.sq(y - cy) + VolumeStroke.sq(z - cz) > limit) continue;
                    this.set(x, y, z, !this.brush.removing);
                }
            }
        }
        if (this.brush.shape3d == Shape.SMOOTH) {
            this.smooth(cx, cy, cz, r + 1);
        }
    }

    public static boolean solid(TerrainMap map, int x, int y, int z) {
        if (!map.contains(x, z)) {
            return false;
        }
        int v = map.voxels.get(x, y, z);
        return v != 0 ? v != 1 : y <= map.height(x, z);
    }

    private void smooth(int cx, int cy, int cz, int r) {
        int x;
        int z;
        int y;
        int n = 2 * r + 3;
        boolean[] old = new boolean[n * n * n];
        for (y = 0; y < n; ++y) {
            for (z = 0; z < n; ++z) {
                for (x = 0; x < n; ++x) {
                    old[(y * n + z) * n + x] = VolumeStroke.solid(this.map, cx - r - 1 + x, cy - r - 1 + y, cz - r - 1 + z);
                }
            }
        }
        for (y = 1; y < n - 1; ++y) {
            for (z = 1; z < n - 1; ++z) {
                for (x = 1; x < n - 1; ++x) {
                    boolean result;
                    int count = 0;
                    for (int dy = -1; dy <= 1; ++dy) {
                        for (int dz = -1; dz <= 1; ++dz) {
                            for (int dx = -1; dx <= 1; ++dx) {
                                if (!old[((y + dy) * n + z + dz) * n + x + dx]) continue;
                                ++count;
                            }
                        }
                    }
                    boolean bl = result = count >= 14;
                    if (result == old[(y * n + z) * n + x]) continue;
                    this.set(cx - r - 1 + x, cy - r - 1 + y, cz - r - 1 + z, result);
                }
            }
        }
    }

    private void set(int x, int y, int z, boolean fill) {
        boolean ground;
        if (!this.map.contains(x, z) || y <= -64 || y >= 320) {
            return;
        }
        boolean bl = ground = y <= this.map.height(x, z);
        if (fill) {
            if (VolumeStroke.solid(this.map, x, y, z)) {
                return;
            }
            this.map.voxels.set(x, y, z, ground ? 0 : 2 + this.map.paletteIndex(this.brush.block), this.before);
        } else if (VolumeStroke.solid(this.map, x, y, z)) {
            this.map.voxels.set(x, y, z, ground ? 1 : 0, this.before);
        }
    }

    public Edit finish() {
        HashMap<Long, short[]> after = new HashMap<Long, short[]>();
        this.before.keySet().forEach(id -> after.put((Long)id, (short[])this.map.voxels.section((long)id).clone()));
        return Edit.of(new Edit.Extras(this.before, after, null, null, Edit.added(this.map.taps, this.tapsBefore)));
    }

    public static enum Shape {
        SPHERE("Sphere"),
        CUBE("Cube"),
        SMOOTH("Smooth sphere"),
        POINTS("Points");

        public final String label;

        private Shape(String label) {
            this.label = label;
        }

        public Shape next() {
            return Shape.values()[(this.ordinal() + 1) % Shape.values().length];
        }
    }
}

