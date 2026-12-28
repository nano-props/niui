package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import niui.icons.Icon;
import niui.icons.Icons;
import org.junit.jupiter.api.Test;

final class IconsTest {
    @Test
    void catalogDecodesEveryShapeAndProvidesSearchMetadata() {
        assertEquals(313, Icons.values().length);
        assertEquals(313L, Arrays.stream(Icons.values()).map(Icons::label).distinct().count());
        for (var icon : Icons.values()) {
            var strokes = icon.strokes();
            assertFalse(strokes.isEmpty(), icon.label());
            assertSame(strokes, icon.strokes());
            for (var stroke : strokes) {
                switch (stroke) {
                    case Icon.Line(var x1, var y1, var x2, var y2) -> {
                        assertTrue(Float.isFinite(x1) && Float.isFinite(y1));
                        assertTrue(Float.isFinite(x2) && Float.isFinite(y2));
                    }
                    case Icon.Circle(var x, var y, var radius) -> {
                        assertTrue(Float.isFinite(x) && Float.isFinite(y));
                        assertTrue(Float.isFinite(radius) && radius >= 0);
                    }
                    case Icon.Arc(var x, var y, var radius, var start, var sweep) -> {
                        assertTrue(Float.isFinite(x) && Float.isFinite(y));
                        assertTrue(Float.isFinite(radius) && radius >= 0);
                        assertTrue(Float.isFinite(start) && sweep > 0 && sweep <= 360);
                    }
                }
            }
        }
        assertEquals(Icons.Category.ACTIONS, Icons.SEARCH.category());
        assertTrue(Icons.SEARCH.keywords().contains("find"));
    }
}
