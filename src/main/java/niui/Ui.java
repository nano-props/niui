package niui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/// The immediate-mode builder. [App#ui] calls its widget methods. Widgets lay out as they go and
/// return their result where they are written: `if (ui.button("OK", true)) ...`.
///
/// Widgets are identified by their order in the frame. A host calls [#begin], then the app, then
/// [#end], and draws [#commands()].
public final class Ui {
    public static final int BG = 0xFFF4F4F5, CARD = 0xFFFFFFFF, BORDER = 0xFFE4E4E7, FG = 0xFF18181B,
            MUTED = 0xFF71717A, ACCENT = 0xFF2563EB, ACCENT_HOVER = 0xFF1D4ED8, ACCENT_DOWN = 0xFF1E40AF,
            HOVER = 0xFFF4F4F5, DOWN = 0xFFE4E4E7, WHITE = 0xFFFFFFFF;

    private record Rect(float x, float y, float w, float h) {
        boolean contains(float px, float py) {
            return px >= this.x && py >= this.y && px < this.x + this.w && py < this.y + this.h;
        }
    }

    /// How the pointer relates to a widget in this pass.
    private record Hit(boolean hover, boolean held, boolean clicked) {}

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

    private final Fonts fonts;
    private final List<Cmd> cmds = new ArrayList<>();
    private final ArrayDeque<Box> boxes = new ArrayDeque<>();
    private Input input = new Input();
    private float width, height;
    private int nextId, active = -1;
    private boolean changed;
    private Stats stats = Stats.NONE;
    /// Tints every redrawn area, to show what each frame repaints.
    public boolean paintFlashing;

    public Ui(Fonts fonts) {
        this.fonts = fonts;
    }

    // Host API.

    public void begin(Input input, float width, float height) {
        this.input = input;
        this.width = width;
        this.height = height;
        this.cmds.clear();
        this.boxes.clear();
        this.boxes.push(new Box(0, 0, width, 0, false));
        this.nextId = 0;
        this.changed = false;
    }

    /// Ends a build pass. Returns true if a widget changed state, so the interface must be built again.
    public boolean end() {
        if (this.input.released) this.active = -1;
        return this.changed;
    }

    public List<Cmd> commands() { return this.cmds; }

    public void stats(Stats stats) { this.stats = stats; }

    public Stats stats() { return this.stats; }

    // Layout.

    private Rect place(float w, float h) {
        var box = this.boxes.getFirst();
        var r = new Rect(box.nextX(), box.nextY(), w, h);
        box.advance(w, h);
        return r;
    }

    private Box nest(Box box, Runnable body) {
        this.boxes.push(box);
        body.run();
        this.boxes.pop();
        return box;
    }

    /// A white card of the given width. At the top level it is centered near the top of the
    /// window. Its children stack inside it.
    public void card(float w, Runnable body) {
        final float pad = 20;
        var parent = this.boxes.getFirst();
        var topLevel = this.boxes.size() == 1;
        var x = topLevel ? Math.max(16, (this.width - w) / 2) : parent.nextX();
        var y = topLevel ? 32 : parent.nextY();
        var background = this.cmds.size();
        this.cmds.add(null);
        var box = this.nest(new Box(x + pad, y + pad, w - 2 * pad, 12, false), body);
        var h = box.height() + 2 * pad;
        this.cmds.set(background, new Cmd.Box(x, y, w, h, 12, CARD, BORDER, 1));
        if (!topLevel) parent.advance(w, h);
    }

    /// Places children side by side.
    public void row(float gap, Runnable body) {
        var parent = this.boxes.getFirst();
        var box = this.nest(new Box(parent.nextX(), parent.nextY(), parent.innerWidth, gap, true), body);
        parent.advance(box.width(), box.height());
    }

    // Widgets.

    private void text(String s, float size, boolean bold, int color, boolean live) {
        var m = this.fonts.measure(s, size, bold);
        var r = this.place(m.width(), m.height());
        this.cmds.add(new Cmd.Text(r.x, r.y, m.width(), m.height(), s, size, bold, color, r.y + m.ascent(), live));
    }

    public void heading(String s) { this.text(s, 22, true, FG, false); }

    public void text(String s) { this.text(s, 13, false, MUTED, false); }

    /// Text that changes with every frame, such as frame statistics.
    public void liveText(String s) { this.text(s, 12, false, MUTED, true); }

    /// Text centered in `r` when `align` is 0.5, or starting at its left edge when it is 0.
    private void label(Rect r, float align, String s, float size, boolean bold, int color) {
        var m = this.fonts.measure(s, size, bold);
        var x = r.x + (r.w - m.width()) * align;
        var y = r.y + (r.h - m.height()) / 2;
        this.cmds.add(new Cmd.Text(x, y, m.width(), m.height(), s, size, bold, color, y + m.ascent(), false));
    }

    private Hit interact(Rect r) {
        var id = this.nextId++;
        var hover = r.contains(this.input.mouseX, this.input.mouseY);
        if (hover && this.input.pressed) this.active = id;
        var clicked = hover && this.input.released && this.active == id;
        if (clicked) this.changed = true;
        return new Hit(hover, hover && this.active == id && this.input.down, clicked);
    }

    public boolean button(String label, boolean primary) {
        var m = this.fonts.measure(label, 13, true);
        var r = this.place(m.width() + 32, 32);
        var hit = this.interact(r);
        var fill = primary
                ? (hit.held() ? ACCENT_DOWN : hit.hover() ? ACCENT_HOVER : ACCENT)
                : (hit.held() ? DOWN : hit.hover() ? HOVER : WHITE);
        this.cmds.add(new Cmd.Box(r.x, r.y, r.w, r.h, 6, fill, primary ? fill : BORDER, 1));
        this.label(r, 0.5f, label, 13, true, primary ? WHITE : FG);
        return hit.clicked();
    }

    /// Returns the new value.
    public boolean checkbox(String label, boolean value) {
        var m = this.fonts.measure(label, 13, false);
        var r = this.place(16 + 8 + m.width(), 20);
        var hit = this.interact(r);
        var on = hit.clicked() != value;
        var box = new Rect(r.x, r.y + 2, 16, 16);
        var fill = on ? (hit.hover() ? ACCENT_HOVER : ACCENT) : (hit.hover() ? HOVER : WHITE);
        this.cmds.add(new Cmd.Box(box.x, box.y, box.w, box.h, 4, fill, on ? fill : BORDER, 1));
        if (on) this.label(box, 0.5f, "✓", 12, true, WHITE);
        this.label(new Rect(r.x + 24, r.y, m.width(), r.h), 0, label, 13, false, FG);
        return on;
    }

    /// A bar as wide as its column, filled to `fraction`.
    public void progress(double fraction) {
        var w = this.boxes.getFirst().innerWidth;
        var r = this.place(w, 8);
        this.cmds.add(new Cmd.Box(r.x, r.y, w, 8, 4, BORDER, 0, 0));
        var f = (float) Math.clamp(fraction, 0, 1);
        if (f > 0) this.cmds.add(new Cmd.Box(r.x, r.y, Math.max(8, w * f), 8, 4, ACCENT, 0, 0));
    }
}
