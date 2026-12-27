package niui;

import java.util.ArrayDeque;
import java.util.function.IntConsumer;

/// Computes widget bounds in logical pixels.
final class Layout {
    record Rect(float x, float y, float w, float h) {
        boolean contains(float px, float py) {
            return px >= this.x && py >= this.y && px < this.x + this.w && py < this.y + this.h;
        }

        Rect inset(float amount) {
            return new Rect(this.x + amount, this.y + amount, this.w - 2 * amount, this.h - 2 * amount);
        }

        Rect intersect(Rect other) {
            var left = Math.max(this.x, other.x);
            var top = Math.max(this.y, other.y);
            return new Rect(left, top, Math.max(0, Math.min(this.x + this.w, other.x + other.w) - left),
                    Math.max(0, Math.min(this.y + this.h, other.y + other.h) - top));
        }
    }

    /// A column or row being filled. Children are placed at its cursor.
    private static final class Box {
        final float x, y, innerWidth, gap;
        final boolean row;
        float cursor, used, cross;

        Box(float x, float y, float innerWidth, float gap, boolean row) {
            this.x = x;
            this.y = y;
            this.innerWidth = innerWidth;
            this.gap = gap;
            this.row = row;
        }

        float nextX() { return this.row ? this.x + this.cursor : this.x; }
        float nextY() { return this.row ? this.y : this.y + this.cursor; }

        void advance(float w, float h) {
            this.used = this.cursor + (this.row ? w : h);
            this.cursor = this.used + this.gap;
            this.cross = Math.max(this.cross, this.row ? h : w);
        }

        float width() { return this.row ? this.used : this.cross; }
        float height() { return this.row ? this.cross : this.used; }
    }

    private final ArrayDeque<Box> boxes = new ArrayDeque<>();
    private float width, height;

    void begin(float width, float height) {
        this.width = width;
        this.height = height;
        this.boxes.clear();
        this.boxes.push(new Box(0, 0, width, 0, false));
    }

    float width() { return this.width; }

    float height() { return this.height; }

    float availableWidth() {
        var box = this.boxes.getFirst();
        return Math.max(0, box.innerWidth - (box.row ? box.cursor : 0));
    }

    Rect place(float w, float h) {
        var box = this.boxes.getFirst();
        var r = new Rect(box.nextX(), box.nextY(), w, h);
        box.advance(w, h);
        return r;
    }

    private Box nest(Box box, Runnable body) {
        this.boxes.push(box);
        try {
            body.run();
        } finally {
            this.boxes.pop();
        }
        return box;
    }

    /// A card of the given width, centered horizontally at the top level.
    Rect card(float w, Runnable body) {
        var parent = this.boxes.getFirst();
        var topLevel = this.boxes.size() == 1;
        w = Math.clamp(w, 0, Math.max(0, this.availableWidth() - (topLevel ? 32 : 0)));
        var x = topLevel ? (this.width - w) / 2 : parent.nextX();
        var margin = topLevel ? 32 : 0;
        var y = parent.nextY() + margin;
        final float pad = 20;
        var box = this.nest(new Box(x + pad, y + pad, Math.max(0, w - 2 * pad), 12, false), body);
        var h = box.height() + 2 * pad;
        parent.advance(w, margin + h);
        return new Rect(x, y, w, h);
    }

    /// Places children side by side.
    void row(float gap, Runnable body) {
        var parent = this.boxes.getFirst();
        var box = this.nest(new Box(parent.nextX(), parent.nextY(), this.availableWidth(), gap, true), body);
        parent.advance(box.width(), box.height());
    }

    /// Stacks children in a column that reserves the given width in its parent.
    void column(float width, float gap, Runnable body) {
        var parent = this.boxes.getFirst();
        var w = Math.clamp(width, 0, this.availableWidth());
        var box = this.nest(new Box(parent.nextX(), parent.nextY(), w, gap, false), body);
        parent.advance(w, box.height());
    }

    /// Adds a spacer along the current layout axis.
    void space(float size) {
        var row = this.boxes.getFirst().row;
        this.place(row ? size : 0, row ? 0 : size);
    }

    float scrollContent(Rect bounds, float offset, Runnable body) {
        return this.nest(new Box(bounds.x(), bounds.y() - offset, bounds.w(), 4, false), body).height();
    }

    void virtualRows(Rect bounds, Rect visible, float offset, float rowHeight, int count, IntConsumer row) {
        if (visible.w() <= 0 || visible.h() <= 0) return;
        var visibleStart = (double) visible.y() - bounds.y() + offset;
        var first = Math.min(count, (int) Math.floor(visibleStart / rowHeight));
        var last = Math.min(count, (int) Math.ceil((visibleStart + visible.h()) / rowHeight));
        for (var index = first; index < last; index++) {
            var y = bounds.y() + (float) (index * (double) rowHeight - offset);
            var current = index;
            this.nest(new Box(bounds.x(), y, bounds.w(), 0, false), () -> row.accept(current));
        }
    }

    Rect floatingCard(float x, float y, float width, Runnable body) {
        var box = this.nest(new Box(x + 20, y + 20, Math.max(0, width - 40), 10, false), body);
        return new Rect(x, y, width, box.height() + 40);
    }

    void overlay(Rect bounds, float gap, Runnable body) {
        this.nest(new Box(bounds.x(), bounds.y(), bounds.w(), gap, false), body);
    }
}
