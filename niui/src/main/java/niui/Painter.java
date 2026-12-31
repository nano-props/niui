package niui;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import niui.Layout.Rect;
import niui.icons.Icon;

/// Measures text and records drawing commands for the host.
final class Painter {
    // Reserves the background command before laying out the children.
    private static final Cmd.Box EMPTY_BOX = new Cmd.Box(0, 0, 0, 0, 0, 0, 0, 0);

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
        if (width <= 0) return "";
        if (this.measure(text, size, bold).width() <= width) return text;
        if (this.measure("…", size, bold).width() > width) return "";
        var breaks = BreakIterator.getCharacterInstance();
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

    /// Finds the last break that fits using measured glyph advances.
    List<String> wrap(String text, float width, float size, boolean bold) {
        if (width <= 0) return List.of();
        var lines = new ArrayList<String>();
        var words = BreakIterator.getLineInstance();
        var characters = BreakIterator.getCharacterInstance();
        for (var paragraph : text.split("\\R", -1)) {
            if (this.measure(paragraph, size, bold).width() <= width) {
                lines.add(paragraph);
                continue;
            }
            words.setText(paragraph);
            characters.setText(paragraph);
            for (int start = 0; start < paragraph.length(); ) {
                int end = start;
                for (var next = characters.following(start); next != BreakIterator.DONE; next = characters.next()) {
                    if (this.measure(paragraph.substring(start, next).stripTrailing(), size, bold).width() > width) break;
                    end = next;
                }
                if (end == start) {
                    end = characters.following(start);
                } else if (!words.isBoundary(end)) {
                    var wordEnd = words.preceding(end);
                    if (wordEnd > start) end = wordEnd;
                }
                lines.add(paragraph.substring(start, end).stripTrailing());
                start = end;
                while (start < paragraph.length() && Character.isWhitespace(paragraph.charAt(start))) start++;
            }
        }
        return lines;
    }

    void text(Rect r, String text, float size, boolean bold, int color, float ascent, boolean live) {
        this.commands.add(new Cmd.Text(r.x(), r.y(), r.w(), r.h(), text, size, bold, color, r.y() + ascent, live));
    }

    Rect container(ContainerStyle style, Supplier<Rect> layout) {
        var index = this.commands.size();
        this.commands.add(EMPTY_BOX);
        var r = layout.get();
        this.commands.set(index, new Cmd.Box(r.x(), r.y(), r.w(), r.h(), style.radius(),
                style.background(), style.border(), style.border() == 0 ? 0 : 1));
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
            case Cmd.Glyph(var x, var y, var size, var icon, var color, var turns) ->
                new Cmd.Glyph(x, y, size, icon, alpha(color, opacity), turns);
            case Cmd.Image(var x, var y, var w, var h, var bitmap, var alpha) ->
                new Cmd.Image(x, y, w, h, bitmap, alpha * opacity);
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
        var reference = this.fonts.measure("Hg", size, bold);
        var baseline = (r.h() + reference.ascent() - reference.descent()) / 2;
        if (m.height() <= r.h()) baseline = Math.clamp(baseline, m.ascent(), Math.max(m.ascent(), r.h() - m.descent()));
        else baseline = (r.h() + m.ascent() - m.descent()) / 2;
        var y = r.y() + baseline - m.ascent();
        this.commands.add(new Cmd.Text(x, y, m.width(), m.height(), s, size, bold, color, r.y() + baseline, false));
    }

    void icon(Rect r, Icon icon, int color) {
        this.icon(r, icon, color, 0);
    }

    void image(Rect bounds, Bitmap bitmap) {
        if (bounds.w() == 0 || bounds.h() == 0) return;
        var scale = Math.min(bounds.w() / bitmap.width(), bounds.h() / bitmap.height());
        var width = bitmap.width() * scale;
        var height = bitmap.height() * scale;
        this.commands.add(new Cmd.Image(bounds.x() + (bounds.w() - width) / 2,
                bounds.y() + (bounds.h() - height) / 2, width, height, bitmap, 1));
    }

    void icon(Rect r, Icon icon, int color, double turns) {
        var side = Math.min(r.w(), r.h());
        if (side <= 0) return;
        this.commands.add(new Cmd.Glyph(r.x() + (r.w() - side) / 2, r.y() + (r.h() - side) / 2,
                side, icon, color, turns));
    }

    void outline(Rect r, float radius, int fill, int border, float borderWidth) {
        this.commands.add(new Cmd.Box(r.x(), r.y(), r.w(), r.h(), radius, fill, border, borderWidth));
    }

    void fill(Rect r, float radius, int color) {
        this.outline(r, radius, color, 0, 0);
    }
}
