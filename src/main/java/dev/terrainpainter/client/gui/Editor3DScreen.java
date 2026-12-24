package dev.terrainpainter.client.gui;

import dev.terrainpainter.client.EditorSession;
import dev.terrainpainter.core.BrushSettings;
import dev.terrainpainter.core.Composer;
import dev.terrainpainter.core.Renderer3D;
import dev.terrainpainter.core.VolumeStroke;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;

final class Editor3DScreen
extends BaseScreen {
    private final EditorScreen editor2D;
    private final CreateWorldScreen createWorld;
    private final EditorSession session = EditorSession.get();
    private final MapViewport viewport = new MapViewport("view_3d");
    private final SidebarPanel sidebar;
    private final EditorChrome chrome;

    private Drag drag = Drag.BRUSH;
    private Renderer3D renderer;
    private VolumeStroke stroke;
    private double depth;
    private boolean moving;
    private boolean dirty = true;
    private int[] pixels;
    private int sharpRow;

    Editor3DScreen(EditorScreen editor2D, CreateWorldScreen createWorld) {
        super(editor2D, "3D Editor");
        this.editor2D = editor2D;
        this.createWorld = createWorld;
        this.sidebar = new SidebarPanel(this.session.collapsedSections, this::rebuildSidebar);
        this.chrome = new EditorChrome(this.session, true, new EditorChrome.Callbacks() {
            @Override
            public void onSwitchView(boolean to3D) {
                if (!to3D) {
                    Editor3DScreen.this.close();
                }
            }

            @Override
            public void onOpenFileMenu(DropdownMenu menu) {
                Editor3DScreen.this.populateFileMenu(menu);
            }

            @Override
            public void onOpenMapMenu(DropdownMenu menu) {
                Editor3DScreen.this.populateMapMenu(menu);
            }

            @Override
            public void onOpenToolMenu(DropdownMenu menu) {
                Editor3DScreen.this.populateToolMenu(menu);
            }

            @Override
            public void onUndo() {
                Editor3DScreen.this.undo();
            }

            @Override
            public void onRedo() {
                Editor3DScreen.this.redo();
            }

            @Override
            public void onFit() {
                Editor3DScreen.this.fitCamera();
                Editor3DScreen.this.dirty = true;
            }

            @Override
            public void onZoomIn() {
                Editor3DScreen.this.zoom(1.4);
            }

            @Override
            public void onZoomOut() {
                Editor3DScreen.this.zoom(0.7);
            }

            @Override
            public void onLayoutChanged() {
                Editor3DScreen.this.rebuildLayout();
            }

            @Override
            public String activeToolLabel() {
                return Editor3DScreen.this.session.brush.shape3d.label;
            }

            @Override
            public void drawActiveToolIcon(DrawContext ctx, int x, int y, int color) {
                Icons.forShape3D(ctx, Editor3DScreen.this.session.brush.shape3d, x, y, color);
            }
        });
    }

    @Override
    protected void init() {
        this.rebuildLayout();
        if (this.session.cameraNeedsFit) {
            this.fitCamera();
        }
        this.dirty = true;
    }

    private void rebuildLayout() {
        this.chrome.layout(this.textRenderer, this.width, this.height);
        this.sidebar.setBounds(0, this.chrome.viewportY(), this.chrome.sidebarWidth(), this.chrome.viewportHeight());
        this.rebuildSidebar();
        this.viewport.resize(this.chrome.viewportWidth(), this.chrome.viewportHeight());
        this.dirty = true;
    }

    private void rebuildSidebar() {
        BrushSettings b = this.session.brush;
        boolean points = b.shape3d == VolumeStroke.Shape.POINTS;
        this.sidebar.clear();

        if (this.sidebar.section("tools3d", "3D BRUSHES")) {
            List<SidebarPanel.ToolTile> tiles = new ArrayList<>();
            for (VolumeStroke.Shape shape : VolumeStroke.Shape.values()) {
                tiles.add(new SidebarPanel.ToolTile(
                        shape.label,
                        (ctx, x, y, color) -> Icons.forShape3D(ctx, shape, x, y, color),
                        shape == b.shape3d,
                        () -> {
                            b.shape3d = shape;
                            this.rebuildLayout();
                        }));
            }
            this.sidebar.toolGrid(tiles, 24);
        }

        if (this.sidebar.section("brush3d", "SCULPT")) {
            this.sidebar.segmented(new String[]{"Add", "Remove"}, b.removing ? 1 : 0, b.removing, idx -> {
                b.removing = idx == 1;
                this.rebuildSidebar();
            });
            this.sidebar.slider("Radius", 1, 32, b.radius3d, v -> b.radius3d = v);
            if (points) {
                this.sidebar.slider("Min size", 1, 16, b.pointsMin, v -> b.pointsMin = v);
                this.sidebar.slider("Shrink", 10, 80, b.pointsShrink, "%", v -> b.pointsShrink = v);
            }
        }

        if (!b.removing && this.sidebar.section("material3d", "MATERIAL")) {
            this.sidebar.swatchButton(shortName(b.block), BlockColors.rgb(b.block), () ->
                    this.client.setScreen(new BlockPickerScreen(this, id -> b.block = id)));
        }

        if (this.sidebar.section("camera3d", "CAMERA")) {
            this.sidebar.segmented(new String[]{"Brush", "Rotate", "Pan"}, this.drag.ordinal(), idx -> {
                this.drag = Drag.values()[idx];
                this.rebuildSidebar();
            });
        }

        this.sidebar.footer("Back to 2D", false, this::close);
        this.sidebar.finishLayout();
    }

    private void populateToolMenu(DropdownMenu menu) {
        VolumeStroke.Shape active = this.session.brush.shape3d;
        for (VolumeStroke.Shape shape : VolumeStroke.Shape.values()) {
            menu.add(DropdownMenu.Item.action(
                    shape.label,
                    (ctx, x, y, color) -> Icons.forShape3D(ctx, shape, x, y, color),
                    shape == active,
                    () -> {
                        this.session.brush.shape3d = shape;
                        this.rebuildLayout();
                    }));
        }
        menu.add(DropdownMenu.Item.divider())
            .add(DropdownMenu.Item.action(this.session.brush.removing ? "Switch to Add Mode" : "Switch to Remove Mode", () -> {
                this.session.brush.removing = !this.session.brush.removing;
                this.rebuildSidebar();
            }));
    }

    private void populateFileMenu(DropdownMenu menu) {
        menu.add(DropdownMenu.Item.action("Projects...", () -> this.client.setScreen(new ProjectsScreen(this))))
            .add(DropdownMenu.Item.divider())
            .add(DropdownMenu.Item.action("Save Autosave", () -> {
                this.finishStroke();
                this.session.autosave();
                this.session.message = "Autosaved";
            }))
            .add(DropdownMenu.Item.action("Use for World", () -> {
                this.finishStroke();
                this.editor2D.useForWorld();
            }))
            .add(DropdownMenu.Item.divider())
            .add(DropdownMenu.Item.action("Back to World Setup", () -> {
                this.finishStroke();
                this.session.autosave();
                this.client.setScreen(this.createWorld);
            }));
    }

    private void populateMapMenu(DropdownMenu menu) {
        menu.add(DropdownMenu.Item.action("Map Settings...", () -> this.client.setScreen(new SettingsScreen(this))))
            .add(DropdownMenu.Item.divider())
            .add(DropdownMenu.Item.action("Fit Map to Screen", () -> {
                this.fitCamera();
                this.dirty = true;
            }))
            .add(DropdownMenu.Item.action("Reset Camera Angle", () -> {
                this.session.camera.yaw = 0.7;
                this.session.camera.pitch = 0.65;
                this.fitCamera();
                this.dirty = true;
            }));
    }

    private void undo() {
        this.finishStroke();
        if (this.session.history.undo(this.session.map)) {
            this.dirty = true;
        }
    }

    private void redo() {
        this.finishStroke();
        if (this.session.history.redo(this.session.map)) {
            this.dirty = true;
        }
    }

    private void fitCamera() {
        Renderer3D.Camera c = this.session.camera;
        c.x = (double)this.session.map.width / 2.0;
        c.z = (double)this.session.map.length / 2.0;
        c.y = this.session.map.settings.baseHeight;
        c.scale = Math.max(0.15, Math.min(8.0, (double)this.chrome.viewportWidth() / ((double)this.session.map.width * 1.4)));
        this.session.cameraNeedsFit = false;
    }

    private void zoom(double factor) {
        this.session.camera.scale = Math.max(0.15, Math.min(12.0, this.session.camera.scale * factor));
        this.dirty = true;
    }

    private void redraw() {
        Composer composer = new Composer(this.session.map);
        this.renderer = new Renderer3D(composer, this.session.camera, BlockColors::rgb);
        int w = this.viewport.width;
        int h = this.viewport.height;
        int sw = (w + 1) / 2;
        int sh = (h + 1) / 2;
        int[] small = new int[sw * sh];
        this.session.camera.scale /= 2.0;
        new Renderer3D(composer, this.session.camera, BlockColors::rgb).render(small, sw, sh);
        this.session.camera.scale *= 2.0;
        this.pixels = new int[w * h];
        for (int y = 0; y < h; ++y) {
            for (int x = 0; x < w; ++x) {
                this.pixels[y * w + x] = small[y / 2 * sw + x / 2];
            }
        }
        this.viewport.upload(this.pixels);
        this.sharpRow = 0;
        this.dirty = false;
    }

    private void refine() {
        if (this.moving || this.renderer == null || this.sharpRow >= this.viewport.height) {
            return;
        }
        this.renderer.render(this.pixels, this.viewport.width, this.viewport.height, this.sharpRow, this.sharpRow + 24);
        this.sharpRow += 24;
        this.viewport.upload(this.pixels);
    }

    private double offsetX(double mouseX) {
        return mouseX - this.chrome.viewportX() - (double)this.viewport.width / 2.0;
    }

    private double offsetY(double mouseY) {
        return mouseY - this.chrome.viewportY() - (double)this.viewport.height / 2.0;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int vx = this.chrome.viewportX();
        int vy = this.chrome.viewportY();

        context.fill(0, 0, this.width, this.height, Theme.BG_VIEWPORT);

        if (this.dirty) {
            this.redraw();
        } else {
            this.refine();
        }

        context.enableScissor(vx, vy, this.width, this.height);
        this.viewport.draw(context, vx, vy);
        if (this.drag == Drag.BRUSH && !this.chrome.overUi(mouseX, mouseY) && !this.chrome.isResizingSidebar() && this.renderer != null) {
            this.drawBrush(context, mouseX, mouseY);
        }
        context.disableScissor();

        if (!this.session.sidebarCollapsed) {
            this.sidebar.render(context, this.textRenderer, this.chrome.hasOpenMenu() ? -1 : mouseX, this.chrome.hasOpenMenu() ? -1 : mouseY);
        }

        String status = "3D  " + this.drag + "   scale " + String.format("%.2f", this.session.camera.scale)
                + "   sections " + this.session.map.voxels.sectionCount() + "/6000";
        String badge = this.session.brush.removing ? "REMOVE MODE" : null;
        this.chrome.renderOverlay(context, this.textRenderer, mouseX, mouseY, status, badge, Theme.DANGER, this.session.message);

        if (!this.chrome.hasOpenMenu() && !this.chrome.isResizingSidebar()) {
            String tip = this.chrome.tooltipAt(mouseX, mouseY);
            if (tip == null && !this.session.sidebarCollapsed) {
                tip = this.sidebar.tooltipAt(mouseX, mouseY);
            }
            if (tip != null) {
                Theme.tooltip(context, this.textRenderer, tip, mouseX, mouseY, this.width, this.height);
            }
        }
    }

    private void drawBrush(DrawContext context, int mouseX, int mouseY) {
        Renderer3D.Hit hit = this.stroke != null
                ? this.renderer.pointAt(this.offsetX(mouseX), this.offsetY(mouseY), this.depth)
                : this.renderer.pick(this.offsetX(mouseX), this.offsetY(mouseY));
        if (hit == null) {
            return;
        }
        int vx = this.chrome.viewportX();
        int vy = this.chrome.viewportY();
        double r = (double)this.session.brush.radius3d + 0.5;
        boolean cube = this.session.brush.shape3d == VolumeStroke.Shape.CUBE;
        int color = this.session.brush.removing ? Theme.DANGER : 0xCCFFFFFF;
        for (int i = 0; i < 96; ++i) {
            double t = (double)i / 96.0;
            for (int k = 0; k < (cube ? 12 : 3); ++k) {
                double a;
                double b;
                double c;
                if (cube) {
                    a = (t * 2.0 - 1.0) * r;
                    b = (k & 1) == 0 ? -r : r;
                    c = (k & 2) == 0 ? -r : r;
                } else {
                    a = Math.cos(t * Math.PI * 2.0) * r;
                    b = Math.sin(t * Math.PI * 2.0) * r;
                    c = 0.0;
                }
                int axis = cube ? k / 4 : k;
                double[] v = axis == 0 ? new double[]{a, b, c} : (axis == 1 ? new double[]{c, a, b} : new double[]{b, c, a});
                double[] p = this.renderer.project((double)hit.x() + 0.5 + v[0], (double)hit.y() + 0.5 + v[1], (double)hit.z() + 0.5 + v[2]);
                int sx = (int)Math.round(vx + (double)this.viewport.width / 2.0 + p[0]);
                int sy = (int)Math.round(vy + (double)this.viewport.height / 2.0 + p[1]);
                context.fill(sx, sy, sx + 1, sy + 1, color);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.chrome.mouseClicked(this.textRenderer, mouseX, mouseY, button)) {
            return true;
        }
        if (!this.session.sidebarCollapsed && this.sidebar.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (mouseX < this.chrome.viewportX() || mouseY < this.chrome.viewportY()) {
            return true;
        }
        this.finishStroke();
        this.moving = true;
        if (this.drag == Drag.BRUSH && button == 0) {
            if (this.dirty || this.renderer == null) {
                this.redraw();
            }
            Renderer3D.Hit hit = this.renderer.pick(this.offsetX(mouseX), this.offsetY(mouseY));
            if (hit != null) {
                this.depth = hit.t();
                this.stroke = new VolumeStroke(this.session.map, this.session.brush);
                this.stroke.moveTo(hit.x(), hit.y(), hit.z());
                this.dirty = true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.chrome.mouseDragged(mouseX)) {
            return true;
        }
        if (this.sidebar.mouseDragged(mouseX, mouseY, deltaY)) {
            return true;
        }
        if (!this.moving) {
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }
        Renderer3D.Camera c = this.session.camera;
        if (this.stroke != null) {
            Renderer3D.Hit at = this.renderer.pointAt(
                    this.offsetX(Math.max(this.chrome.viewportX(), mouseX)),
                    this.offsetY(Math.max(this.chrome.viewportY(), mouseY)),
                    this.depth);
            this.stroke.moveTo(at.x(), at.y(), at.z());
        } else if (this.drag == Drag.ROTATE || button == 1) {
            c.yaw -= deltaX * 0.012;
            c.pitch = Math.max(0.15, Math.min(1.5, c.pitch + deltaY * 0.012));
        } else if (this.drag == Drag.PAN || button == 2) {
            double side = deltaX / c.scale;
            double forward = deltaY / (c.scale * Math.sin(c.pitch));
            c.x += Math.cos(c.yaw) * side + Math.sin(c.yaw) * forward;
            c.z += -Math.sin(c.yaw) * side + Math.cos(c.yaw) * forward;
        } else {
            return true;
        }
        this.dirty = true;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean handled = this.chrome.mouseReleased();
        handled |= this.sidebar.mouseReleased();
        if (this.moving) {
            this.moving = false;
            this.finishStroke();
            this.dirty = true;
            handled = true;
        }
        return handled || super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical == 0.0 || this.chrome.hasOpenMenu()) {
            return true;
        }
        if (!this.session.sidebarCollapsed && this.sidebar.mouseScrolled(mouseX, mouseY, vertical)) {
            return true;
        }
        if (mouseX < this.chrome.viewportX() || mouseY < this.chrome.viewportY()) {
            return true;
        }
        this.zoom(vertical > 0.0 ? 1.25 : 0.8);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 && this.chrome.hasOpenMenu()) {
            this.chrome.closeMenu();
            return true;
        }
        if (Editor3DScreen.hasControlDown() && keyCode == 90) {
            this.undo();
            return true;
        }
        if (Editor3DScreen.hasControlDown() && keyCode == 89) {
            this.redo();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void finishStroke() {
        if (this.stroke != null) {
            this.session.history.push(this.stroke.finish());
            this.stroke = null;
        }
    }

    @Override
    public void removed() {
        this.finishStroke();
        this.moving = false;
        this.viewport.close();
    }

    @Override
    public void close() {
        this.finishStroke();
        this.session.autosave();
        this.session.previewDirty = true;
        super.close();
    }

    private static enum Drag {
        BRUSH,
        ROTATE,
        PAN;
    }
}
