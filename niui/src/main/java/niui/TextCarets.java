package niui;

import java.text.Bidi;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/// The visual order of the grapheme boundaries in a shaped line.
final class TextCarets {
    record Stop(int index, boolean secondary, float x) {}
    record Span(float x, float end) {}
    private record Boundary(Stop primary, Stop secondary) {
        int index() { return this.primary.index(); }
    }
    private record Glyph(Stop start, Stop end) {
        Stop left() { return this.start.x() <= this.end.x() ? this.start : this.end; }
        Stop right() { return this.start.x() <= this.end.x() ? this.end : this.start; }
        float advance() { return this.end.x() - this.start.x(); }
    }
    private record Selection(List<Span> spans, Stop left, Stop right) {}

    private final Fonts fonts;
    private final String text;
    private final float size;
    private final List<Boundary> boundaries = new ArrayList<>();
    private @Nullable Bidi bidi;
    private @Nullable Selection selection;
    private int selectionStart = -1, selectionEnd;
    private final List<Stop> stops = new ArrayList<>();

    TextCarets(Fonts fonts, String text, float size) {
        this.fonts = fonts;
        this.text = text;
        this.size = size;
        var breaks = BreakIterator.getCharacterInstance();
        breaks.setText(text);
        for (var index = breaks.first(); index != BreakIterator.DONE; index = breaks.next()) {
            var offsets = fonts.caretOffsets(text, size, index);
            var primary = new Stop(index, false, offsets.primary());
            var secondary = offsets.secondary() == offsets.primary()
                    ? primary : new Stop(index, true, offsets.secondary());
            this.boundaries.add(new Boundary(primary, secondary));
            this.stops.add(primary);
            if (secondary != primary) this.stops.add(secondary);
        }
        this.stops.sort(Comparator.comparingDouble(Stop::x));
    }

    boolean matches(Fonts fonts, float size) {
        return this.fonts == fonts && this.size == size;
    }

    Stop move(Stop current, boolean right) {
        var x = current.x();
        var index = right ? this.lowerBound(Math.nextUp(x)) : this.lowerBound(x) - 1;
        if (index < 0 || index >= this.stops.size()) return current;
        var target = this.stops.get(index).x();
        return this.at(target, target + (x - target) / 4, current.index());
    }

    Stop nearest(float x) {
        var upper = this.lowerBound(x);
        var nearest = upper == this.stops.size() ? upper - 1 : upper;
        if (upper > 0 && upper < this.stops.size()
                && x - this.stops.get(upper - 1).x() <= this.stops.get(upper).x() - x) {
            nearest = upper - 1;
        }
        var stop = this.stops.get(nearest);
        return this.at(stop.x(), x, stop.index());
    }

    List<Span> selection(int start, int end) {
        return this.selectionGeometry(start, end).spans();
    }

    Stop selectionEdge(int start, int end, boolean right) {
        var geometry = this.selectionGeometry(start, end);
        return right ? geometry.right() : geometry.left();
    }

    private Selection selectionGeometry(int start, int end) {
        if (this.selection != null && start == this.selectionStart && end == this.selectionEnd) return this.selection;
        var spans = new ArrayList<Span>();
        var first = this.logicalBoundaryIndex(start);
        var left = this.boundaries.get(first).primary();
        var right = this.boundaries.get(this.logicalBoundaryIndex(end)).primary();
        for (var i = first + 1; i < this.boundaries.size(); i++) {
            var a = this.boundaries.get(i - 1);
            var b = this.boundaries.get(i);
            if (b.index() > end) break;
            var glyph = this.glyph(a, b);
            if (glyph.advance() == 0) continue;
            var glyphLeft = glyph.left();
            var glyphRight = glyph.right();
            if (spans.isEmpty() || glyphLeft.x() < left.x()) left = glyphLeft;
            if (spans.isEmpty() || glyphRight.x() > right.x()) right = glyphRight;
            spans.add(new Span(glyphLeft.x(), glyphRight.x()));
        }
        spans.sort(Comparator.comparingDouble(Span::x));
        var merged = new ArrayList<Span>();
        for (var span : spans) {
            if (!merged.isEmpty() && span.x() <= merged.getLast().end()) {
                var previous = merged.removeLast();
                merged.add(new Span(previous.x(), Math.max(previous.end(), span.end())));
            } else {
                merged.add(span);
            }
        }
        this.selectionStart = start;
        this.selectionEnd = end;
        this.selection = new Selection(merged, left, right);
        return this.selection;
    }

    private Glyph glyph(Boundary a, Boundary b) {
        var best = new Glyph(a.primary(), b.primary());
        if (a.primary() == a.secondary() && b.primary() == b.secondary()) return best;
        // A split boundary can have equidistant positions on opposite sides of a grapheme.
        if (this.bidi == null) this.bidi = new Bidi(this.text, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT);
        var direction = (this.bidi.getLevelAt(a.index()) & 1) == 0 ? 1 : -1;
        if (a.primary() != a.secondary()) best = closer(best, a.secondary(), b.primary(), direction);
        if (b.primary() != b.secondary()) best = closer(best, a.primary(), b.secondary(), direction);
        if (a.primary() != a.secondary() && b.primary() != b.secondary()) {
            best = closer(best, a.secondary(), b.secondary(), direction);
        }
        return best;
    }

    private static Glyph closer(Glyph best, Stop a, Stop b, int direction) {
        var advance = (b.x() - a.x()) * direction;
        var previous = best.advance() * direction;
        return advance > 0 && (previous <= 0 || advance < previous) ? new Glyph(a, b) : best;
    }

    private int logicalBoundaryIndex(int index) {
        var low = 0;
        var high = this.boundaries.size() - 1;
        while (low < high) {
            var mid = (low + high) >>> 1;
            if (this.boundaries.get(mid).index() < index) low = mid + 1;
            else high = mid;
        }
        return low;
    }

    private Stop at(float x, float probe, int from) {
        var start = this.lowerBound(x);
        var end = this.lowerBound(Math.nextUp(x));
        var best = this.stops.get(start);
        if (end - start == 1) return best;
        // At a run boundary, prefer the logical index approached from the current side.
        var preferred = this.fonts.textIndex(this.text, this.size, probe);
        for (var i = start; i < end; i++) {
            var stop = this.stops.get(i);
            if (stop.index() == preferred) return stop;
            if (Math.abs(stop.index() - from) < Math.abs(best.index() - from)) best = stop;
        }
        return best;
    }

    private int lowerBound(float x) {
        var low = 0;
        var high = this.stops.size();
        while (low < high) {
            var mid = (low + high) >>> 1;
            if (this.stops.get(mid).x() < x) low = mid + 1;
            else high = mid;
        }
        return low;
    }
}
