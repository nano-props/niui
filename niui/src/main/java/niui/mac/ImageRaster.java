package niui.mac;

import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.function.IntBinaryOperator;
import niui.Bitmap;

/// Samples bitmaps in physical pixels. Small reductions are retained between repaints.
final class ImageRaster {
    private static final int MAX_COPIES = 8, MAX_CACHED_PIXELS = 1024 * 1024;
    private record Size(int identity, int width, int height) {}
    private record Copy(WeakReference<Bitmap> source, int[] pixels) {}

    private final LinkedHashMap<Size, Copy> copies = new LinkedHashMap<>(16, 0.75f, true);

    IntBinaryOperator pixels(Bitmap bitmap, int width, int height) {
        var sx = (double) bitmap.width() / width;
        var sy = (double) bitmap.height() / height;
        if (sx <= 1 && sy <= 1) {
            return (x, y) -> bitmap.premultipliedArgb((int) ((x + 0.5) * sx), (int) ((y + 0.5) * sy));
        }
        if ((long) width * height > MAX_CACHED_PIXELS) {
            return (x, y) -> average(bitmap, sx, sy, x, y);
        }

        var key = new Size(System.identityHashCode(bitmap), width, height);
        var copy = this.copies.get(key);
        if (copy == null || copy.source().get() != bitmap) {
            var pixels = new int[width * height];
            for (var y = 0; y < height; y++) {
                for (var x = 0; x < width; x++) pixels[y * width + x] = average(bitmap, sx, sy, x, y);
            }
            copy = new Copy(new WeakReference<>(bitmap), pixels);
            this.copies.put(key, copy);
            if (this.copies.size() > MAX_COPIES) this.copies.pollFirstEntry();
        }
        var pixels = copy.pixels();
        return (x, y) -> pixels[y * width + x];
    }

    /// Averages the source area for one destination pixel. Premultiplication keeps
    /// transparent pixels from tinting opaque edges.
    private static int average(Bitmap bitmap, double sx, double sy, int x, int y) {
        var left = x * sx;
        var top = y * sy;
        var right = Math.min(bitmap.width(), (x + 1) * sx);
        var bottom = Math.min(bitmap.height(), (y + 1) * sy);
        double alpha = 0, red = 0, green = 0, blue = 0;
        for (var row = (int) top; row < bottom; row++) {
            var vertical = Math.min(bottom, row + 1) - Math.max(top, row);
            for (var column = (int) left; column < right; column++) {
                var weight = vertical * (Math.min(right, column + 1) - Math.max(left, column));
                var color = bitmap.premultipliedArgb(column, row);
                alpha += (color >>> 24) * weight;
                red += (color >>> 16 & 255) * weight;
                green += (color >>> 8 & 255) * weight;
                blue += (color & 255) * weight;
            }
        }
        var area = (right - left) * (bottom - top);
        return (int) Math.round(alpha / area) << 24 | (int) Math.round(red / area) << 16
                | (int) Math.round(green / area) << 8 | (int) Math.round(blue / area);
    }
}
