package dev.terrainpainter.client.gui;

import dev.terrainpainter.TerrainPainterMod;
import dev.terrainpainter.client.EditorSession;
import dev.terrainpainter.core.ProjectIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

final class ProjectsScreen
extends BaseScreen {
    private static final int ROW = 22;
    private final EditorSession session = EditorSession.get();
    private final List<String> names = new ArrayList<>();
    private String name = "my_map";
    private String status = "";
    private String pendingDelete;
    private int page;

    ProjectsScreen(Screen parent) {
        super(parent, "Projects");
    }

    private static Path file(String name) {
        return EditorSession.projectsDir().resolve(name + ".tpm");
    }

    private void scan() {
        this.names.clear();
        Path dir = EditorSession.projectsDir();
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> files = Files.list(dir)) {
            files.map(p -> p.getFileName().toString())
                 .filter(n -> n.endsWith(".tpm"))
                 .map(n -> n.substring(0, n.length() - 4))
                 .sorted()
                 .forEach(this.names::add);
        }
        catch (IOException e) {
            this.fail("Could not list projects", e);
        }
    }

    private void fail(String message, Exception e) {
        TerrainPainterMod.LOGGER.error(message, (Throwable)e);
        this.status = message;
    }

    @Override
    protected void init() {
        this.scan();
        int barY = Theme.TOOLBAR_HEIGHT + 8;
        int fieldW = Math.max(80, this.width - 134);
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, 8, barY, fieldW, 18, Text.literal("Name"));
        field.setMaxLength(40);
        field.setText(this.name);
        field.setPlaceholder(Text.literal("Project name"));
        field.setChangedListener(text -> this.name = text);
        this.addDrawableChild(field);
        this.accentButton("Save", this.width - 120, barY, 54, this::save);
        this.button("Back", this.width - 62, barY, 54, this::close);

        int listTop = barY + 26;
        int perPage = Math.max(1, (this.height - listTop - 26) / ROW);
        int pages = Math.max(1, (this.names.size() + perPage - 1) / perPage);
        this.page = Math.floorMod(this.page, pages);
        for (int i = this.page * perPage; i < Math.min(this.names.size(), (this.page + 1) * perPage); ++i) {
            String entry = this.names.get(i);
            int y = listTop + (i - this.page * perPage) * ROW;
            this.button(this.fit(entry, this.width - 96), 8, y, this.width - 80, () -> this.load(entry));
            if (entry.equals(this.pendingDelete)) {
                this.dangerButton("Sure?", this.width - 68, y, 60, () -> this.delete(entry));
            } else {
                this.button("Delete", this.width - 68, y, 60, () -> this.delete(entry));
            }
        }
        this.button("Page " + (this.page + 1) + "/" + pages, this.width - 76, this.height - 22, 68, () -> {
            ++this.page;
            this.clearAndInit();
        });
    }

    private void save() {
        String safe = this.name.trim().replaceAll("[^A-Za-z0-9_\\- ]", "_");
        if (safe.isEmpty()) {
            this.status = "Type a name first";
            return;
        }
        try {
            ProjectIO.save(file(safe), this.session.map, this.session.scatter);
            this.status = "Saved " + safe;
        }
        catch (IOException e) {
            this.fail("Save failed", e);
        }
        this.clearAndInit();
    }

    private void load(String entry) {
        try {
            this.session.load(file(entry));
            this.close();
        }
        catch (IOException e) {
            this.fail("Could not load " + entry, e);
        }
    }

    private void delete(String entry) {
        if (!entry.equals(this.pendingDelete)) {
            this.pendingDelete = entry;
        } else {
            try {
                Files.deleteIfExists(file(entry));
                this.status = "Deleted " + entry;
            }
            catch (IOException e) {
                this.fail("Delete failed", e);
            }
            this.pendingDelete = null;
        }
        this.clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        this.drawHeader(context, "Projects  (" + this.names.size() + ")");
        if (this.names.isEmpty()) {
            Theme.text(context, this.textRenderer, "No saved projects yet.", 8, Theme.TOOLBAR_HEIGHT + 42, Theme.TEXT_MUTED);
        }
        if (!this.status.isEmpty()) {
            Theme.text(context, this.textRenderer, this.fit(this.status, this.width - 88), 8, this.height - 17, Theme.WARNING);
        }
        for (var child : this.children()) {
            if (child instanceof net.minecraft.client.gui.Drawable d) {
                d.render(context, mouseX, mouseY, delta);
            }
        }
    }
}
