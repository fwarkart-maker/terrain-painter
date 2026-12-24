package dev.terrainpainter.client.gui;

import dev.terrainpainter.TerrainPainterMod;
import dev.terrainpainter.client.EditorSession;
import dev.terrainpainter.client.StructureLibrary;
import dev.terrainpainter.core.BrushSettings;
import dev.terrainpainter.core.BrushShape;
import dev.terrainpainter.core.Stroke;
import dev.terrainpainter.core.Tool;
import java.io.IOException;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;

public final class EditorScreen
extends BaseScreen {
    private static final int[] PATCH_SIZES = new int[]{1, 2, 4, 8};
    private final CreateWorldScreen createWorld;
    private final EditorSession session = EditorSession.get();
    private final MapViewport viewport = new MapViewport("map_preview");
    private final SidebarPanel sidebar;
    private final EditorChrome chrome;

    private Stroke stroke;
    private boolean panning;
    private int cursorX = -1;
    private int cursorZ = -1;

    public EditorScreen(CreateWorldScreen parent) {
        super((Screen)parent, "Terrain Painter");
        this.createWorld = parent;
        this.sidebar = new SidebarPanel(this.session.collapsedSections, this::rebuildSidebar);
        this.chrome = new EditorChrome(this.session, false, new EditorChrome.Callbacks() {
            @Override
            public void onSwitchView(boolean to3D) {
                if (to3D) {
                    EditorScreen.this.open3DView();
                }
            }

            @Override
            public void onOpenFileMenu(DropdownMenu menu) {
                EditorScreen.this.populateFileMenu(menu);
            }

            @Override
            public void onOpenMapMenu(DropdownMenu menu) {
                EditorScreen.this.populateMapMenu(menu);
            }

            @Override
            public void onOpenToolMenu(DropdownMenu menu) {
                EditorChrome.add2DToolItems(menu, EditorScreen.this.session.brush.tool, tool -> {
                    EditorScreen.this.session.brush.tool = tool;
                    EditorScreen.this.rebuildLayout();
                });
            }

            @Override
            public void onUndo() {
                EditorScreen.this.undo();
            }

            @Override
            public void onRedo() {
                EditorScreen.this.redo();
            }

            @Override
            public void onFit() {
                EditorScreen.this.fitMap();
            }

            @Override
            public void onZoomIn() {
                EditorScreen.this.zoom(1.5);
            }

            @Override
            public void onZoomOut() {
                EditorScreen.this.zoom(0.6667);
            }

            @Override
            public void onLayoutChanged() {
                EditorScreen.this.rebuildLayout();
            }

            @Override
            public String activeToolLabel() {
                return EditorScreen.this.session.brush.tool.label;
            }

            @Override
            public void drawActiveToolIcon(DrawContext ctx, int x, int y, int color) {
                Icons.forTool(ctx, EditorScreen.this.session.brush.tool, x, y, color);
            }
        });
    }

    @Override
    protected void init() {
        this.rebuildLayout();
    }

    private void rebuildLayout() {
        this.chrome.layout(this.textRenderer, this.width, this.height);
        this.sidebar.setBounds(0, this.chrome.viewportY(), this.chrome.sidebarWidth(), this.chrome.viewportHeight());
        this.rebuildSidebar();
        this.viewport.resize(this.chrome.viewportWidth(), this.chrome.viewportHeight());
        this.session.previewDirty = true;
    }

    private void rebuildSidebar() {
        BrushSettings brush = this.session.brush;
        Tool tool = brush.tool;
        boolean deforms = tool == Tool.RAISE || tool == Tool.LOWER;
        boolean points = tool == Tool.POINTS;
        boolean scatter = tool == Tool.SCATTER;
        boolean pick = tool == Tool.PICK;
        boolean auto = Stroke.supportsAutoHeight(tool);

        this.sidebar.clear();

        // Compact tool buttons grid inside sidebar
        if (this.sidebar.section("tools", "TOOLS")) {
            this.sidebar.toolGrid(EditorChrome.tiles2D(tool, selected -> {
                brush.tool = selected;
                this.rebuildLayout();
            }), 24);
        }

        // Contextual settings for the currently selected tool only
        if (pick) {
            if (this.sidebar.section("pick", "EYEDROPPER")) {
                this.sidebar.hint("Tap map to sample block");
                this.sidebar.swatchButton(shortName(brush.block), BlockColors.rgb(brush.block), () ->
                        this.client.setScreen(new BlockPickerScreen(this, id -> brush.block = id)));
            }
        } else {
            if (this.sidebar.section("brush", "BRUSH")) {
                if (!points) {
                    BrushShape[] shapes = BrushShape.values();
                    String[] shapeLabels = new String[]{"Circle", "Soft", "Square"};
                    this.sidebar.segmented(shapeLabels, brush.shape.ordinal(), idx -> {
                        brush.shape = shapes[idx];
                        this.rebuildSidebar();
                    });
                }
                this.sidebar.slider("Size", 0, BrushSettings.MAX_RADIUS, brush.radius, v -> brush.radius = v);
                this.sidebar.slider("Intensity", 1, 100, brush.intensity, "%", v -> brush.intensity = v);
            }

            if (points && this.sidebar.section("points", "POINTS")) {
                this.sidebar.slider("Min size", 1, 16, brush.pointsMin, v -> brush.pointsMin = v);
                this.sidebar.slider("Shrink", 10, 80, brush.pointsShrink, "%", v -> brush.pointsShrink = v);
            }

            if (deforms && this.sidebar.section("deform", "DEFORM")) {
                this.sidebar.segmented(new String[]{"Anchored", "Surface"}, brush.anchored ? 0 : 1, idx -> {
                    brush.anchored = idx == 0;
                    this.rebuildSidebar();
                });
                if (brush.anchored) {
                    this.sidebar.slider("Depth", 1, BrushSettings.MAX_ANCHOR_DEPTH, brush.anchorDepth, v -> brush.anchorDepth = v);
                }
            }

            if (scatter && this.sidebar.section("scatter", "SCATTER")) {
                this.sidebar.segmented(new String[]{"Blocks", "Structures"}, brush.structureMode ? 1 : 0, idx -> {
                    brush.structureMode = idx == 1;
                    this.rebuildSidebar();
                });
                if (brush.structureMode) {
                    this.sidebar.button("Structures (" + brush.enabled.size() + ")...", false,
                            () -> this.client.setScreen(new StructureScreen(this)));
                    this.sidebar.segmented(new String[]{"Place", "Erase"}, brush.erase ? 1 : 0, brush.erase, idx -> {
                        brush.erase = idx == 1;
                        this.rebuildSidebar();
                    });
                    this.sidebar.slider("Density", 1, 100, brush.density, "%", v -> brush.density = v);
                } else {
                    this.sidebar.button("Block Mix (" + this.session.scatter.entries().size() + ")...", false,
                            () -> this.client.setScreen(new ScatterScreen(this)));
                    int activePatch = 0;
                    for (int i = 0; i < PATCH_SIZES.length; i++) {
                        if (brush.patchSize == PATCH_SIZES[i]) {
                            activePatch = i;
                        }
                    }
                    this.sidebar.hint("Patch size");
                    this.sidebar.segmented(new String[]{"1", "2", "4", "8"}, activePatch, idx -> {
                        brush.patchSize = PATCH_SIZES[idx];
                        this.rebuildSidebar();
                    });
                    String spacingLabel = brush.spaced ? "Gap " + brush.minSpacing() + "–" + brush.maxSpacing() : "Spacing: Off";
                    this.sidebar.button(spacingLabel, false, () -> {
                        brush.spaced = !brush.spaced;
                        this.rebuildSidebar();
                    });
                }
            }

            if ((tool == Tool.PAINT || points) && this.sidebar.section("material", "MATERIAL")) {
                this.sidebar.swatchButton(shortName(brush.block), BlockColors.rgb(brush.block), () ->
                        this.client.setScreen(new BlockPickerScreen(this, id -> brush.block = id)));
            }

            if (auto && this.sidebar.section("autoheight", "AUTO HEIGHT")) {
                int modeIdx = brush.autoHeight == 0 ? 0 : (brush.autoHeight > 0 ? 1 : 2);
                this.sidebar.segmented(new String[]{"Off", "Raise", "Lower"}, modeIdx, idx -> {
                    brush.autoHeight = idx == 0 ? 0 : (idx == 1 ? 1 : -1);
                    this.rebuildSidebar();
                });
                if (brush.autoHeight != 0) {
                    this.sidebar.slider("Step", 1, 32, brush.autoStep, v -> brush.autoStep = v);
                }
            }
        }

        // Interaction mode (Draw / Pan) for convenient mouse and mobile touch input
        if (this.sidebar.section("interaction", "INTERACTION")) {
            this.sidebar.segmented(new String[]{"Draw", "Pan"}, this.session.panMode ? 1 : 0, idx -> {
                this.session.panMode = idx == 1;
                this.rebuildSidebar();
            });
        }

        this.sidebar.footer("Use for World", true, this::useForWorld);
        this.sidebar.finishLayout();
    }

    private void populateFileMenu(DropdownMenu menu) {
        menu.add(DropdownMenu.Item.action("Projects...", () -> this.client.setScreen(new ProjectsScreen(this))))
            .add(DropdownMenu.Item.divider())
            .add(DropdownMenu.Item.action("Save Autosave", () -> {
                this.finishStroke();
                this.session.autosave();
                this.session.message = "Autosaved";
            }))
            .add(DropdownMenu.Item.action("Use for World", this::useForWorld))
            .add(DropdownMenu.Item.divider())
            .add(DropdownMenu.Item.action("Back to World Setup", this::close));
    }

    private void populateMapMenu(DropdownMenu menu) {
        menu.add(DropdownMenu.Item.action("Map Settings...", () -> this.client.setScreen(new SettingsScreen(this))))
            .add(DropdownMenu.Item.divider())
            .add(DropdownMenu.Item.action("Fit Map to Screen", this::fitMap))
            .add(DropdownMenu.Item.action("Reset Zoom (100%)", () -> {
                double factor = 1.0 / this.session.view.zoom();
                this.zoom(factor);
            }));
    }

    void open3DView() {
        this.finishStroke();
        this.chrome.closeMenu();
        this.client.setScreen(new Editor3DScreen(this, this.createWorld));
    }

    private void fitMap() {
        this.session.needsFit = true;
        this.session.previewDirty = true;
    }

    private void zoom(double factor) {
        this.session.view.zoomBy(factor);
        this.session.previewDirty = true;
    }

    private void undo() {
        this.finishStroke();
        if (this.session.history.undo(this.session.map)) {
            this.session.previewDirty = true;
        }
    }

    private void redo() {
        this.finishStroke();
        if (this.session.history.redo(this.session.map)) {
            this.session.previewDirty = true;
        }
    }

    void useForWorld() {
        this.finishStroke();
        try {
            this.session.applyTo(this.createWorld);
            this.session.autosave();
            this.client.setScreen((Screen)this.createWorld);
        }
        catch (IOException | RuntimeException e) {
            TerrainPainterMod.LOGGER.error("Could not apply terrain", (Throwable)e);
            this.session.message = "Failed: " + e.getMessage();
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int vx = this.chrome.viewportX();
        int vy = this.chrome.viewportY();
        int vw = this.chrome.viewportWidth();
        int vh = this.chrome.viewportHeight();

        // Background void
        context.fill(0, 0, this.width, this.height, Theme.BG_VIEWPORT);

        // Fit & redraw map texture inside viewport
        if (this.session.needsFit) {
            this.session.view.fit(this.session.map, vw, Math.max(1, vh - Theme.STATUS_HEIGHT));
            this.session.needsFit = false;
            this.session.previewDirty = true;
        }
        if (this.session.previewDirty) {
            this.viewport.paintTopDown(this.session);
            this.session.previewDirty = false;
        }

        // Map viewport clipped strictly outside sidebar & toolbar
        context.enableScissor(vx, vy, this.width, this.height);
        this.viewport.draw(context, vx, vy);
        if (!this.chrome.overUi(mouseX, mouseY) && !this.session.panMode && !this.chrome.isResizingSidebar()) {
            this.drawBrush(context, mouseX, mouseY);
        }
        context.disableScissor();

        // Resizable & collapsible left sidebar
        if (!this.session.sidebarCollapsed) {
            this.sidebar.render(context, this.textRenderer, this.chrome.hasOpenMenu() ? -1 : mouseX, this.chrome.hasOpenMenu() ? -1 : mouseY);
        }

        // Build compact viewport status readout
        String status = this.session.map.width + "x" + this.session.map.length
                + "  " + Math.round(this.session.view.zoom() * 100.0) + "%";
        if (this.session.map.contains(this.cursorX, this.cursorZ)) {
            status += "  x" + (this.cursorX - this.session.map.width / 2)
                    + " z" + (this.cursorZ - this.session.map.length / 2)
                    + " y" + this.session.map.height(this.cursorX, this.cursorZ)
                    + "  " + shortName(this.session.map.block(this.cursorX, this.cursorZ));
            if (this.session.brush.tool == Tool.RAISE || this.session.brush.tool == Tool.LOWER) {
                status += " / " + shortName(this.session.map.underBlock(this.cursorX, this.cursorZ)) + " x" + this.session.map.depth(this.cursorX, this.cursorZ);
            }
        }

        String badge = null;
        int badgeColor = Theme.TEXT;
        if (this.session.brush.autoHeight != 0 && Stroke.supportsAutoHeight(this.session.brush.tool)) {
            badge = "AUTO " + (this.session.brush.autoHeight > 0 ? "RAISE +" : "LOWER -") + this.session.brush.autoStep;
            badgeColor = this.session.brush.autoHeight > 0 ? Theme.SUCCESS : Theme.INFO;
        } else if (this.session.brush.tool == Tool.SCATTER && this.session.brush.structureMode) {
            badge = (this.session.brush.erase ? "ERASE  " : "STRUCTURES  ") + this.session.map.placements().size() + " placed";
            badgeColor = this.session.brush.erase ? Theme.DANGER : Theme.INFO;
        }

        // Render top toolbar, divider, top-right controls, status strip, and active dropdown
        this.chrome.renderOverlay(context, this.textRenderer, mouseX, mouseY, status, badge, badgeColor, this.session.message);

        // Tooltip for icon buttons & sidebar tool tiles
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
        double size = ((double)this.session.brush.radius + 0.5) * this.session.view.zoom();
        if (this.session.brush.shape == BrushShape.SQUARE && this.session.brush.tool != Tool.POINTS) {
            int r = (int)Math.max(1.0, size);
            context.drawBorder(mouseX - r, mouseY - r, r * 2 + 1, r * 2 + 1, 0xCCFFFFFF);
            return;
        }
        int points = (int)Math.max(16.0, Math.min(360.0, size * 4.0));
        for (int i = 0; i < points; ++i) {
            double a = Math.PI * 2 * (double)i / (double)points;
            int x = mouseX + (int)Math.round(Math.cos(a) * size);
            int y = mouseY + (int)Math.round(Math.sin(a) * size);
            context.fill(x, y, x + 1, y + 1, 0xCCFFFFFF);
        }
    }

    private void updateCursor(double mouseX, double mouseY) {
        this.cursorX = this.session.view.cellX(mouseX - this.chrome.viewportX(), this.chrome.viewportWidth());
        this.cursorZ = this.session.view.cellZ(mouseY - this.chrome.viewportY(), this.chrome.viewportHeight());
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (!this.chrome.overUi(mouseX, mouseY)) {
            this.updateCursor(mouseX, mouseY);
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
        this.updateCursor(mouseX, mouseY);
        this.session.message = "";
        if (this.session.panMode || button != 0) {
            this.panning = true;
        } else if (this.session.brush.tool == Tool.PICK) {
            if (this.session.map.contains(this.cursorX, this.cursorZ)) {
                this.session.brush.block = this.session.map.block(this.cursorX, this.cursorZ);
                this.session.brush.tool = Tool.PAINT;
                this.rebuildLayout();
            }
        } else if (this.session.brush.tool == Tool.SCATTER && this.session.brush.structureMode && !this.session.brush.erase && StructureLibrary.enabled(this.session.brush.enabled).isEmpty()) {
            this.session.message = "Enable a structure first";
        } else if (this.session.brush.tool == Tool.SCATTER && !this.session.brush.structureMode && this.session.scatter.entries().isEmpty()) {
            this.session.message = "Add blocks to the mix first";
        } else {
            this.stroke = new Stroke(this.session.map, this.session.brush, this.session.scatter, System.nanoTime());
            if (this.session.brush.tool == Tool.SCATTER && this.session.brush.structureMode) {
                this.stroke.structures(StructureLibrary.enabled(this.session.brush.enabled));
            }
            this.stroke.moveTo(this.cursorX, this.cursorZ);
            this.session.previewDirty = true;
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
        if (this.panning) {
            this.session.view.pan(deltaX, deltaY, this.session.map);
            this.session.previewDirty = true;
            return true;
        }
        if (this.stroke != null) {
            this.updateCursor(Math.max(this.chrome.viewportX(), mouseX), Math.max(this.chrome.viewportY(), mouseY));
            this.stroke.moveTo(this.cursorX, this.cursorZ);
            this.session.previewDirty = true;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean handled = this.chrome.mouseReleased();
        handled |= this.sidebar.mouseReleased();
        this.panning = false;
        this.finishStroke();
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
        if (EditorScreen.hasControlDown() && keyCode == 90) {
            this.undo();
            return true;
        }
        if (EditorScreen.hasControlDown() && keyCode == 89) {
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
        this.panning = false;
        this.viewport.close();
    }

    @Override
    public void close() {
        this.finishStroke();
        this.session.autosave();
        super.close();
    }
}
