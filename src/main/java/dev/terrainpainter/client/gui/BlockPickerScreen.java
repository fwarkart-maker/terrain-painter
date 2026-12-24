package dev.terrainpainter.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.block.Block;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

final class BlockPickerScreen
extends BaseScreen {
    private static final int CELL = 22;
    private static final int TOP = Theme.TOOLBAR_HEIGHT + 30;
    private final Consumer<String> onPick;
    private final List<Choice> all = new ArrayList<>();
    private final List<Choice> shown = new ArrayList<>();
    private String query = "";
    private int page;
    private int columns;
    private int rows;
    private int left;

    BlockPickerScreen(Screen parent, Consumer<String> onPick) {
        super(parent, "Choose Block");
        this.onPick = onPick;
        for (Block block : Registries.BLOCK) {
            if (block.getDefaultState().isAir()) {
                continue;
            }
            Item item = block.asItem();
            this.all.add(new Choice(
                    Registries.BLOCK.getId(block).toString(),
                    block.getName().getString(),
                    item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item)));
        }
    }

    @Override
    protected void init() {
        this.columns = Math.max(1, (this.width - 12) / CELL);
        this.rows = Math.max(1, (this.height - TOP - 28) / CELL);
        this.left = (this.width - this.columns * CELL) / 2;

        TextFieldWidget search = new TextFieldWidget(this.textRenderer, 8, Theme.TOOLBAR_HEIGHT + 6, Math.max(80, this.width - 78), 18, Text.literal("Search"));
        search.setMaxLength(60);
        search.setText(this.query);
        search.setPlaceholder(Text.literal("Search blocks..."));
        search.setChangedListener(text -> {
            this.query = text;
            this.page = 0;
            this.filter();
        });
        this.addDrawableChild(search);
        this.button("Cancel", this.width - 64, 3, 58, this::close);
        this.button("< Prev", 6, this.height - 22, 60, () -> this.turn(-1));
        this.button("Next >", this.width - 66, this.height - 22, 60, () -> this.turn(1));
        this.filter();
    }

    private void filter() {
        String needle = this.query.toLowerCase(Locale.ROOT).trim();
        this.shown.clear();
        for (Choice c : this.all) {
            if (!c.id.contains(needle) && !c.name.toLowerCase(Locale.ROOT).contains(needle)) {
                continue;
            }
            this.shown.add(c);
        }
    }

    private int pages() {
        return Math.max(1, (this.shown.size() + this.columns * this.rows - 1) / (this.columns * this.rows));
    }

    private void turn(int by) {
        this.page = Math.floorMod(this.page + by, this.pages());
    }

    private Choice at(double mouseX, double mouseY) {
        if (mouseX < (double)this.left || mouseY < (double)TOP) {
            return null;
        }
        int column = (int)(mouseX - (double)this.left) / CELL;
        int row = (int)(mouseY - (double)TOP) / CELL;
        if (column >= this.columns || row >= this.rows) {
            return null;
        }
        int i = this.page * this.columns * this.rows + row * this.columns + column;
        return i < this.shown.size() ? this.shown.get(i) : null;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        this.drawHeader(context, "Choose Block  (" + this.shown.size() + ")");

        Choice hovered = this.at(mouseX, mouseY);
        int first = this.page * this.columns * this.rows;
        for (int i = first; i < Math.min(this.shown.size(), first + this.columns * this.rows); ++i) {
            Choice c = this.shown.get(i);
            int x = this.left + (i - first) % this.columns * CELL;
            int y = TOP + (i - first) / this.columns * CELL;
            boolean isHov = c == hovered;
            Theme.softRect(context, x + 1, y + 1, CELL - 2, CELL - 2,
                    isHov ? Theme.ACCENT_SOFT : Theme.BG_SURFACE,
                    isHov ? Theme.ACCENT : Theme.BORDER);
            if (c.icon.isEmpty()) {
                context.fill(x + 4, y + 4, x + CELL - 4, y + CELL - 4, 0xFF000000 | BlockColors.rgb(c.id));
            } else {
                context.drawItem(c.icon, x + 3, y + 3);
            }
        }
        String footer = hovered != null ? hovered.name + "  (" + hovered.id + ")" : "Page " + (this.page + 1) + "/" + this.pages();
        Theme.textCentered(context, this.textRenderer, this.fit(footer, this.width - 148), this.width / 2, this.height - 17, hovered != null ? Theme.TEXT : Theme.TEXT_MUTED);
        for (var child : this.children()) {
            if (child instanceof Drawable d) {
                d.render(context, mouseX, mouseY, delta);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Choice c = this.at(mouseX, mouseY);
        if (c != null) {
            this.onPick.accept(c.id);
            this.close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical != 0.0) {
            this.turn(vertical > 0.0 ? -1 : 1);
        }
        return true;
    }

    private record Choice(String id, String name, ItemStack icon) {
    }
}
