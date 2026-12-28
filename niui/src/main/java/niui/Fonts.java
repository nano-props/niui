package niui;

/// Measures shaped text and maps between insertion offsets and visual positions.
public interface Fonts {
    /// Dimensions of a shaped line in logical pixels.
    /// @param width horizontal advance
    /// @param ascent distance above the baseline
    /// @param descent distance below the baseline
    record Metrics(float width, float ascent, float descent) {
        /// {@return the sum of ascent and descent}
        public float height() { return this.ascent + this.descent; }
    }

    /// A boundary between runs may draw at either of two visual positions.
    /// @param primary primary horizontal position from the line origin
    /// @param secondary alternate position at a run boundary
    record CaretOffsets(float primary, float secondary) {}

    /// Measures a single line.
    /// @param text line to shape
    /// @param size font size in logical pixels
    /// @param bold whether to use bold type
    /// @return the line dimensions
    Metrics measure(String text, float size, boolean bold);

    /// Visual positions of a UTF-16 insertion offset in a single line.
    /// @param text line to shape
    /// @param size font size in logical pixels
    /// @param offset UTF-16 insertion offset
    /// @return horizontal caret positions in logical pixels
    CaretOffsets caretOffsets(String text, float size, int offset);

    /// Hit-tests a line of text.
    /// @param text line to shape
    /// @param size font size in logical pixels
    /// @param x horizontal position from the line origin
    /// @return the nearest UTF-16 insertion offset, or `-1` if hit testing failed
    int textIndex(String text, float size, float x);
}
