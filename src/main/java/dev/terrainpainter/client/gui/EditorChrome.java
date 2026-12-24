package dev.terrainpainter.client.gui;

import dev.terrainpainter.client.EditorSession;
import dev.terrainpainter.core.Tool;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Shared professional editor chrome used by both the 2D and 3D editor screens:
 * - Permanent dark charcoal top toolbar (sidebar toggle, 2D/3D toggle,
 *   tool-selection dropdown, File menu, Map menu, Undo, Redo)
 * - Resizable & collapsible left sidebar edge handle
 * - Transparent monochrome Fit / Zoom In / Zoom Out controls in the viewport's
 *   top-right corner, directly underneath the top toolbar
 * - Floating popover dropdown menu host and compact status bar
 */
final class EditorChrome {
    interface Callbacks {
        void onSwitchView(boolean to3D);

        void onOpenFileMenu(DropdownMenu menu);

        void onOpenMapMenu(DropdownMenu menu);

        void onOpenToolMenu(DropdownMenu menu);

        void onUndo();

        void onRedo();

        void onFit();

        void onZoomIn();

        void onZoomOut();

        void onLayoutChanged();

        String activeToolLabel();

        void drawActiveToolIcon(DrawContext ctx, int x, int y, int color);
    }

    private final EditorSession session;
    private final boolean is3D;
    private final Callbacks callbacks;

    private int screenW;
    private int screenH;
    private boolean resizingSidebar;
    private DropdownMenu activeMenu;
    private String activeMenuButton;

    // Toolbar control hit boxes
    private Rect toggleSidebarRect = Rect.EMPTY;
    private Rect view2DRect = Rect.EMPTY;
    private Rect view3DRect = Rect.EMPTY;
    private Rect toolDropdownRect = Rect.EMPTY;
    private Rect fileMenuRect = Rect.EMPTY;
    private Rect mapMenuRect = Rect.EMPTY;
    private Rect undoRect = Rect.EMPTY;
    private Rect redoRect = Rect.EMPTY;

    // Viewport top-right corner icon buttons (transparent monochrome)
    private Rect fitBtnRect = Rect.EMPTY;
    private Rect zoomInBtnRect = Rect.EMPTY;
    private Rect zoomOutBtnRect = Rect.EMPTY;

    EditorChrome(EditorSession session, boolean is3D, Callbacks callbacks) {
        this.session = session;
        this.is3D = is3D;
        this.callbacks = callbacks;
    }

    void layout(TextRenderer font, int screenWidth, int screenHeight) {
        this.screenW = screenWidth;
        this.screenH = screenHeight;
        this.session.sidebarWidth = Theme.clampSidebarWidth(this.session.sidebarWidth, screenWidth);

        boolean compact = screenWidth < 360;
        int y = 3;
        int h = Theme.TOOLBAR_HEIGHT - 6; // 18px controls centered inside 24px bar
        int x = 4;

        // 1. Sidebar collapse/expand toggle
        this.toggleSidebarRect = new Rect(x, y, 18, h);
        x += 18 + (compact ? 3 : 5);

        // 2. 2D / 3D segmented toggle
        int vBtnW = compact ? 22 : 26;
        this.view2DRect = new Rect(x, y, vBtnW, h);
        this.view3DRect = new Rect(x + vBtnW, y, vBtnW, h);
        x += vBtnW * 2 + (compact ? 4 : 7);

        // Right-aligned Undo / Redo buttons (reserve space first so left items never collide)
        int rightX = screenWidth - 4;
        this.redoRect = new Rect(rightX - 18, y, 18, h);
        rightX -= 20;
        this.undoRect = new Rect(rightX - 18, y, 18, h);
        rightX -= 22;

        // 3. Tool dropdown (adaptive width)
        int fileW = font.getWidth("File") + (compact ? 10 : 14);
        int mapW = font.getWidth("Map") + (compact ? 10 : 14);
        int remaining = rightX - x - fileW - mapW - (compact ? 6 : 12);
        String label = this.callbacks.activeToolLabel();
        int desiredToolW = Math.max(compact ? 48 : 66, Math.min(compact ? 76 : 108, font.getWidth(label) + 32));
        int toolW = Math.max(38, Math.min(desiredToolW, remaining));
        this.toolDropdownRect = new Rect(x, y, toolW, h);
        x += toolW + (compact ? 3 : 6);

        // 4. File & Map menu triggers
        this.fileMenuRect = new Rect(x, y, fileW, h);
        x += fileW + (compact ? 2 : 3);
        this.mapMenuRect = new Rect(x, y, mapW, h);

        // 5. Viewport top-right controls (immediately underneath the top toolbar)
        int vpBtn = 18;
        int vpGap = 2;
        int vpY = Theme.TOOLBAR_HEIGHT + 6;
        int vpRight = screenWidth - 6;
        this.zoomOutBtnRect = new Rect(vpRight - vpBtn, vpY, vpBtn, vpBtn);
        this.zoomInBtnRect = new Rect(vpRight - vpBtn * 2 - vpGap, vpY, vpBtn, vpBtn);
        this.fitBtnRect = new Rect(vpRight - vpBtn * 3 - vpGap * 2, vpY, vpBtn, vpBtn);
    }

    int sidebarWidth() {
        return this.session.sidebarCollapsed ? 0 : Theme.clampSidebarWidth(this.session.sidebarWidth, this.screenW);
    }

    int viewportX() {
        return this.sidebarWidth();
    }

    int viewportY() {
        return Theme.TOOLBAR_HEIGHT;
    }

    int viewportWidth() {
        return Math.max(1, this.screenW - this.viewportX());
    }

    int viewportHeight() {
        return Math.max(1, this.screenH - this.viewportY());
    }

    boolean hasOpenMenu() {
        return this.activeMenu != null;
    }

    void closeMenu() {
        this.activeMenu = null;
        this.activeMenuButton = null;
    }

    boolean isResizingSidebar() {
        return this.resizingSidebar;
    }

    boolean onSidebarDivider(double mx, double my) {
        if (this.session.sidebarCollapsed || my < Theme.TOOLBAR_HEIGHT) {
            return false;
        }
        int edge = this.sidebarWidth();
        return Math.abs(mx - edge) <= Theme.RESIZE_HANDLE_HALF;
    }

    boolean overViewportControls(double mx, double my) {
        return this.fitBtnRect.hit(mx, my) || this.zoomInBtnRect.hit(mx, my) || this.zoomOutBtnRect.hit(mx, my);
    }

    boolean overUi(double mx, double my) {
        return my < Theme.TOOLBAR_HEIGHT
                || mx < this.viewportX()
                || this.onSidebarDivider(mx, my)
                || this.overViewportControls(mx, my)
                || (this.activeMenu != null && this.activeMenu.contains(mx, my));
    }

    boolean mouseClicked(TextRenderer font, double mx, double my, int button) {
        // Active popover captures clicks first
        if (this.activeMenu != null) {
            if (this.activeMenu.contains(mx, my)) {
                this.activeMenu.mouseClicked(mx, my);
                this.closeMenu();
                return true;
            }
            String previouslyOpen = this.activeMenuButton;
            this.closeMenu();
            // If clicking the exact same toolbar trigger, leave closed
            if ("tool".equals(previouslyOpen) && this.toolDropdownRect.hit(mx, my)) {
                return true;
            }
            if ("file".equals(previouslyOpen) && this.fileMenuRect.hit(mx, my)) {
                return true;
            }
            if ("map".equals(previouslyOpen) && this.mapMenuRect.hit(mx, my)) {
                return true;
            }
        }

        // Toolbar clicks
        if (my < Theme.TOOLBAR_HEIGHT) {
            if (button != 0) {
                return true;
            }
            if (this.toggleSidebarRect.hit(mx, my)) {
                this.session.sidebarCollapsed = !this.session.sidebarCollapsed;
                this.callbacks.onLayoutChanged();
            } else if (this.view2DRect.hit(mx, my)) {
                if (this.is3D) {
                    this.callbacks.onSwitchView(false);
                }
            } else if (this.view3DRect.hit(mx, my)) {
                if (!this.is3D) {
                    this.callbacks.onSwitchView(true);
                }
            } else if (this.toolDropdownRect.hit(mx, my)) {
                this.openMenu(font, "tool", this.toolDropdownRect.x, this.toolDropdownRect.w, this.callbacks::onOpenToolMenu);
            } else if (this.fileMenuRect.hit(mx, my)) {
                this.openMenu(font, "file", this.fileMenuRect.x, 128, this.callbacks::onOpenFileMenu);
            } else if (this.mapMenuRect.hit(mx, my)) {
                this.openMenu(font, "map", this.mapMenuRect.x, 128, this.callbacks::onOpenMapMenu);
            } else if (this.undoRect.hit(mx, my)) {
                this.callbacks.onUndo();
            } else if (this.redoRect.hit(mx, my)) {
                this.callbacks.onRedo();
            }
            return true;
        }

        // Viewport top-right controls
        if (button == 0) {
            if (this.fitBtnRect.hit(mx, my)) {
                this.callbacks.onFit();
                return true;
            }
            if (this.zoomInBtnRect.hit(mx, my)) {
                this.callbacks.onZoomIn();
                return true;
            }
            if (this.zoomOutBtnRect.hit(mx, my)) {
                this.callbacks.onZoomOut();
                return true;
            }
        }

        // Resizable sidebar divider
        if (button == 0 && this.onSidebarDivider(mx, my)) {
            this.resizingSidebar = true;
            return true;
        }

        return false;
    }

    private void openMenu(TextRenderer font, String id, int anchorX, int minW, java.util.function.Consumer<DropdownMenu> builder) {
        DropdownMenu menu = new DropdownMenu(id);
        builder.accept(menu);
        menu.layout(font, anchorX, Theme.TOOLBAR_HEIGHT + 1, minW, this.screenW, this.screenH);
        this.activeMenu = menu;
        this.activeMenuButton = id;
    }

    boolean mouseDragged(double mx) {
        if (!this.resizingSidebar) {
            return false;
        }
        int next = Theme.clampSidebarWidth((int)Math.round(mx), this.screenW);
        if (next != this.session.sidebarWidth) {
            this.session.sidebarWidth = next;
            this.callbacks.onLayoutChanged();
        }
        return true;
    }

    boolean mouseReleased() {
        if (this.resizingSidebar) {
            this.resizingSidebar = false;
            return true;
        }
        return false;
    }

    /** Renders the sidebar divider line, toolbar, top-right viewport icons, and active popover. */
    void renderOverlay(DrawContext ctx, TextRenderer font, int mouseX, int mouseY, String statusLeft, String badgeText, int badgeColor, String message) {
        int vx = this.viewportX();
        int vy = this.viewportY();

        // Sidebar right edge separator / resize handle
        if (!this.session.sidebarCollapsed) {
            boolean hot = this.resizingSidebar || (this.activeMenu == null && this.onSidebarDivider(mouseX, mouseY));
            if (hot) {
                ctx.fill(vx - 1, vy, vx + 1, this.screenH, Theme.ACCENT);
            } else {
                Theme.vLine(ctx, vx - 1, vy, this.screenH - vy, Theme.BORDER);
            }
        }

        // Viewport top-right corner controls (transparent monochrome, immediately under toolbar)
        this.renderViewportIcon(ctx, this.fitBtnRect, mouseX, mouseY, Icons::fit);
        this.renderViewportIcon(ctx, this.zoomInBtnRect, mouseX, mouseY, Icons::plus);
        this.renderViewportIcon(ctx, this.zoomOutBtnRect, mouseX, mouseY, Icons::minus);

        // Optional contextual badge / transient status message inside top-left of viewport
        int msgY = vy + 6;
        if (message != null && !message.isEmpty()) {
            int mw = Math.min(this.viewportWidth() - 78, font.getWidth(message) + 10);
            Theme.softRect(ctx, vx + 6, msgY, mw, 14, 0xD0241F10, 0xAA886622);
            Theme.text(ctx, font, Theme.fit(font, message, mw - 8), vx + 10, msgY + 3, Theme.WARNING);
            msgY += 17;
        }
        if (badgeText != null && !badgeText.isEmpty()) {
            int bw = Math.min(this.viewportWidth() - 78, font.getWidth(badgeText) + 10);
            Theme.softRect(ctx, vx + 6, msgY, bw, 13, 0xC8121216, Theme.BORDER);
            Theme.text(ctx, font, Theme.fit(font, badgeText, bw - 8), vx + 10, msgY + 3, badgeColor);
        }

        // Slim bottom status strip inside viewport
        int sy = this.screenH - Theme.STATUS_HEIGHT;
        ctx.fill(vx, sy, this.screenW, this.screenH, Theme.BG_STATUS);
        Theme.hLine(ctx, vx, sy, this.viewportWidth(), Theme.BORDER);
        if (statusLeft != null && !statusLeft.isEmpty()) {
            Theme.text(ctx, font, Theme.fit(font, statusLeft, this.viewportWidth() - 10), vx + 5, sy + 3, Theme.TEXT_MUTED);
        }

        // Permanent top toolbar
        this.renderToolbar(ctx, font, mouseX, mouseY);

        // Floating dropdown menu on top of everything
        if (this.activeMenu != null) {
            this.activeMenu.render(ctx, font, mouseX, mouseY);
        }
    }

    private void renderToolbar(DrawContext ctx, TextRenderer font, int mouseX, int mouseY) {
        ctx.fill(0, 0, this.screenW, Theme.TOOLBAR_HEIGHT, Theme.BG_TOOLBAR);
        Theme.hLine(ctx, 0, Theme.TOOLBAR_HEIGHT - 1, this.screenW, Theme.BORDER);

        // Sidebar toggle button
        boolean hovToggle = this.activeMenu == null && this.toggleSidebarRect.hit(mouseX, mouseY);
        if (hovToggle) {
            Theme.softRect(ctx, this.toggleSidebarRect.x, this.toggleSidebarRect.y, this.toggleSidebarRect.w, this.toggleSidebarRect.h, Theme.BG_CONTROL_HOVER, Theme.BORDER);
        }
        Icons.sidebarToggle(ctx, this.toggleSidebarRect.x + 4, this.toggleSidebarRect.y + 4,
                hovToggle ? Theme.TEXT : (this.session.sidebarCollapsed ? Theme.ACCENT_HOVER : Theme.TEXT_MUTED),
                !this.session.sidebarCollapsed);

        // Vertical divider
        Theme.vLine(ctx, this.view2DRect.x - 3, 5, Theme.TOOLBAR_HEIGHT - 10, Theme.BORDER);

        // 2D / 3D View segmented toggle
        Theme.softRect(ctx, this.view2DRect.x, this.view2DRect.y, this.view2DRect.w + this.view3DRect.w, this.view2DRect.h, Theme.BG_CONTROL, Theme.BORDER);
        this.renderViewSegment(ctx, font, this.view2DRect, "2D", !this.is3D, mouseX, mouseY, true);
        this.renderViewSegment(ctx, font, this.view3DRect, "3D", this.is3D, mouseX, mouseY, false);

        // Vertical divider
        Theme.vLine(ctx, this.toolDropdownRect.x - 3, 5, Theme.TOOLBAR_HEIGHT - 10, Theme.BORDER);

        // Single tool-selection dropdown with current tool icon + label + chevron
        boolean toolOpen = "tool".equals(this.activeMenuButton);
        boolean toolHov = this.activeMenu == null && this.toolDropdownRect.hit(mouseX, mouseY);
        Theme.softRect(ctx, this.toolDropdownRect.x, this.toolDropdownRect.y, this.toolDropdownRect.w, this.toolDropdownRect.h,
                toolOpen ? Theme.BG_CONTROL_ACTIVE : (toolHov ? Theme.BG_CONTROL_HOVER : Theme.BG_CONTROL),
                toolOpen ? Theme.ACCENT : (toolHov ? Theme.BORDER_STRONG : Theme.BORDER));
        this.callbacks.drawActiveToolIcon(ctx, this.toolDropdownRect.x + 4, this.toolDropdownRect.y + 4, toolOpen ? Theme.ACCENT_HOVER : Theme.TEXT);
        int maxLabelW = this.toolDropdownRect.w - 26;
        if (maxLabelW > 6) {
            Theme.text(ctx, font, Theme.fit(font, this.callbacks.activeToolLabel(), maxLabelW), this.toolDropdownRect.x + 16, this.toolDropdownRect.y + 5, Theme.TEXT);
        }
        Icons.chevronDown(ctx, this.toolDropdownRect.x + this.toolDropdownRect.w - 9, this.toolDropdownRect.y + 8, toolOpen || toolHov ? Theme.TEXT : Theme.TEXT_MUTED);

        // File & Map menu buttons
        this.renderMenuButton(ctx, font, this.fileMenuRect, "File", "file".equals(this.activeMenuButton), mouseX, mouseY);
        this.renderMenuButton(ctx, font, this.mapMenuRect, "Map", "map".equals(this.activeMenuButton), mouseX, mouseY);

        // Undo / Redo right-aligned icon buttons
        Theme.vLine(ctx, this.undoRect.x - 3, 5, Theme.TOOLBAR_HEIGHT - 10, Theme.BORDER);
        this.renderHistoryButton(ctx, this.undoRect, this.session.history.canUndo(), mouseX, mouseY, Icons::undo);
        this.renderHistoryButton(ctx, this.redoRect, this.session.history.canRedo(), mouseX, mouseY, Icons::redo);
    }

    private void renderViewSegment(DrawContext ctx, TextRenderer font, Rect r, String label, boolean active, int mx, int my, boolean left) {
        boolean hov = this.activeMenu == null && r.hit(mx, my);
        if (active) {
            ctx.fill(r.x + (left ? 1 : 0), r.y + 1, r.x + r.w - (left ? 0 : 1), r.y + r.h - 1, Theme.ACCENT_SOFT);
            ctx.fill(r.x + (left ? 1 : 0), r.y + r.h - 2, r.x + r.w - (left ? 0 : 1), r.y + r.h - 1, Theme.ACCENT);
        } else if (hov) {
            ctx.fill(r.x + (left ? 1 : 0), r.y + 1, r.x + r.w - (left ? 0 : 1), r.y + r.h - 1, Theme.BG_CONTROL_HOVER);
        }
        if (!left) {
            Theme.vLine(ctx, r.x, r.y + 2, r.h - 4, Theme.BORDER);
        }
        Theme.textCentered(ctx, font, label, r.x + r.w / 2, r.y + 5, active ? Theme.TEXT : (hov ? Theme.TEXT : Theme.TEXT_MUTED));
    }

    private void renderMenuButton(DrawContext ctx, TextRenderer font, Rect r, String label, boolean open, int mx, int my) {
        boolean hov = this.activeMenu == null && r.hit(mx, my);
        if (open || hov) {
            Theme.softRect(ctx, r.x, r.y, r.w, r.h, open ? Theme.BG_CONTROL_ACTIVE : Theme.BG_CONTROL_HOVER, open ? Theme.BORDER_STRONG : 0);
        }
        Theme.textCentered(ctx, font, label, r.x + r.w / 2, r.y + 5, open || hov ? Theme.TEXT : Theme.TEXT_MUTED);
    }

    private void renderHistoryButton(DrawContext ctx, Rect r, boolean enabled, int mx, int my, DropdownMenu.IconDrawer icon) {
        boolean hov = enabled && this.activeMenu == null && r.hit(mx, my);
        if (hov) {
            Theme.softRect(ctx, r.x, r.y, r.w, r.h, Theme.BG_CONTROL_HOVER, Theme.BORDER);
        }
        icon.draw(ctx, r.x + 4, r.y + 4, !enabled ? Theme.TEXT_DIM : (hov ? Theme.TEXT : Theme.TEXT_MUTED));
    }

    private void renderViewportIcon(DrawContext ctx, Rect r, int mx, int my, DropdownMenu.IconDrawer icon) {
        boolean hov = this.activeMenu == null && r.hit(mx, my);
        if (hov) {
            // Subtle translucent hover tint only — no opaque panel or Minecraft border
            Theme.softRect(ctx, r.x, r.y, r.w, r.h, 0x33FFFFFF, 0);
        }
        // Subtle 1px dark halo offset for legibility over bright snow/sand while remaining transparent & monochrome
        int fg = hov ? 0xFFFFFFFF : 0xD8E6E6EA;
        icon.draw(ctx, r.x + 5, r.y + 5, 0x80000000);
        icon.draw(ctx, r.x + 4, r.y + 4, fg);
    }

    String tooltipAt(int mouseX, int mouseY) {
        if (this.activeMenu != null) {
            return null;
        }
        if (this.toggleSidebarRect.hit(mouseX, mouseY)) {
            return this.session.sidebarCollapsed ? "Show Sidebar" : "Hide Sidebar";
        }
        if (this.undoRect.hit(mouseX, mouseY)) {
            return "Undo (Ctrl+Z)";
        }
        if (this.redoRect.hit(mouseX, mouseY)) {
            return "Redo (Ctrl+Y)";
        }
        if (this.fitBtnRect.hit(mouseX, mouseY)) {
            return "Fit Map to Screen";
        }
        if (this.zoomInBtnRect.hit(mouseX, mouseY)) {
            return "Zoom In";
        }
        if (this.zoomOutBtnRect.hit(mouseX, mouseY)) {
            return "Zoom Out";
        }
        if (this.toolDropdownRect.hit(mouseX, mouseY)) {
            return "Select Tool";
        }
        if (this.view2DRect.hit(mouseX, mouseY)) {
            return "2D Top-Down View";
        }
        if (this.view3DRect.hit(mouseX, mouseY)) {
            return "3D Perspective View";
        }
        return null;
    }

    /** Helper to populate a standard 2D tool dropdown menu. */
    static void add2DToolItems(DropdownMenu menu, Tool active, java.util.function.Consumer<Tool> onSelect) {
        for (Tool tool : Tool.values()) {
            menu.add(DropdownMenu.Item.action(
                    tool.label,
                    (ctx, x, y, color) -> Icons.forTool(ctx, tool, x, y, color),
                    tool == active,
                    () -> onSelect.accept(tool)));
        }
    }

    /** Helper to list sidebar ToolTile entries for 2D tools. */
    static List<SidebarPanel.ToolTile> tiles2D(Tool active, java.util.function.Consumer<Tool> onSelect) {
        List<SidebarPanel.ToolTile> list = new java.util.ArrayList<>();
        for (Tool tool : Tool.values()) {
            list.add(new SidebarPanel.ToolTile(
                    tool.label,
                    (ctx, x, y, color) -> Icons.forTool(ctx, tool, x, y, color),
                    tool == active,
                    () -> onSelect.accept(tool)));
        }
        return list;
    }

    private record Rect(int x, int y, int w, int h) {
        static final Rect EMPTY = new Rect(0, 0, 0, 0);

        boolean hit(double mx, double my) {
            return Theme.hit(mx, my, this.x, this.y, this.w, this.h);
        }
    }
}
