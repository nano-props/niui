package niui;

import java.io.IOException;
import java.io.InputStream;
import niui.mac.PngDecoder;

/// An immutable sRGB bitmap. Keep it across frames and use [Ui#image] to draw it.
public final class Bitmap {
    private final int width, height;
    private final int[] pixels;

    private Bitmap(int width, int height, int[] pixels) {
        this.width = width;
        this.height = height;
        this.pixels = pixels;
    }

    /// Copies a bitmap from straight-alpha pixels in row order, starting at the top left.
    /// @param width width in pixels
    /// @param height height in pixels
    /// @param pixels sRGB colors as `0xAARRGGBB`
    /// @return an immutable bitmap
    public static Bitmap fromArgb(int width, int height, int[] pixels) {
        if (width <= 0 || height <= 0 || (long) width * height != pixels.length) {
            throw new IllegalArgumentException("Pixels do not match the bitmap dimensions");
        }
        var copy = new int[pixels.length];
        for (var i = 0; i < pixels.length; i++) {
            var color = pixels[i];
            var alpha = color >>> 24;
            var red = ((color >>> 16 & 255) * alpha + 127) / 255;
            var green = ((color >>> 8 & 255) * alpha + 127) / 255;
            var blue = ((color & 255) * alpha + 127) / 255;
            copy[i] = alpha << 24 | red << 16 | green << 8 | blue;
        }
        return new Bitmap(width, height, copy);
    }

    /// Decodes a PNG on macOS. The caller owns the stream.
    /// @param input PNG data
    /// @return the decoded bitmap
    /// @throws IOException if reading or decoding fails, or the PNG exceeds the size limit
    public static Bitmap fromPng(InputStream input) throws IOException {
        var png = PngDecoder.decode(input);
        return new Bitmap(png.width(), png.height(), png.pixels());
    }

    /// {@return the width in pixels}
    public int width() { return this.width; }

    /// {@return the height in pixels}
    public int height() { return this.height; }

    /// Reads a premultiplied sRGB color as `0xAARRGGBB`.
    /// @param x pixel column from the left
    /// @param y pixel row from the top
    /// @return the premultiplied color of the pixel
    public int premultipliedArgb(int x, int y) {
        if (x < 0 || x >= this.width || y < 0 || y >= this.height) throw new IndexOutOfBoundsException();
        return this.pixels[y * this.width + x];
    }
}
