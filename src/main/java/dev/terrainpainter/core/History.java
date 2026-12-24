/*
 * Decompiled with CFR 0.152.
 */
package dev.terrainpainter.core;

import dev.terrainpainter.core.Edit;
import dev.terrainpainter.core.TerrainMap;
import java.util.ArrayDeque;
import java.util.Deque;

public final class History {
    private static final int MAX_EDITS = 64;
    private static final long MAX_CELLS = 3000000L;
    private final Deque<Edit> undo = new ArrayDeque<Edit>();
    private final Deque<Edit> redo = new ArrayDeque<Edit>();
    private long undoCells;

    public void push(Edit edit) {
        if (edit == null || edit.size() == 0) {
            return;
        }
        this.undo.addLast(edit);
        this.undoCells += (long)edit.cost();
        this.redo.clear();
        while (this.undo.size() > 1 && (this.undo.size() > 64 || this.undoCells > 3000000L)) {
            this.undoCells -= (long)this.undo.removeFirst().cost();
        }
    }

    public boolean undo(TerrainMap map) {
        Edit e = this.undo.pollLast();
        if (e == null) {
            return false;
        }
        this.undoCells -= (long)e.cost();
        e.apply(map, false);
        this.redo.addLast(e);
        return true;
    }

    public boolean redo(TerrainMap map) {
        Edit e = this.redo.pollLast();
        if (e == null) {
            return false;
        }
        e.apply(map, true);
        this.undo.addLast(e);
        this.undoCells += (long)e.cost();
        return true;
    }

    public boolean canUndo() {
        return !this.undo.isEmpty();
    }

    public boolean canRedo() {
        return !this.redo.isEmpty();
    }

    public void clear() {
        this.undo.clear();
        this.redo.clear();
        this.undoCells = 0L;
    }
}

