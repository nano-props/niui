package niui.mac;

import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_DOUBLE;
import static niui.mac.Mac.NULL;
import static niui.mac.Mac.fail;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import niui.Cmd;
import niui.Fonts;
import org.jspecify.annotations.Nullable;

/// Text through CoreText: macOS provides the system font, shaping and font fallback (CJK, emoji).
/// Each line is shaped once and cached; CoreGraphics draws it, with its own glyph cache.
final class MacText implements Fonts, AutoCloseable {
    private static final int UTF8 = 0x08000100;
    private static final int UI_FONT_SYSTEM = 2, UI_FONT_EMPHASIZED = 3;
    private static final int MAX_LINES = 1024;
    // Bitmap glyphs and antialiasing can extend past CoreText's reported image bounds.
    private static final int GLYPH_PAD = 2;

    /// A shaped `CTLine`, released when the cache is cleared.
    static final class Line {
        private final MemorySegment ref;
        private final Metrics metrics;
        private Mac.@Nullable Rect ink;

        Line(MemorySegment ref, Metrics metrics) {
            this.ref = ref;
            this.metrics = metrics;
        }

        MemorySegment ref() { return this.ref; }

        Metrics metrics() { return this.metrics; }

        Mac.Rect ink() {
            if (this.ink == null) this.ink = Mac.callRect(Sym.CTLineGetImageBounds, this.ref, NULL);
            return this.ink;
        }
    }

    private record Key(String text, float size, boolean bold) {}

    private record Style(float size, boolean bold) {}

    private final Map<Key, Line> lines = new HashMap<>();
    private final Map<Style, MemorySegment> attributes = new HashMap<>();
    private final Arena scratch = Arena.ofConfined();
    private final MemorySegment secondaryOffset = this.scratch.allocate(JAVA_DOUBLE);

    @Override
    public void close() {
        try {
            this.clearLines();
            this.attributes.values().forEach(value -> Mac.run(Sym.CFRelease, value));
            this.attributes.clear();
        } finally {
            this.scratch.close();
        }
    }

    @Override
    public Metrics measure(String text, float size, boolean bold) {
        return this.line(text, size, bold).metrics();
    }

    /// Physical paint bounds, including glyph overhang and rasterization padding.
    Surface.Clip paintBounds(Cmd.Text text, double scale) {
        if (text.text().isEmpty() || text.color() >>> 24 == 0) return new Surface.Clip(0, 0, 0, 0);
        var ink = this.line(text.text(), text.size(), text.bold()).ink();
        // CoreText can return an empty rectangle for a line without ink.
        if (!(ink.width() > 0 && ink.height() > 0)) return new Surface.Clip(0, 0, 0, 0);
        var left = text.x() + ink.x();
        var bottom = text.baseline() - ink.y();
        return new Surface.Clip(
                (int) Math.floor(left * scale) - GLYPH_PAD,
                (int) Math.floor((bottom - ink.height()) * scale) - GLYPH_PAD,
                (int) Math.ceil((left + ink.width()) * scale) + GLYPH_PAD,
                (int) Math.ceil(bottom * scale) + GLYPH_PAD);
    }

    @Override
    public CaretOffsets caretOffsets(String text, float size, int offset) {
        if (text.isEmpty()) return new CaretOffsets(0, 0);
        var line = this.line(text, size, false);
        try {
            var primary = (double) Fn.D_PJP.invokeExact(Sym.CTLineGetOffsetForStringIndex,
                    line.ref(), (long) offset, this.secondaryOffset);
            return new CaretOffsets((float) primary, (float) this.secondaryOffset.get(JAVA_DOUBLE, 0));
        } catch (Throwable t) { throw fail(t); }
    }

    @Override
    public int textIndex(String text, float size, float x) {
        if (text.isEmpty()) return 0;
        var line = this.line(text, size, false);
        try (var a = Arena.ofConfined()) {
            var point = a.allocateFrom(JAVA_DOUBLE, (double) x, 0);
            var index = (long) Fn.J_P_POINT.invokeExact(Sym.CTLineGetStringIndexForPosition, line.ref(), point);
            return index >= 0 && index <= text.length() ? (int) index : -1;
        } catch (Throwable t) { throw fail(t); }
    }

    /// The shaped line. Use it at once: a later call may clear the cache and release it.
    Line line(String text, float size, boolean bold) {
        var key = new Key(text, size, bold);
        var line = this.lines.get(key);
        if (line == null) {
            if (this.lines.size() >= MAX_LINES) this.clearLines();
            line = create(text, this.attributes.computeIfAbsent(new Style(size, bold), MacText::attributes));
            this.lines.put(key, line);
        }
        return line;
    }

    private void clearLines() {
        this.lines.values().forEach(line -> Mac.run(Sym.CFRelease, line.ref()));
        this.lines.clear();
    }

    /// A CoreText attribute dictionary: the system font, colored by the context's fill color.
    private static MemorySegment attributes(Style style) {
        try (var a = Arena.ofConfined()) {
            var font = (MemorySegment) Fn.P_IDP.invokeExact(Sym.CTFontCreateUIFontForLanguage,
                    style.bold() ? UI_FONT_EMPHASIZED : UI_FONT_SYSTEM, (double) style.size(), NULL);
            var dict = Mac.dictionary(a,
                    new MemorySegment[] {Sym.kCTFontAttributeName, Sym.kCTForegroundColorFromContextAttributeName},
                    new MemorySegment[] {font, Sym.kCFBooleanTrue});
            Mac.run(Sym.CFRelease, font);
            return dict;
        } catch (Throwable t) { throw fail(t); }
    }

    private static Line create(String text, MemorySegment attrs) {
        var utf8 = text.getBytes(StandardCharsets.UTF_8);
        try (var a = Arena.ofConfined()) {
            var str = (MemorySegment) Fn.P_PPJIB.invokeExact(Sym.CFStringCreateWithBytes, NULL,
                    a.allocateFrom(JAVA_BYTE, utf8), (long) utf8.length, UTF8, (byte) 0);
            var attributed = Mac.call(Sym.CFAttributedStringCreate, NULL, str, attrs);
            var line = Mac.call(Sym.CTLineCreateWithAttributedString, attributed);
            Mac.run(Sym.CFRelease, attributed);
            Mac.run(Sym.CFRelease, str);
            var bounds = a.allocate(JAVA_DOUBLE, 3);
            var width = (double) Fn.D_PPPP.invokeExact(Sym.CTLineGetTypographicBounds, line,
                    bounds, bounds.asSlice(8), bounds.asSlice(16));
            return new Line(line, new Metrics((float) width,
                    (float) bounds.getAtIndex(JAVA_DOUBLE, 0), (float) bounds.getAtIndex(JAVA_DOUBLE, 1)));
        } catch (Throwable t) { throw fail(t); }
    }
}
