package niui.mac;

import static java.lang.foreign.ValueLayout.JAVA_INT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.util.List;
import niui.Bitmap;
import niui.Cmd;
import niui.icons.Icons;
import org.junit.jupiter.api.Test;

final class SurfaceTest {
    @Test
    void shrinksAndClipsImagesWithPremultipliedAlpha() {
        try (var arena = Arena.ofConfined()) {
            var pixels = arena.allocate(JAVA_INT, 2);
            var surface = new Surface(pixels, 2, 1, 2, 1);
            var raster = new Rasterizer(null, 2, 1, 1);
            var bitmap = Bitmap.fromArgb(4, 2, new int[] {
                    0xFFFF0000, 0x0000FF00, 0xFF00FF00, 0xFF00FF00,
                    0xFFFF0000, 0x0000FF00, 0xFF00FF00, 0xFF00FF00});
            var image = new Cmd.Clipped(0, 0, 1, 1, new Cmd.Image(0, 0, 2, 1, bitmap, 0.5));
            raster.draw(List.of(image), surface, Region.of(surface.all()), 0xFF0000FF, 0);
            assertEquals(0xFF4000BF, pixels.getAtIndex(JAVA_INT, 0));
            assertEquals(0xFF0000FF, pixels.getAtIndex(JAVA_INT, 1));
            assertTrue(raster.damage(List.of(image), List.of(image)).isEmpty());
            assertFalse(raster.damage(List.of(image), List.of(new Cmd.Image(0, 0, 2, 1, bitmap, 1))).isEmpty());
        }
    }

    @Test
    void iconRespectsScaleClipAndStrokeOpacity() {
        try (var arena = Arena.ofConfined()) {
            var pixels = arena.allocate(JAVA_INT, 48 * 48);
            var surface = new Surface(pixels, 48, 48, 48, 2);
            var icon = new Cmd.Glyph(0, 0, 24, Icons.ARROW_UP, 0x80FF0000, 0);
            surface.icon(icon, new Surface.Clip(24, 0, 48, 48));

            assertEquals(0, pixels.getAtIndex(JAVA_INT, 11 * 48 + 23));
            assertEquals(0x80800000, pixels.getAtIndex(JAVA_INT, 11 * 48 + 24));
            assertEquals(0x80800000, pixels.getAtIndex(JAVA_INT, 28 * 48 + 24));
            assertEquals(0, pixels.getAtIndex(JAVA_INT, 28 * 48 + 34));
        }
    }

    @Test
    void rotatesIconClockwiseAroundItsCenter() {
        try (var arena = Arena.ofConfined()) {
            var pixels = arena.allocate(JAVA_INT, 24 * 24);
            var surface = new Surface(pixels, 24, 24, 24, 1);
            surface.icon(new Cmd.Glyph(0, 0, 24, Icons.MINUS, 0xFF000000, 0.25), surface.all());
            assertEquals(0xFF000000, pixels.getAtIndex(JAVA_INT, 7 * 24 + 12));
            assertEquals(0, pixels.getAtIndex(JAVA_INT, 12 * 24 + 7));
        }
    }

    @Test
    void clearsToPremultipliedBackground() {
        try (var arena = Arena.ofConfined()) {
            var pixels = arena.allocate(JAVA_INT);
            var surface = new Surface(pixels, 1, 1, 1, 1);

            surface.fill(surface.all(), 0x80804020);
            assertEquals(0x80402010, pixels.get(JAVA_INT, 0));
            surface.roundRect(0, 0, 1, 1, 0, 0x80FF0000, 0, 0, surface.all());
            assertEquals(0xC0A01008, pixels.get(JAVA_INT, 0));
            surface.fill(surface.all(), 0x00FFFFFF);
            assertEquals(0, pixels.get(JAVA_INT, 0));
        }
    }

    @Test
    void mixesFillAndBorderBeforeCompositing() {
        try (var arena = Arena.ofConfined()) {
            var pixels = arena.allocate(JAVA_INT, 16);
            var surface = new Surface(pixels, 4, 4, 4, 1);
            surface.fill(surface.all(), 0xFF0000FF);

            surface.roundRect(0, 0, 4, 4, 0, 0xFFFF0000, 0xFF00FF00, 0.5f, surface.all());
            assertEquals(0xFF808000, pixels.getAtIndex(JAVA_INT, 1), "Horizontal edge");
            assertEquals(0xFF808000, pixels.getAtIndex(JAVA_INT, 4), "Vertical edge");
            assertEquals(0xFFFF0000, pixels.getAtIndex(JAVA_INT, 5), "Opaque interior");

            surface.fill(surface.all(), 0xFF0000FF);
            surface.roundRect(0, 0, 4, 4, 0, 0x80FF0000, 0x8000FF00, 0.5f, surface.all());
            assertEquals(0xFF40407F, pixels.getAtIndex(JAVA_INT, 1));
            assertEquals(0xFF40407F, pixels.getAtIndex(JAVA_INT, 4));
        }
    }
}
