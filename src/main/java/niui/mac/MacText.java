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
import niui.Fonts;

/// Text through CoreText: macOS provides the system font, shaping and font fallback (CJK, emoji).
/// Each line is shaped once and cached; CoreGraphics draws it, with its own glyph cache.
final class MacText implements Fonts {
    private static final int UTF8 = 0x08000100;
    private static final int UI_FONT_SYSTEM = 2, UI_FONT_EMPHASIZED = 3;
    private static final int MAX_LINES = 1024;

    /// A shaped `CTLine`, released when the cache is cleared.
    record Line(MemorySegment ref, Metrics metrics) {}

    private record Key(String text, float size, boolean bold) {}

    private record Style(float size, boolean bold) {}

    private final Map<Key, Line> lines = new HashMap<>();
    private final Map<Style, MemorySegment> attributes = new HashMap<>();

    @Override
    public Metrics measure(String text, float size, boolean bold) {
        return this.line(text, size, bold).metrics();
    }

    /// The shaped line. Use it at once: a later call may clear the cache and release it.
    Line line(String text, float size, boolean bold) {
        var key = new Key(text, size, bold);
        var line = this.lines.get(key);
        if (line == null) {
            if (this.lines.size() >= MAX_LINES) {
                this.lines.values().forEach(l -> Mac.run(Sym.CFRelease, l.ref()));
                this.lines.clear();
            }
            line = create(text, this.attributes.computeIfAbsent(new Style(size, bold), MacText::attributes));
            this.lines.put(key, line);
        }
        return line;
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
