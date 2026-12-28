package niui;

/// Application-owned scroll position in logical pixels.
public final class ScrollState {
    /// Starts at the top of the content.
    public ScrollState() {}

    float offset;
    float grabOffset;
    Layout.Rect thumb;
    long hideAt = Long.MIN_VALUE;
    boolean wanted;

    /// {@return the vertical distance scrolled from the top in logical pixels}
    public float offset() { return this.offset; }

    /// Sets the scroll position, clamping negative values to zero.
    /// @param offset finite distance from the top in logical pixels
    public void offset(float offset) {
        if (!Float.isFinite(offset)) throw new IllegalArgumentException("Invalid scroll offset");
        this.offset = Math.max(0, offset);
    }
}
