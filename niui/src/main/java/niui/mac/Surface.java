package niui.mac;

import static java.lang.foreign.ValueLayout.JAVA_INT;
import static niui.mac.Mac.NULL;
import static niui.mac.Mac.fail;

import java.io.IOException;
import java.lang.foreign.MemorySegment;
import java.nio.file.Path;
import java.util.Arrays;
import niui.Cmd;
import niui.icons.Icon;
import org.jspecify.annotations.Nullable;

/// Pixels to draw on: premultiplied BGRA, which reads as `0xAARRGGBB` in a little-endian int.
/// `stride` is the number of pixels per row, which may be more than the width. Shapes are drawn
/// in Java; CoreGraphics draws text into the same memory. Coordinates are logical pixels, clips
/// are physical pixels. Call [#release] when done.
final class Surface {
    /// A rectangle in physical pixels, from `(x0, y0)` inclusive to `(x1, y1)` exclusive.
    record Clip(int x0, int y0, int x1, int y1) {
        int width() { return this.x1 - this.x0; }
        int height() { return this.y1 - this.y0; }
        long area() { return this.isEmpty() ? 0 : (long) this.width() * this.height(); }
        boolean isEmpty() { return this.x1 <= this.x0 || this.y1 <= this.y0; }

        Clip union(Clip o) {
            return new Clip(Math.min(this.x0, o.x0), Math.min(this.y0, o.y0),
                    Math.max(this.x1, o.x1), Math.max(this.y1, o.y1));
        }

        Clip intersect(Clip o) {
            return new Clip(Math.max(this.x0, o.x0), Math.max(this.y0, o.y0),
                    Math.min(this.x1, o.x1), Math.min(this.y1, o.y1));
        }
    }

    private static final int PREMULTIPLIED_FIRST = 2, BYTE_ORDER_32_LITTLE = 2 << 12;
    private static final MemorySegment SRGB = Mac.call(Sym.CGColorSpaceCreateWithName, Sym.kCGColorSpaceSRGB);

    final int width, height, stride;
    final double scale;
    private final MemorySegment px;
    /// A CoreGraphics context over the pixels, made for the first text.
    private @Nullable MemorySegment ctx;
    private int[] row = new int[0];
    private int rowColor;

    Surface(MemorySegment px, int width, int height, int stride, double scale) {
        this.px = px;
        this.width = width;
        this.height = height;
        this.stride = stride;
        this.scale = scale;
    }

    void release() {
        if (this.ctx != null) Mac.run(Sym.CGContextRelease, this.ctx);
        this.ctx = null;
    }

    Clip all() {
        return new Clip(0, 0, this.width, this.height);
    }

    void writePng(Path path) throws IOException {
        Png.write(path, this.width, this.height,
                i -> this.px.getAtIndex(JAVA_INT, (long) (i / this.width) * this.stride + i % this.width));
    }

    void fill(Clip clip, int color) {
        var alpha = color >>> 24;
        if (alpha != 255) {
            color = alpha << 24 | div255((color >> 16 & 255) * alpha + 127) << 16
                    | div255((color >> 8 & 255) * alpha + 127) << 8 | div255((color & 255) * alpha + 127);
        }
        for (var y = clip.y0(); y < clip.y1(); y++) this.span(y * this.stride + clip.x0(), clip.width(), color);
    }

    void tint(Clip clip, int color) {
        for (var y = clip.y0(); y < clip.y1(); y++) this.blendSpan(y * this.stride + clip.x0(), clip.width(), color, 255);
    }

    void icon(Cmd.Glyph icon, Clip clip) {
        if (icon.w() <= 0 || icon.color() >>> 24 == 0) return;
        double ox = icon.x() * this.scale, oy = icon.y() * this.scale;
        double side = icon.w() * this.scale, unit = side / Icon.GRID;
        int left = Math.max(clip.x0(), (int) Math.floor(ox));
        int top = Math.max(clip.y0(), (int) Math.floor(oy));
        int right = Math.min(clip.x1(), (int) Math.ceil(ox + side));
        int bottom = Math.min(clip.y1(), (int) Math.ceil(oy + side));
        var strokes = icon.icon().strokes();
        var center = Icon.GRID / 2;
        var radians = icon.turns() * 2 * Math.PI;
        var cos = Math.cos(radians);
        var sin = Math.sin(radians);
        for (var py = top; py < bottom; py++) {
            double y = (py + 0.5 - oy) / unit;
            for (var px = left; px < right; px++) {
                double x = (px + 0.5 - ox) / unit;
                // Map the pixel back into the unrotated icon's coordinate space.
                double sampleX = center + cos * (x - center) + sin * (y - center);
                double sampleY = center - sin * (x - center) + cos * (y - center);
                double distance = Double.POSITIVE_INFINITY;
                for (var i = 0; i < strokes.size(); i++) {
                    distance = Math.min(distance, IconRaster.distance(strokes.get(i), sampleX, sampleY));
                }
                var alpha = alpha(coverage(0.5 + (Icon.STROKE_WIDTH / 2 - distance) * unit));
                this.blend(py * this.stride + px, icon.color(), alpha);
            }
        }
    }

    void image(Cmd.Image image, Clip clip, ImageRaster raster) {
        var bounds = new Clip((int) Math.round(image.x() * this.scale), (int) Math.round(image.y() * this.scale),
                (int) Math.round((image.x() + image.w()) * this.scale),
                (int) Math.round((image.y() + image.h()) * this.scale));
        var visible = bounds.intersect(clip);
        var opacity = alpha(coverage(image.opacity()));
        if (opacity == 0 || visible.isEmpty()) return;
        var sample = raster.pixels(image.bitmap(), bounds.width(), bounds.height());
        for (var y = visible.y0(); y < visible.y1(); y++) {
            for (var x = visible.x0(); x < visible.x1(); x++) {
                var color = sample.applyAsInt(x - bounds.x0(), y - bounds.y0());
                var a = div255((color >>> 24) * opacity + 127);
                if (a == 0) continue;
                this.sourceOver(y * this.stride + x, a, (color >>> 16 & 255) * opacity,
                        (color >>> 8 & 255) * opacity, (color & 255) * opacity);
            }
        }
    }

    /// An antialiased rounded rectangle, with an optional border inside its edge.
    ///
    /// Each row has a middle span of constant coverage: copied if opaque, blended otherwise. Only
    /// the pixels left and right of it, at the corners and the side edges, compute a distance each.
    void roundRect(float x, float y, float w, float h, float radius, int fill, int border, float borderWidth, Clip clip) {
        var s = this.scale;
        double x0 = x * s, y0 = y * s, x1 = (x + w) * s, y1 = (y + h) * s, bw = borderWidth * s;
        double mx = (x0 + x1) / 2, my = (y0 + y1) / 2, hx = (x1 - x0) / 2, hy = (y1 - y0) / 2;
        var r = Math.min(radius * s, Math.min(hx, hy));
        var px0 = Math.max(clip.x0(), (int) Math.floor(x0));
        var px1 = Math.min(clip.x1(), (int) Math.ceil(x1));
        var py0 = Math.max(clip.y0(), (int) Math.floor(y0));
        var py1 = Math.min(clip.y1(), (int) Math.ceil(y1));
        if (px0 >= px1 || py0 >= py1) return;
        for (var py = py0; py < py1; py++) {
            var qy = Math.abs(py + 0.5 - my) - (hy - r);
            // Inside the corner rows (qy > 0), the distance is qy - r wherever qx <= 0. Between
            // them it is max(qx, qy) - r: still qy - r wherever qx <= qy, and fully covered
            // wherever qx <= r - 0.5 - bw if the row itself is fully covered.
            var fullRow = qy - r <= -0.5 - bw;
            var limit = qy > 0 ? 0 : fullRow ? Math.max(qy, r - 0.5 - bw) : qy;
            var reach = hx - r + limit;
            var m0 = Math.clamp((long) Math.ceil(mx - reach - 0.5), px0, px1);
            var m1 = Math.clamp((long) Math.floor(mx + reach - 0.5) + 1, m0, px1);
            var rowStart = py * this.stride;
            for (var pxi = px0; pxi < m0; pxi++) this.edge(rowStart + pxi, pxi, qy, mx, hx, r, bw, fill, border);
            var d = qy - r;
            var outer = coverage(0.5 - d);
            var inner = bw > 0 ? coverage(0.5 - d - bw) : outer;
            if (inner >= 1 && fill >>> 24 == 255) {
                this.span(rowStart + m0, m1 - m0, fill);
            } else {
                this.blendShapeSpan(rowStart + m0, m1 - m0, fill, border, inner, outer - inner);
            }
            for (var pxi = m1; pxi < px1; pxi++) this.edge(rowStart + pxi, pxi, qy, mx, hx, r, bw, fill, border);
        }
    }

    /// One pixel near a corner or a side edge, from its signed distance to the edge.
    private void edge(int i, int pxi, double qy, double mx, double hx, double r, double bw, int fill, int border) {
        var qx = Math.abs(pxi + 0.5 - mx) - (hx - r);
        double ox = Math.max(qx, 0), oy = Math.max(qy, 0);
        var d = Math.sqrt(ox * ox + oy * oy) + Math.min(Math.max(qx, qy), 0) - r;
        var outer = coverage(0.5 - d);
        if (outer <= 0) return;
        var inner = bw > 0 ? coverage(0.5 - d - bw) : outer;
        this.blendShapeSpan(i, 1, fill, border, inner, outer - inner);
    }

    void text(MacText.Line line, float x, float baseline, int color, Clip clip) {
        var ctx = this.context();
        var logicalHeight = this.height / this.scale;
        Mac.run(Sym.CGContextSaveGState, ctx);
        Mac.clipToRect(ctx, clip.x0() / this.scale, logicalHeight - clip.y1() / this.scale,
                clip.width() / this.scale, clip.height() / this.scale);
        Mac.run(Sym.CGContextSetRGBFillColor, ctx, (color >> 16 & 255) / 255.0, (color >> 8 & 255) / 255.0,
                (color & 255) / 255.0, (color >>> 24) / 255.0);
        Mac.run(Sym.CGContextSetTextPosition, ctx, x, logicalHeight - baseline);
        Mac.run(Sym.CTLineDraw, line.ref(), ctx);
        Mac.run(Sym.CGContextRestoreGState, ctx);
    }

    private MemorySegment context() {
        if (this.ctx != null) return this.ctx;
        this.ctx = createContext(this.px, this.width, this.height, this.stride);
        // CoreGraphics draws in logical pixels, y up.
        Mac.run(Sym.CGContextScaleCTM, this.ctx, this.scale, this.scale);
        return this.ctx;
    }

    static MemorySegment createContext(MemorySegment pixels, int width, int height, int stride) {
        try {
            var context = (MemorySegment) Fn.P_PJJJJPI.invokeExact(Sym.CGBitmapContextCreate, pixels,
                    (long) width, (long) height, 8L, stride * 4L, SRGB, PREMULTIPLIED_FIRST | BYTE_ORDER_32_LITTLE);
            if (context.equals(NULL)) {
                throw new IllegalStateException("CGBitmapContextCreate failed for " + width + "x" + height);
            }
            return context;
        } catch (Throwable t) { throw fail(t); }
    }

    /// Clamps to `[0, 1]`. Cheaper than `Math.clamp` in the native image, which checks its bounds.
    private static double coverage(double v) {
        return v <= 0 ? 0 : v >= 1 ? 1 : v;
    }

    private static int alpha(double coverage) {
        return (int) (coverage * 255 + 0.5);
    }

    /// Sets `count` pixels from `start` by copying from a row of the color.
    private void span(int start, int count, int color) {
        if (count <= 0) return;
        if (this.row.length < count || this.rowColor != color) {
            if (this.row.length < count) this.row = new int[Math.max(count, this.width)];
            Arrays.fill(this.row, color);
            this.rowColor = color;
        }
        MemorySegment.copy(this.row, 0, this.px, JAVA_INT, start * 4L, count);
    }

    private void blendSpan(int start, int count, int color, int coverage) {
        for (var i = start; i < start + count; i++) this.blend(i, color, coverage);
    }

    private void blendShapeSpan(int start, int count, int fill, int border, double inner, double edge) {
        var fillWeight = (fill >>> 24) * inner;
        var borderWeight = (border >>> 24) * edge;
        if (borderWeight == 0) {
            if (fillWeight > 0) this.blendSpan(start, count, fill, alpha(inner));
        } else if (fillWeight == 0) {
            this.blendSpan(start, count, border, alpha(edge));
        } else {
            // Fill and border cover disjoint parts of a pixel. Combine their premultiplied
            // contributions before compositing over the destination.
            var a = (int) Math.round(fillWeight + borderWeight);
            if (a == 0) return;
            var r = (int) Math.round((fill >> 16 & 255) * fillWeight + (border >> 16 & 255) * borderWeight);
            var g = (int) Math.round((fill >> 8 & 255) * fillWeight + (border >> 8 & 255) * borderWeight);
            var b = (int) Math.round((fill & 255) * fillWeight + (border & 255) * borderWeight);
            for (var i = start; i < start + count; i++) this.sourceOver(i, a, r, g, b);
        }
    }

    /// Source over: a non-premultiplied color at `coverage` out of 255.
    private void blend(int i, int color, int coverage) {
        var a = div255((color >>> 24) * coverage + 127);
        if (a == 0) return;
        if (a == 255) {
            this.px.setAtIndex(JAVA_INT, i, color | 0xFF000000);
            return;
        }
        this.sourceOver(i, a, (color >> 16 & 255) * a, (color >> 8 & 255) * a, (color & 255) * a);
    }

    /// Source over with premultiplied channels scaled by 255 to defer rounding.
    private void sourceOver(int i, int a, int red, int green, int blue) {
        var inv = 255 - a;
        var d = inv == 0 ? 0 : this.px.getAtIndex(JAVA_INT, i);
        var r = div255(red + (d >> 16 & 255) * inv + 127);
        var g = div255(green + (d >> 8 & 255) * inv + 127);
        var b = div255(blue + (d & 255) * inv + 127);
        var da = a + div255((d >>> 24) * inv + 127);
        this.px.setAtIndex(JAVA_INT, i, da << 24 | r << 16 | g << 8 | b);
    }

    /// `n / 255` for `0 <= n < 65,280`, without a division.
    private static int div255(int n) {
        return n * 32897 >>> 23;
    }
}
