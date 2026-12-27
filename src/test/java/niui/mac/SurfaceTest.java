package niui.mac;

import static java.lang.foreign.ValueLayout.JAVA_INT;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.foreign.Arena;
import org.junit.jupiter.api.Test;

final class SurfaceTest {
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
