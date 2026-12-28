package niui;

import java.util.Objects;

/// Shared widget colors and metrics. Colors use `0xAARRGGBB`.
/// @param background window background
/// @param surface card and control surface
/// @param border outline color
/// @param text primary text
/// @param muted secondary text
/// @param accent primary action fill
/// @param accentHover hovered primary fill
/// @param accentPressed pressed primary fill
/// @param onAccent text on the accent fill
/// @param focus keyboard focus ring
/// @param hover hovered surface
/// @param pressed pressed surface
/// @param selection selection highlight
/// @param metrics style dimensions in logical pixels
public record Theme(int background, int surface, int border, int text, int muted,
        int accent, int accentHover, int accentPressed, int onAccent, int focus,
        int hover, int pressed, int selection, Metrics metrics) {

    /// Requires a set of metrics for the theme.
    public Theme { Objects.requireNonNull(metrics); }

    /// Shared dimensions for controls, navigation and surfaces.
    /// @param controlHeight standard height for a button or field
    /// @param rowHeight height of a navigation row
    /// @param smallRadius radius of small controls such as checkboxes
    /// @param controlRadius radius of buttons, fields and navigation rows
    /// @param surfaceRadius radius of cards and dialogs
    /// @param spacing base unit for padding and gaps
    public record Metrics(float controlHeight, float rowHeight, float smallRadius,
                          float controlRadius, float surfaceRadius, float spacing) {
        public static final Metrics STANDARD = new Metrics(32, 34, 4, 6, 12, 8);

        /// Requires usable heights and finite, nonnegative radii and spacing.
        public Metrics {
            if (!Float.isFinite(controlHeight) || controlHeight < 12 || !Float.isFinite(rowHeight) || rowHeight < 12
                    || !valid(smallRadius) || !valid(controlRadius) || !valid(surfaceRadius) || !valid(spacing)) {
                throw new IllegalArgumentException("Invalid theme metrics");
            }
        }

        private static boolean valid(float dimension) { return Float.isFinite(dimension) && dimension >= 0; }
    }

    public static final Theme LIGHT = new Theme(
            0xFFF0F2F6, 0xFFFFFFFF, 0xFFD6DCE6, 0xFF182338, 0xFF526078,
            0xFF2956CF, 0xFF234BB7, 0xFF1E409F, 0xFFFFFFFF, 0xFF2956CF,
            0xFFF2F5FA, 0xFFE4EAF5, 0xFFDFE8FF, Metrics.STANDARD);

    public static final Theme DARK = new Theme(
            0xFF151B26, 0xFF202938, 0xFF48566C, 0xFFF2F5FC, 0xFFB0BDD0,
            0xFF7597FF, 0xFF8BA8FF, 0xFF6488F6, 0xFF0E1834, 0xFF9AB6FF,
            0xFF2A3548, 0xFF37445B, 0xFF32466D, Metrics.STANDARD);

    /// {@return the style of a column on the theme's surface}
    public ContainerStyle card() {
        return ContainerStyle.column().padding(this.metrics.spacing() * 2.5f).gap(this.metrics.spacing() * 1.5f)
                .rounded(this.metrics.surfaceRadius()).background(this.surface).border(this.border);
    }
}
