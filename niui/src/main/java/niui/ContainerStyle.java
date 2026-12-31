package niui;

import java.util.Objects;

/// Layout and appearance of a row or column. Colors use `0xAARRGGBB`.
/// @param axis direction in which children are placed
/// @param padding inset on each edge
/// @param gap spacing between children
/// @param radius corner radius
/// @param background interior color
/// @param border one-logical-pixel outline, or zero for no outline
public record ContainerStyle(Axis axis, float padding, float gap, float radius, int background, int border) {
    private static final ContainerStyle ROW = new ContainerStyle(Axis.ROW, 0, 0, 0, 0, 0);
    private static final ContainerStyle COLUMN = new ContainerStyle(Axis.COLUMN, 0, 0, 0, 0, 0);

    /// Direction in which children are placed.
    public enum Axis {
        /// Children are placed from left to right.
        ROW,
        /// Children are placed from top to bottom.
        COLUMN
    }

    /// Requires a direction and finite, nonnegative dimensions.
    public ContainerStyle {
        Objects.requireNonNull(axis);
        if (!valid(radius) || !valid(padding) || !valid(gap)) throw new IllegalArgumentException("Invalid container style");
    }

    /// {@return a plain horizontal container style}
    public static ContainerStyle row() { return ROW; }

    /// {@return a plain vertical container style}
    public static ContainerStyle column() { return COLUMN; }

    /// {@return this style with the given inset}
    /// @param value inset in logical pixels
    public ContainerStyle padding(float value) {
        return new ContainerStyle(this.axis, value, this.gap, this.radius, this.background, this.border);
    }

    /// {@return this style with the given child spacing}
    /// @param value gap in logical pixels
    public ContainerStyle gap(float value) {
        return new ContainerStyle(this.axis, this.padding, value, this.radius, this.background, this.border);
    }

    /// {@return this style with the given corner radius}
    /// @param value radius in logical pixels
    public ContainerStyle rounded(float value) {
        return new ContainerStyle(this.axis, this.padding, this.gap, value, this.background, this.border);
    }

    /// {@return this style with the given background color}
    /// @param color fill in `0xAARRGGBB`
    public ContainerStyle background(int color) {
        return new ContainerStyle(this.axis, this.padding, this.gap, this.radius, color, this.border);
    }

    /// {@return this style with the given outline color}
    /// @param color outline in `0xAARRGGBB`
    public ContainerStyle border(int color) {
        return new ContainerStyle(this.axis, this.padding, this.gap, this.radius, this.background, color);
    }

    private static boolean valid(float dimension) { return Float.isFinite(dimension) && dimension >= 0; }
}
