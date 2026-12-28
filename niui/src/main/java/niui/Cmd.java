package niui;

/// One thing a frame draws, in logical pixels. Frames are compared command by command.
public sealed interface Cmd {
    float x();
    float y();
    float w();
    float h();

    /// A rounded rectangle with an optional border inside its edge. Colors are `0xAARRGGBB`.
    record Box(float x, float y, float w, float h, float radius, int fill, int border, float borderWidth) implements Cmd {}

    /// A line of text. Changes to *live* text content follow the next repaint.
    /// Placement, clipping and style changes still invalidate the line.
    record Text(float x, float y, float w, float h, String text, float size, boolean bold, int color, float baseline,
            boolean live) implements Cmd {}

    /// Clips a command to a rectangle in logical pixels.
    record Clipped(float x, float y, float w, float h, Cmd content) implements Cmd {}
}
