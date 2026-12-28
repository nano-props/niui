package niui;

import niui.icons.Icon;

/// One thing a frame draws, in logical pixels. Frames are compared command by command.
public sealed interface Cmd {
    /// {@return the left edge of the command bounds in logical pixels}
    float x();
    /// {@return the top edge of the command bounds in logical pixels}
    float y();
    /// {@return the width of the command bounds in logical pixels}
    float w();
    /// {@return the height of the command bounds in logical pixels}
    float h();

    /// A rounded rectangle with an optional border inside its edge. Colors are `0xAARRGGBB`.
    /// @param x left edge
    /// @param y top edge
    /// @param w width
    /// @param h height
    /// @param radius corner radius
    /// @param fill interior color
    /// @param border outline color
    /// @param borderWidth outline thickness in logical pixels
    record Box(float x, float y, float w, float h, float radius, int fill, int border, float borderWidth) implements Cmd {}

    /// A line of text. Changes to *live* text content follow the next repaint.
    /// Placement, clipping and style changes still invalidate the line.
    /// @param x left edge
    /// @param y top edge
    /// @param w width
    /// @param h height
    /// @param text line to draw
    /// @param size font size in logical pixels
    /// @param bold whether to use bold type
    /// @param color text color in `0xAARRGGBB`
    /// @param baseline vertical baseline position from the content top
    /// @param live whether text-only changes can wait for another repaint
    record Text(float x, float y, float w, float h, String text, float size, boolean bold, int color, float baseline,
            boolean live) implements Cmd {}

    /// A square of stroked icon geometry, tinted with one color.
    /// @param x left edge
    /// @param y top edge
    /// @param size side length in logical pixels
    /// @param icon geometry on the icon grid
    /// @param color tint in `0xAARRGGBB`
    /// @param turns clockwise rotation about the center, in full turns
    record Glyph(float x, float y, float size, Icon icon, int color, double turns) implements Cmd {
        @Override public float w() { return this.size; }
        @Override public float h() { return this.size; }
    }

    /// A bitmap fitted to its destination bounds.
    /// @param x left edge
    /// @param y top edge
    /// @param w width in logical pixels
    /// @param h height in logical pixels
    /// @param bitmap image to draw
    /// @param opacity multiplier for the bitmap's alpha, from 0 to 1
    record Image(float x, float y, float w, float h, Bitmap bitmap, double opacity) implements Cmd {}

    /// Clips a command to a rectangle in logical pixels.
    /// @param x left edge
    /// @param y top edge
    /// @param w width
    /// @param h height
    /// @param content command to draw inside the clip
    record Clipped(float x, float y, float w, float h, Cmd content) implements Cmd {}
}
