package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class UiScrollTest extends UiTestSupport {
    @Test
    void thumbOverlaysFullWidthContentAndFadesAfterLeaving() {
        var scroll = new Object();
        this.input.mouseX = 60;
        this.input.mouseY = -1;
        App app = ui -> ui.scroll(scroll, 100, () -> {
            assertEquals(200, ui.availableWidth());
            ui.space(400);
        });

        this.frameAt(app, 0);
        assertTrue(this.ui.commands().isEmpty());
        assertFalse(this.ui.needsFrame());
        this.input.mouseY = 50;
        this.frameAt(app, 10);
        this.frameAt(app, 200);
        assertEquals(6, this.thumb().w());
        assertEquals(77, this.thumb().fill() >>> 24);

        this.input.mouseX = 195;
        this.frameAt(app, 210);
        this.frameAt(app, 400);
        assertEquals(10, this.thumb().w());
        assertEquals(128, this.thumb().fill() >>> 24);

        this.input.mouseY = 110;
        this.frameAt(app, 410);
        assertEquals(1_010_000_000L, this.ui.nextWakeNanos());
        this.frameAt(app, 1010);
        assertTrue(this.ui.needsFrame());
        this.frameAt(app, 1200);
        assertFalse(this.ui.needsFrame());
        assertTrue(this.ui.commands().isEmpty());
    }

    @Test
    void hiddenBarAllowsWheelAndKeyboardAndDoesNotReserveWidth() {
        var scroll = new Object();
        this.input.mouseX = 80;
        this.input.mouseY = 50;
        var options = new ScrollOptions(ScrollOptions.Scrollbar.NEVER, true);
        App app = ui -> ui.scroll(scroll, 100, options, () -> {
            assertEquals(200, ui.availableWidth());
            ui.space(400);
        });
        this.input.scrollY = -35;
        this.frameAt(app, 0);
        assertEquals(35, this.ui.scrollOffset(scroll));
        this.tab(app, false);
        this.input.key = Input.Key.END;
        this.frameAt(app, 20);
        assertEquals(300, this.ui.scrollOffset(scroll));
        assertTrue(this.ui.commands().isEmpty());
    }

    @Test
    void thumbCapturesDragWithoutActivatingCoveredRowOrStealingFocus() {
        var scroll = new Object();
        var clicks = new int[1];
        var edit = new TextFieldState("");
        this.ui.reducedMotion(true);
        App app = ui -> {
            ui.editText(edit, "", null);
            ui.scroll(scroll, 100, () -> {
                if (ui.navItem("First", false)) clicks[0]++;
                ui.space(300);
            });
        };
        this.frameAt(app, 0);
        this.tab(app, false);
        this.input.mouseX = 193;
        this.input.mouseY = 43;
        this.input.down = this.input.pressed = true;
        this.frameAt(app, 10);
        this.input.mouseY = 92;
        this.input.dragged = true;
        this.frameAt(app, 20);
        this.input.down = false;
        this.input.released = true;
        this.frameAt(app, 30);

        assertTrue(this.ui.scrollOffset(scroll) > 0);
        assertEquals(0, clicks[0]);
        this.input.text = "a";
        this.frameAt(app, 40);
        assertEquals("a", edit.text());
    }

    @Test
    void autoGutterKeepsWidthAndScrollModeOnlyShowsAtEdgeOrDuringScroll() {
        var scroll = new Object();
        this.ui.reducedMotion(true);
        App auto = ui -> ui.scroll(scroll, 100, new ScrollOptions(ScrollOptions.Scrollbar.AUTO, true), () -> {
            assertEquals(186, ui.availableWidth());
            ui.space(400);
        });
        this.frameAt(auto, 0);
        assertEquals(6, this.thumb().w());

        var edgeScroll = new Object();
        App edge = ui -> ui.scroll(edgeScroll, 100, new ScrollOptions(ScrollOptions.Scrollbar.SCROLL, false),
                () -> ui.space(400));
        this.input.mouseX = 80;
        this.input.mouseY = 50;
        this.frameAt(edge, 10);
        assertTrue(this.ui.commands().isEmpty());
        this.input.scrollY = -15;
        this.frameAt(edge, 20);
        assertEquals(6, this.thumb().w());
        this.input.mouseX = 195;
        this.frameAt(edge, 30);
        assertEquals(10, this.thumb().w());

        this.frameAt(ui -> ui.scroll(scroll, 100, new ScrollOptions(ScrollOptions.Scrollbar.AUTO, false),
                () -> ui.space(20)), 40);
        assertTrue(this.ui.commands().isEmpty());
    }

    private void frameAt(App app, long milliseconds) {
        assertTrue(this.ui.buildAt(app, this.input, 200, 240, milliseconds * 1_000_000));
    }

    private Cmd.Box thumb() {
        var clipped = (Cmd.Clipped) this.ui.commands().getLast();
        return (Cmd.Box) clipped.content();
    }
}
