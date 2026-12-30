package niui.mac;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

final class RegionTest {
    @Test
    void overlappingEdgesOnlyRepaintTheBorder() {
        var region = damage(List.of(r(0, 0, 4096, 2), r(0, 0, 2, 2304), r(0, 2302, 4096, 2), r(4094, 0, 2, 2304)));
        assertEquals(4096L * 2304 - 4092L * 2300, region.area());
    }

    @Test
    void compactingAccountsForATallStripBetweenTwoSquares() {
        // The first two squares are closest, but their bounds would take in the strip.
        var inputs = new ArrayList<>(List.of(r(0, 0, 100, 100), r(300, 0, 100, 100), r(150, 0, 100, 2048)));
        for (var i = 3; i <= Region.MAX; i++) inputs.add(r(800 + (i - 3) * 500, 0, 100, 100));
        var region = damage(inputs);
        assertEquals(100L * 2048 + Region.MAX * 100L * 100 + 400L * 100, region.area());
    }

    @Test
    void nearbyChangesShareAPassWithoutCoveringTheWholeScene() {
        var region = damage(List.of(r(0, 0, 10, 10), r(500, 0, 10, 10), r(0, 500, 10, 10), r(12, 0, 10, 10)));
        assertEquals(3, region.rects().size());
        assertEquals(420, region.area());
    }

    @Test
    void randomDamageStaysDisjointAndCoversEveryChange() {
        var random = new Random(7);
        for (var round = 0; round < 200; round++) {
            var inputs = new ArrayList<Surface.Clip>();
            for (var i = random.nextInt(1, 40); i > 0; i--) {
                inputs.add(r(random.nextInt(1000), random.nextInt(1000), random.nextInt(1, 300), random.nextInt(1, 300)));
            }
            var region = damage(inputs);
            var copy = new Region();
            copy.addAll(region);
            copy.addAll(region);
            assertEquals(region.area(), copy.area());
        }
    }

    private static Surface.Clip r(int x, int y, int w, int h) {
        return new Surface.Clip(x, y, x + w, y + h);
    }

    /// Every changed pixel is drawn exactly once, even when rectangles overlap or the slots fill.
    private static Region damage(List<Surface.Clip> inputs) {
        var region = new Region();
        inputs.forEach(region::add);
        var rects = region.rects();
        assertTrue(rects.size() <= Region.MAX);
        for (var i = 0; i < rects.size(); i++) {
            for (var j = 0; j < i; j++) assertTrue(rects.get(i).intersect(rects.get(j)).isEmpty());
        }
        for (var input : inputs) {
            assertEquals(input.area(), rects.stream().mapToLong(r -> input.intersect(r).area()).sum());
        }
        return region;
    }
}
