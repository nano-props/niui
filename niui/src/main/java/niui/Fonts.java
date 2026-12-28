package niui;

/// Measures shaped text and maps between insertion offsets and visual positions.
public interface Fonts {
    record Metrics(float width, float ascent, float descent) {
        public float height() { return this.ascent + this.descent; }
    }

    /// A boundary between runs may draw at either of two visual positions.
    record CaretOffsets(float primary, float secondary) {}

    Metrics measure(String text, float size, boolean bold);

    /// Visual positions of a UTF-16 insertion offset in a single line.
    CaretOffsets caretOffsets(String text, float size, int offset);

    /// UTF-16 insertion offset nearest the given visual position, or -1 if hit testing failed.
    int textIndex(String text, float size, float x);
}
