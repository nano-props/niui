package niui;

import org.jspecify.annotations.Nullable;

/// Internal viewport position and scrollbar interaction.
final class ScrollState {
    float offset;
    float grabOffset;
    Layout.@Nullable Rect thumb;
    long hideAt = Long.MIN_VALUE;
    boolean wanted;

    /// {@return the vertical distance scrolled from the top in logical pixels}
    float offset() { return this.offset; }

    /// Sets the scroll position, clamping negative values to zero.
    /// @param offset finite distance from the top in logical pixels
    void offset(float offset) {
        if (!Float.isFinite(offset)) throw new IllegalArgumentException("Invalid scroll offset");
        this.offset = Math.max(0, offset);
    }
}
