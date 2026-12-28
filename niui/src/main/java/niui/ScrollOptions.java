package niui;

import java.util.Objects;

/// Scrollbar visibility and whether its space is reserved beside the content.
/// @param scrollbar when to show the thumb, if content overflows
/// @param gutter whether to reserve room for the scrollbar
public record ScrollOptions(Scrollbar scrollbar, boolean gutter) {
    /// Reveals the scrollbar on hover and overlays it on the content.
    public static final ScrollOptions DEFAULT = new ScrollOptions(Scrollbar.HOVER, false);

    /// Requires a visibility mode.
    public ScrollOptions { Objects.requireNonNull(scrollbar); }

    /// When overflowing content shows a scrollbar.
    public enum Scrollbar {
        /// On hover over the viewport and while scrolling.
        HOVER,
        /// While scrolling and on hover at the scrollbar edge.
        SCROLL,
        /// Whenever the content overflows.
        AUTO,
        /// Hides the thumb. Wheel and keyboard scrolling still work.
        NEVER
    }
}
