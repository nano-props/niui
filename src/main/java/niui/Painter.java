package niui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import niui.Layout.Rect;

/// Measures text and records drawing commands for the host.
final class Painter {
    private final Fonts fonts;
    private final List<Cmd> commands = new ArrayList<>();
    private Theme theme = Theme.LIGHT;

    Painter(Fonts fonts) {
        this.fonts = fonts;
    }

    void begin() { this.commands.clear(); }

    List<Cmd> commands() { return this.commands; }

    Theme theme() { return this.theme; }

    void theme(Theme theme) { this.theme = Objects.requireNonNull(theme); }

    Fonts.Metrics measure(String text, float size, boolean bold) {
        return this.fonts.measure(text, size, bold);
    }

    Fonts fonts() { return this.fonts; }

    String fit(String text, float width, float size, boolean bold) {
        if (this.measure(text, size, bold).width() <= width) return text;
        if (this.measure("…", size, bold).width() > width) return "";
        var breaks = java.text.BreakIterator.getCharacterInstance();
        breaks.setText(text);
        var low = 0;
        var high = text.length() - 1;
        while (low < high) {
            var mid = low + (high - low + 1) / 2;
            var end = breaks.isBoundary(mid) ? mid : breaks.preceding(mid);
            if (this.measure(text.substring(0, end) + "…", size, bold).width() <= width) low = mid;
            else high = mid - 1;
        }
        var end = breaks.isBoundary(low) ? low : breaks.preceding(low);
        return text.substring(0, end) + "…";
    }

    void text(Rect r, String text, float size, boolean bold, int color, float ascent, boolean live) {
        this.commands.add(new Cmd.Text(r.x(), r.y(), r.w(), r.h(), text, size, bold, color, r.y() + ascent, live));
    }

    Rect card(Supplier<Rect> layout) {
        var index = this.commands.size();
        this.commands.add(null);
        var r = layout.get();
        this.commands.set(index, new Cmd.Box(r.x(), r.y(), r.w(), r.h(), 12,
                this.theme.surface(), this.theme.border(), 1));
        return r;
    }

    void clip(Rect bounds, Runnable body) {
        var start = this.commands.size();
        body.run();
        for (var i = start; i < this.commands.size(); i++) {
            var command = this.commands.get(i);
            this.commands.set(i, new Cmd.Clipped(bounds.x(), bounds.y(), bounds.w(), bounds.h(), command));
        }
    }

    List<Cmd> capture(Runnable body) {
        var start = this.commands.size();
        body.run();
        var captured = this.commands.subList(start, this.commands.size());
        var frame = List.copyOf(captured);
        captured.clear();
        return frame;
    }

    void paint(List<Cmd> layer, double opacity) {
        if (opacity >= 1) this.commands.addAll(layer);
        else if (opacity > 0) {
            for (var command : layer) this.commands.add(fade(command, opacity));
        }
    }

    private static Cmd fade(Cmd command, double opacity) {
        return switch (command) {
            case Cmd.Box(var x, var y, var w, var h, var radius, var fill, var border, var width) ->
                new Cmd.Box(x, y, w, h, radius, alpha(fill, opacity), alpha(border, opacity), width);
            case Cmd.Text(var x, var y, var w, var h, var s, var size, var bold, var color, var baseline, var live) ->
                new Cmd.Text(x, y, w, h, s, size, bold, alpha(color, opacity), baseline, live);
            case Cmd.Clipped(var x, var y, var w, var h, var content) ->
                new Cmd.Clipped(x, y, w, h, fade(content, opacity));
        };
    }

    private static int alpha(int color, double opacity) {
        return color & 0x00FFFFFF | (int) Math.round((color >>> 24) * opacity) << 24;
    }

    void label(Rect r, float align, String s, float size, boolean bold, int color) {
        var m = this.fonts.measure(s, size, bold);
        var x = r.x() + (r.w() - m.width()) * align;
        var y = r.y() + (r.h() - m.height()) / 2;
        this.commands.add(new Cmd.Text(x, y, m.width(), m.height(), s, size, bold, color, y + m.ascent(), false));
    }

    void outline(Rect r, float radius, int fill, int border, float borderWidth) {
        this.commands.add(new Cmd.Box(r.x(), r.y(), r.w(), r.h(), radius, fill, border, borderWidth));
    }

    void fill(Rect r, float radius, int color) {
        this.outline(r, radius, color, 0, 0);
    }
}
