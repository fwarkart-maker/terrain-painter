package dev.terrainpainter.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Floating dark popover dropdown menu used by the top toolbar for the tool
 * selector, File menu, and Map menu.
 */
final class DropdownMenu {
    static final int ITEM_HEIGHT = 18;
    static final int SEPARATOR_HEIGHT = 5;
    static final int PAD_Y = 3;
    static final int PAD_X = 7;

    @FunctionalInterface
    interface IconDrawer {
        void draw(DrawContext ctx, int x, int y, int color);
    }

    static final class Item {
        final String label;
        final IconDrawer icon;
        final boolean selected;
        final boolean enabled;
        final boolean separator;
        final boolean danger;
        final Runnable action;

        private Item(String label, IconDrawer icon, boolean selected, boolean enabled, boolean separator, boolean danger, Runnable action) {
            this.label = label;
            this.icon = icon;
            this.selected = selected;
            this.enabled = enabled;
            this.separator = separator;
            this.danger = danger;
            this.action = action;
        }

        static Item action(String label, IconDrawer icon, boolean selected, Runnable action) {
            return new Item(label, icon, selected, true, false, false, action);
        }

        static Item action(String label, Runnable action) {
            return new Item(label, null, false, true, false, false, action);
        }

        static Item action(String label, boolean enabled, Runnable action) {
            return new Item(label, null, false, enabled, false, false, action);
        }

        static Item divider() {
            return new Item("", null, false, false, true, false, null);
        }
    }

    private final List<Item> items = new ArrayList<>();
    private final String id;
    private int x;
    private int y;
    private int width;
    private int height;

    DropdownMenu(String id) {
        this.id = id;
    }

    String id() {
        return this.id;
    }

    DropdownMenu add(Item item) {
        this.items.add(item);
        return this;
    }

    void layout(TextRenderer font, int anchorX, int anchorY, int minWidth, int screenWidth, int screenHeight) {
        boolean anyIcon = false;
        boolean anySelected = false;
        int maxText = 0;
        int totalH = PAD_Y * 2;
        for (Item item : this.items) {
            if (item.separator) {
                totalH += SEPARATOR_HEIGHT;
                continue;
            }
            if (item.icon != null) {
                anyIcon = true;
            }
            if (item.selected) {
                anySelected = true;
            }
            maxText = Math.max(maxText, font.getWidth(item.label));
            totalH += ITEM_HEIGHT;
        }
        int contentW = PAD_X * 2 + maxText + (anyIcon ? 14 : 0) + (anySelected ? 12 : 0);
        this.width = Math.max(minWidth, contentW);
        this.height = totalH;
        this.x = Math.max(2, Math.min(anchorX, screenWidth - this.width - 2));
        this.y = Math.max(2, Math.min(anchorY, screenHeight - this.height - 2));
    }

    boolean contains(double mx, double my) {
        return Theme.hit(mx, my, this.x, this.y, this.width, this.height);
    }

    void render(DrawContext ctx, TextRenderer font, int mouseX, int mouseY) {
        // Subtle shadow backdrop
        ctx.fill(this.x + 2, this.y + 2, this.x + this.width + 2, this.y + this.height + 2, 0x55000000);
        Theme.softRect(ctx, this.x, this.y, this.width, this.height, Theme.BG_POPOVER, Theme.BORDER_STRONG);

        boolean anyIcon = false;
        for (Item item : this.items) {
            if (item.icon != null) {
                anyIcon = true;
                break;
            }
        }

        int cy = this.y + PAD_Y;
        for (Item item : this.items) {
            if (item.separator) {
                Theme.hLine(ctx, this.x + 6, cy + SEPARATOR_HEIGHT / 2, this.width - 12, Theme.BORDER);
                cy += SEPARATOR_HEIGHT;
                continue;
            }
            boolean hovered = item.enabled && Theme.hit(mouseX, mouseY, this.x + 2, cy, this.width - 4, ITEM_HEIGHT);
            if (hovered) {
                Theme.softRect(ctx, this.x + 2, cy + 1, this.width - 4, ITEM_HEIGHT - 2, Theme.ACCENT_SOFT, Theme.ACCENT_BORDER);
            } else if (item.selected) {
                ctx.fill(this.x + 2, cy + 1, this.x + this.width - 2, cy + ITEM_HEIGHT - 1, 0x223B82F6);
                ctx.fill(this.x + 2, cy + 3, this.x + 4, cy + ITEM_HEIGHT - 3, Theme.ACCENT);
            }

            int fg = !item.enabled ? Theme.TEXT_DIM : (item.danger ? Theme.DANGER : (hovered || item.selected ? Theme.TEXT : Theme.TEXT_MUTED));
            int tx = this.x + PAD_X;
            if (anyIcon) {
                if (item.icon != null) {
                    item.icon.draw(ctx, tx, cy + 4, item.selected ? Theme.ACCENT_HOVER : fg);
                }
                tx += 14;
            }
            Theme.text(ctx, font, item.label, tx, cy + 5, fg);
            if (item.selected) {
                Icons.check(ctx, this.x + this.width - 13, cy + 5, Theme.ACCENT_HOVER);
            }
            cy += ITEM_HEIGHT;
        }
    }

    /** Returns true if an item was clicked (action run) or inside menu bounds. */
    boolean mouseClicked(double mx, double my) {
        if (!this.contains(mx, my)) {
            return false;
        }
        int cy = this.y + PAD_Y;
        for (Item item : this.items) {
            if (item.separator) {
                cy += SEPARATOR_HEIGHT;
                continue;
            }
            if (Theme.hit(mx, my, this.x + 2, cy, this.width - 4, ITEM_HEIGHT)) {
                if (item.enabled && item.action != null) {
                    item.action.run();
                }
                return true;
            }
            cy += ITEM_HEIGHT;
        }
        return true;
    }
}
