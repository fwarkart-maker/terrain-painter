/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.Composer;
import dev.terrainpainter.core.TerrainMap;
import java.util.Iterator;
import java.util.function.ToIntFunction;

public final class Renderer3D {
    public static final int BACKGROUND = -15196112;
    private final Composer composer;
    private final ToIntFunction<String> colors;
    private final Composer.Column[] cache;
    private final int lod;
    private final int nx;
    private final int ny;
    private final int nz;
    private final Camera cam;
    private final double dx;
    private final double dy;
    private final double dz;
    private int waterHit;

    public Renderer3D(Composer composer, Camera cam, ToIntFunction<String> colors) {
        this.composer = composer;
        this.cam = cam;
        this.colors = colors;
        this.lod = Math.max(1, (int)Math.ceil(1.0 / cam.scale));
        TerrainMap map = composer.map;
        this.nx = (map.width + this.lod - 1) / this.lod;
        this.nz = (map.length + this.lod - 1) / this.lod;
        this.cache = new Composer.Column[this.nx * this.nz];
        int top = map.settings.seaLevel;
        for (int z = 0; z < map.length; z += this.lod) {
            for (int x = 0; x < map.width; x += this.lod) {
                top = Math.max(top, map.height(x, z));
            }
        }
        for (long id : map.voxels.allSections().keySet()) {
            top = Math.max(top, -64 + (int)(id % 24L) * 16 + 15);
        }
        for (Composer.Placed p : composer.placed) {
            top = Math.max(top, p.baseY() + p.structure().sizeY);
        }
        this.ny = Math.min(384, top - -64 + 1) / this.lod + 1;
        double cp = Math.cos(cam.pitch);
        this.dx = Renderer3D.nonZero(cp * Math.sin(cam.yaw));
        this.dy = Renderer3D.nonZero(-Math.sin(cam.pitch));
        this.dz = Renderer3D.nonZero(cp * Math.cos(cam.yaw));
    }

    private static double nonZero(double v) {
        return Math.abs(v) < 1.0E-9 ? 1.0E-9 : v;
    }

    public void render(int[] out, int width, int height) {
        this.render(out, width, height, 0, height);
    }

    public void render(int[] out, int width, int height, int from, int to) {
        for (int py = from; py < Math.min(to, height); ++py) {
            for (int px = 0; px < width; ++px) {
                out[py * width + px] = this.colorAt((double)px + 0.5 - (double)width / 2.0, (double)py + 0.5 - (double)height / 2.0);
            }
        }
    }

    private double[] origin(double sx, double sy) {
        double right = sx / this.cam.scale;
        double up = -sy / this.cam.scale;
        double sp = Math.sin(this.cam.pitch);
        return new double[]{this.cam.x - Math.cos(this.cam.yaw) * right + sp * Math.sin(this.cam.yaw) * up, this.cam.y + Math.cos(this.cam.pitch) * up, this.cam.z + Math.sin(this.cam.yaw) * right + sp * Math.cos(this.cam.yaw) * up};
    }

    public Hit pick(double sx, double sy) {
        int[] face = new int[1];
        return this.trace(this.origin(sx, sy), face);
    }

    public Hit pointAt(double sx, double sy, double t) {
        double[] o = this.origin(sx, sy);
        return new Hit((int)Math.floor(o[0] + this.dx * t), (int)Math.floor(o[1] + this.dy * t), (int)Math.floor(o[2] + this.dz * t), t);
    }

    public double[] project(double x, double y, double z) {
        double rx = x - this.cam.x;
        double ry = y - this.cam.y;
        double rz = z - this.cam.z;
        double right = -Math.cos(this.cam.yaw) * rx + Math.sin(this.cam.yaw) * rz;
        double sp = Math.sin(this.cam.pitch);
        double up = sp * Math.sin(this.cam.yaw) * rx + Math.cos(this.cam.pitch) * ry + sp * Math.cos(this.cam.yaw) * rz;
        return new double[]{right * this.cam.scale, -up * this.cam.scale};
    }

    private Composer.Column column(int cx, int cz) {
        int i = cz * this.nx + cx;
        if (this.cache[i] == null) {
            this.cache[i] = this.composer.column(Math.min(this.composer.map.width - 1, cx * this.lod + this.lod / 2), Math.min(this.composer.map.length - 1, cz * this.lod + this.lod / 2));
        }
        return this.cache[i];
    }

    private int colorAt(double sx, double sy) {
        int rgb;
        int cz;
        int[] face = new int[1];
        this.waterHit = 0;
        Hit hit = this.trace(this.origin(sx, sy), face);
        if (hit == null) {
            return this.waterHit > 0 ? -13806183 : -15196112;
        }
        int cx = Math.min(this.nx - 1, hit.x() / this.lod);
        int code = this.composer.at(this.column(cx, cz = Math.min(this.nz - 1, hit.z() / this.lod)), hit.y());
        String id = this.composer.id(code, hit.y());
        int n = rgb = id == null ? 0x808080 : this.colors.applyAsInt(id);
        double light = face[0] == 1 ? 1.0 : (face[0] == 0 ? 0.72 : 0.56);
        int r = (int)Math.min(255.0, (double)(rgb >> 16 & 0xFF) * (light *= 0.85 + Math.max(0.0, Math.min(0.3, (double)(hit.y() - 40) * 0.003))));
        int g = (int)Math.min(255.0, (double)(rgb >> 8 & 0xFF) * light);
        int b = (int)Math.min(255.0, (double)(rgb & 0xFF) * light);
        if (this.waterHit > 0) {
            r = (r + 126) / 3;
            g = (g + 236) / 3;
            b = (b + 456) / 3;
        }
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private Hit trace(double[] o, int[] face) {
        double ox = o[0] / (double)this.lod;
        double oy = (o[1] - -64.0) / (double)this.lod;
        double oz = o[2] / (double)this.lod;
        double[] start = new double[]{ox, oy, oz};
        double[] dir = new double[]{this.dx, this.dy, this.dz};
        int[] size = new int[]{this.nx, this.ny, this.nz};
        double enter = -1.0E18;
        double exit = 1.0E18;
        int axis = 1;
        for (int a = 0; a < 3; ++a) {
            double t0 = -start[a] / dir[a];
            double t1 = ((double)size[a] - start[a]) / dir[a];
            if (Math.min(t0, t1) > enter) {
                enter = Math.min(t0, t1);
                axis = a;
            }
            exit = Math.min(exit, Math.max(t0, t1));
        }
        if (enter >= exit) {
            return null;
        }
        double t = enter + 1.0E-6;
        int[] cell = new int[3];
        int[] step = new int[3];
        double[] next = new double[3];
        for (int a = 0; a < 3; ++a) {
            cell[a] = Math.max(0, Math.min(size[a] - 1, (int)Math.floor(start[a] + dir[a] * t)));
            step[a] = dir[a] > 0.0 ? 1 : -1;
            next[a] = ((double)(cell[a] + (step[a] > 0 ? 1 : 0)) - start[a]) / dir[a];
        }
        while (cell[0] >= 0 && cell[0] < this.nx && cell[1] >= 0 && cell[1] < this.ny && cell[2] >= 0 && cell[2] < this.nz) {
            Composer.Column c = this.column(cell[0], cell[2]);
            int y = -64 + cell[1] * this.lod;
            if (y <= c.top) {
                int code;
                if (c.voxels == null && c.placed == null) {
                    code = y <= c.ground.surface() ? 4 : (y <= this.composer.map.settings.seaLevel ? 2 : 0);
                } else {
                    code = this.composer.at(c, y);
                    if ((code & 0xF0000000) == 0x50000000 && this.composer.id(code, y) == null) {
                        code = 0;
                    }
                }
                if (code == 2) {
                    ++this.waterHit;
                } else if (code != 0) {
                    face[0] = axis;
                    int top = y;
                    for (int up = Math.min(c.top, y + this.lod - 1); up > y; --up) {
                        int above = this.composer.at(c, up);
                        if (above == 2 || this.composer.id(above, up) == null) continue;
                        top = up;
                        break;
                    }
                    return new Hit(c.x, top, c.z, t * (double)this.lod);
                }
            }
            axis = next[0] < next[1] ? (next[0] < next[2] ? 0 : 2) : (next[1] < next[2] ? 1 : 2);
            t = next[axis];
            int n = axis;
            cell[n] = cell[n] + step[axis];
            int n2 = axis;
            next[n2] = next[n2] + Math.abs(1.0 / dir[axis]);
        }
        return null;
    }

    public static final class Camera {
        public double yaw = 2.670353755551324;
        public double pitch = 0.75;
        public double scale = 2.0;
        public double x;
        public double y = 64.0;
        public double z;
    }

    public record Hit(int x, int y, int z, double t) {
    }
}

