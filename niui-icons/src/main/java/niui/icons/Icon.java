package niui.icons;

import java.util.List;

/// Line art on a 24 by 24 grid. Coordinates grow right and down.
public interface Icon {
    /// Side length of the design grid.
    float GRID = 24;
    /// Stroke width in grid units.
    float STROKE_WIDTH = 2;

    /// {@return geometry with round caps and joins}
    List<Stroke> strokes();

    /// Creates immutable icon geometry.
    /// @param strokes strokes to copy
    /// @return an icon built from the supplied strokes
    static Icon of(List<Stroke> strokes) {
        record Geometry(List<Stroke> strokes) implements Icon {}
        return new Geometry(List.copyOf(strokes));
    }

    /// One stroke in grid units.
    sealed interface Stroke permits Line, Circle, Arc {}

    /// A straight stroke from `(x1, y1)` to `(x2, y2)`.
    /// @param x1 start x
    /// @param y1 start y
    /// @param x2 end x
    /// @param y2 end y
    record Line(float x1, float y1, float x2, float y2) implements Stroke {}

    /// A closed circular stroke around `(x, y)`.
    /// @param x center x
    /// @param y center y
    /// @param radius centerline radius
    record Circle(float x, float y, float radius) implements Stroke {}

    /// A circular stroke swept clockwise from an angle measured from the right, in degrees.
    /// @param x center x
    /// @param y center y
    /// @param radius centerline radius
    /// @param start starting angle in degrees
    /// @param sweep clockwise sweep from 0 to 360 degrees
    record Arc(float x, float y, float radius, float start, float sweep) implements Stroke {}
}
