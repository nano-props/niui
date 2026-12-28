package niui.mac;

import static java.lang.foreign.ValueLayout.JAVA_INT;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.foreign.Arena;
import java.util.List;
import niui.Cmd;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class MacTextTest {
    @ParameterizedTest
    @ValueSource(strings = {"á̂̄̈̍", "بِسْمِ اللّٰهِ", "🏳️‍🌈", "A⃣", "a⃝"})
    void paintBoundsCoverAllRasterizedGlyphs(String text) {
        try (var fonts = new MacText(); var arena = Arena.ofConfined()) {
            var width = 480;
            var height = 240;
            var pixels = arena.allocate(JAVA_INT, (long) width * height);
            var surface = new Surface(pixels, width, height, width, 2);
            try {
                var line = fonts.line(text, 22, true);
                var metrics = line.metrics();
                var command = new Cmd.Text(40, 70 - metrics.ascent(), metrics.width(), metrics.height(),
                        text, 22, true, 0xFF000000, 70, false);
                var bounds = fonts.paintBounds(command, surface.scale);
                assertFalse(bounds.isEmpty());
                surface.text(line, command.x(), command.baseline(), command.color(), surface.all());

                var drewInk = false;
                for (var y = 0; y < height; y++) {
                    for (var x = 0; x < width; x++) {
                        if (pixels.getAtIndex(JAVA_INT, (long) y * width + x) == 0) continue;
                        drewInk = true;
                        assertTrue(x >= bounds.x0() && x < bounds.x1() && y >= bounds.y0() && y < bounds.y1(),
                                "Rendered ink outside paint bounds at (" + x + ", " + y + ")");
                    }
                }
                assertTrue(drewInk);
            } finally {
                surface.release();
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void movingTextUsesTheSameClipForDamageAndPaint(boolean live) {
        try (var fonts = new MacText(); var arena = Arena.ofConfined()) {
            var width = 400;
            var height = 240;
            var scale = 2;
            var background = 0xFFFFFFFF;
            var pixels = arena.allocate(JAVA_INT, (long) width * height);
            var expected = arena.allocate(JAVA_INT, (long) width * height);
            var partial = new Surface(pixels, width, height, width, scale);
            var full = new Surface(expected, width, height, width, scale);
            var rasterizer = new Rasterizer(fonts, width, height, scale);
            var before = List.<Cmd>of(new Cmd.Text(50, 45, 29, 35, "A⃣", 22, true, 0xFF000000, 75, live));
            var after = List.<Cmd>of(new Cmd.Text(110, 55, 29, 35, "A⃣", 22, true, 0xFF000000, 85, live));
            try {
                var window = Region.of(full.all());
                rasterizer.draw(before, partial, window, background, 0);
                var damage = rasterizer.damage(before, after);
                assertFalse(damage.isEmpty());
                assertTrue(damage.area() < window.area());
                rasterizer.draw(after, partial, damage, background, 0);
                rasterizer.draw(after, full, window, background, 0);
                assertArrayEquals(expected.toArray(JAVA_INT), pixels.toArray(JAVA_INT));
            } finally {
                partial.release();
                full.release();
            }
        }
    }

    @Test
    void liveTextDefersItsContentChangesAndRepaintsStyleChanges() {
        try (var fonts = new MacText()) {
            var rasterizer = new Rasterizer(fonts, 200, 120, 2);
            var before = List.<Cmd>of(new Cmd.Text(20, 10, 30, 14, "9", 12, false, 0xFF000000, 22, true));
            var newValue = List.<Cmd>of(new Cmd.Text(20, 10, 50, 14, "10", 12, false, 0xFF000000, 22, true));
            var newColor = List.<Cmd>of(new Cmd.Text(20, 10, 50, 14, "10", 12, false, 0xFFFF0000, 22, true));
            assertTrue(rasterizer.damage(before, newValue).isEmpty());
            assertFalse(rasterizer.damage(before, newColor).isEmpty());
        }
    }
}
