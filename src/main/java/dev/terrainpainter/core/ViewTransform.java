/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.TerrainMap;

public final class ViewTransform {
    public static final double MIN_ZOOM = 0.0625;
    public static final double MAX_ZOOM = 16.0;
    private double centerX;
    private double centerZ;
    private double zoom = 1.0;

    public double zoom() {
        return this.zoom;
    }

    public void fit(TerrainMap map, int viewWidth, int viewHeight) {
        this.centerX = (double)map.width / 2.0;
        this.centerZ = (double)map.length / 2.0;
        this.zoom = ViewTransform.clamp(Math.min((double)viewWidth / (double)map.width, (double)viewHeight / (double)map.length));
    }

    public void zoomBy(double factor) {
        this.zoom = ViewTransform.clamp(this.zoom * factor);
    }

    public void pan(double screenDx, double screenDy, TerrainMap map) {
        this.centerX = Math.max(0.0, Math.min((double)map.width, this.centerX - screenDx / this.zoom));
        this.centerZ = Math.max(0.0, Math.min((double)map.length, this.centerZ - screenDy / this.zoom));
    }

    public int cellX(double offsetX, int viewWidth) {
        return (int)Math.floor(this.centerX + (offsetX - (double)viewWidth / 2.0) / this.zoom);
    }

    public int cellZ(double offsetY, int viewHeight) {
        return (int)Math.floor(this.centerZ + (offsetY - (double)viewHeight / 2.0) / this.zoom);
    }

    public double screenX(double cell, int viewWidth) {
        return (cell - this.centerX) * this.zoom + (double)viewWidth / 2.0;
    }

    public double screenY(double cell, int viewHeight) {
        return (cell - this.centerZ) * this.zoom + (double)viewHeight / 2.0;
    }

    private static double clamp(double z) {
        return Math.max(0.0625, Math.min(16.0, z));
    }
}

