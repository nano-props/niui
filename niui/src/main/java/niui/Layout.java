package niui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.function.IntConsumer;
import org.jspecify.annotations.Nullable;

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

    private record Measurement(float fixed, double weight, int count, float cross, List<Float> childCrossSizes) {}

    /// A column or row being filled. Children are placed at its cursor.
    private static final class Box {
        final float x, y, innerWidth, gap;
        final boolean row;
        float cursor, used, cross;
        @Nullable Object measuredKey;
        @Nullable Measurement previous;
        boolean distribute;
        float innerHeight = Float.NaN;
        Container.Alignment alignment = Container.Alignment.START;
        float fixed;
        double weights;
        int count;
        @Nullable List<Float> childCrossSizes;

        Box(float x, float y, float innerWidth, float gap, boolean row) {
            this.x = x;
            this.y = y;
            this.innerWidth = innerWidth;
            this.gap = gap;
            this.row = row;
        }

        float nextX() { return this.x + (this.row ? this.cursor : this.crossOffset()); }
        float nextY() { return this.y + (this.row ? this.crossOffset() : this.cursor); }

        private float crossOffset() {
            if (this.alignment == Container.Alignment.START || this.previous == null
                    || this.count >= this.previous.childCrossSizes().size()) return 0;
            var extent = this.row ? this.innerHeight : this.innerWidth;
            if (Float.isNaN(extent)) extent = this.previous.cross();
            var delta = Math.max(0, extent - this.previous.childCrossSizes().get(this.count));
            return this.alignment == Container.Alignment.CENTER ? delta / 2 : delta;
        }

        void advance(float w, float h, float weight) {
            this.used = this.cursor + (this.row ? w : h);
            this.cursor = this.used + this.gap;
            this.cross = Math.max(this.cross, this.row ? h : w);
            if (this.measuredKey != null) {
                if (weight > 0) this.weights += weight;
                else this.fixed += this.row ? w : h;
                this.count++;
                if (this.childCrossSizes != null) this.childCrossSizes.add(this.row ? h : w);
            }
        }

        float width() { return this.row ? this.used : this.cross; }
        float height() { return this.row ? this.cross : this.used; }
    }

    private final ArrayDeque<Box> boxes = new ArrayDeque<>();
    private final HashMap<Object, Measurement> measurements = new HashMap<>();
    private final HashSet<Object> seen = new HashSet<>();
    private boolean changed;
    private float width, height;

    void begin(float width, float height) {
        this.width = width;
        this.height = height;
        this.boxes.clear();
        this.seen.clear();
        this.changed = false;
        var root = new Box(0, 0, width, 0, false);
        root.innerHeight = height;
        root.measuredKey = Layout.class;
        root.previous = this.measurements.get(Layout.class);
        root.distribute = true;
        this.boxes.push(root);
    }

    float width() { return this.width; }

    float height() { return this.height; }

    float availableWidth() {
        var box = this.boxes.getFirst();
        if (!box.row) return box.innerWidth;
        var consumed = box.distribute ? box.fixed + box.count * box.gap : box.cursor;
        return Math.max(0, box.innerWidth - consumed);
    }

    Rect place(float w, float h) {
        return this.place(w, h, 0, 0);
    }

    Rect placeFillWidth(float height) {
        var parent = this.boxes.getFirst();
        if (parent.row && parent.distribute) return this.place(this.childWidth(Float.NaN, 1), height, 1, 0);
        return this.place(this.availableWidth(), height);
    }

    Rect place(float w, float h, float widthWeight, float heightWeight) {
        var box = this.boxes.getFirst();
        var r = new Rect(box.nextX(), box.nextY(), w, h);
        box.advance(w, h, box.row ? widthWeight : heightWeight);
        return r;
    }

    float childWidth(float width, float weight) {
        var parent = this.boxes.getFirst();
        if (parent.row && weight > 0) return share(parent, parent.innerWidth, weight);
        var available = this.availableWidth();
        return Float.isNaN(width) ? available : Math.min(width, available);
    }

    float childHeight(float height, float weight) {
        if (weight == 0) return height;
        var parent = this.boxes.getFirst();
        if (Float.isNaN(parent.innerHeight)) return 0;
        return parent.row ? parent.innerHeight : share(parent, parent.innerHeight, weight);
    }

    private static float share(Box parent, float extent, float weight) {
        var measured = parent.previous;
        if (!parent.distribute || measured == null || measured.weight() == 0) return 0;
        var free = Math.max(0, extent - measured.fixed() - Math.max(0, measured.count() - 1) * parent.gap);
        return (float) (free * (weight / measured.weight()));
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

    Rect container(float width, ContainerStyle style, Runnable body) {
        return this.container(width, 0, style, null, Container.Alignment.START, body);
    }

    Rect container(float width, float weight, ContainerStyle style, @Nullable Object key, Container.Alignment alignment, Runnable body) {
        var parent = this.boxes.getFirst();
        var row = style.axis() == ContainerStyle.Axis.ROW;
        var fitWidth = Float.isNaN(width) && weight == 0 && row;
        var w = this.childWidth(width, weight);
        var padding = Math.min(style.padding(), w / 2);
        var x = parent.nextX();
        var y = parent.nextY();
        var box = new Box(x + padding, y + padding, w - 2 * padding, style.gap(), row);
        this.measure(box, key, row && !fitWidth, alignment, body);
        if (fitWidth) w = Math.min(w, box.width() + 2 * padding);
        var h = box.height() + 2 * padding;
        parent.advance(w, h, parent.row ? weight : 0);
        return new Rect(x, y, w, h);
    }

    void containerContent(Rect bounds, ContainerStyle style, Object key, Container.Alignment alignment, Runnable body) {
        var padding = Math.min(style.padding(), Math.min(bounds.w(), bounds.h()) / 2);
        var inner = bounds.inset(padding);
        var box = new Box(inner.x(), inner.y(), inner.w(), style.gap(), style.axis() == ContainerStyle.Axis.ROW);
        box.innerHeight = inner.h();
        this.measure(box, key, true, alignment, body);
    }

    private void measure(Box box, @Nullable Object key, boolean sized, Container.Alignment alignment, Runnable body) {
        if (key == null || !sized && alignment == Container.Alignment.START) {
            this.nest(box, body);
            return;
        }
        box.measuredKey = key;
        box.previous = this.measurements.get(key);
        box.distribute = sized;
        box.alignment = alignment;
        if (alignment != Container.Alignment.START) box.childCrossSizes = new ArrayList<>();
        this.nest(box, body);
        this.remember(box);
    }

    private void remember(Box box) {
        var key = box.measuredKey;
        if (key == null || box.weights == 0 && box.childCrossSizes == null && box.previous == null) return;
        // The next settling pass places children using these measurements before drawing or hit testing them.
        var measured = new Measurement(box.fixed, box.weights, box.count, box.childCrossSizes == null ? 0 : box.cross,
                box.childCrossSizes == null ? List.of() : List.copyOf(box.childCrossSizes));
        this.seen.add(key);
        this.measurements.put(key, measured);
        if (!measured.equals(box.previous)) this.changed = true;
    }

    boolean end() {
        this.remember(this.boxes.getFirst());
        this.measurements.keySet().retainAll(this.seen);
        return this.changed;
    }

    /// Adds a spacer along the current layout axis.
    void space(float size) {
        var row = this.boxes.getFirst().row;
        this.place(row ? size : 0, row ? 0 : size);
    }

    void spacer() {
        if (this.boxes.getFirst().row) this.place(this.childWidth(Float.NaN, 1), 0, 1, 0);
        else this.place(0, this.childHeight(Float.NaN, 1), 0, 1);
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

    Rect floatingContainer(float x, float y, float width, ContainerStyle style, Runnable body) {
        var padding = Math.min(style.padding(), width / 2);
        var box = this.nest(new Box(x + padding, y + padding, width - 2 * padding, style.gap(),
                style.axis() == ContainerStyle.Axis.ROW), body);
        return new Rect(x, y, width, box.height() + 2 * padding);
    }

    void overlay(Rect bounds, float gap, Runnable body) {
        this.nest(new Box(bounds.x(), bounds.y(), bounds.w(), gap, false), body);
    }
}
