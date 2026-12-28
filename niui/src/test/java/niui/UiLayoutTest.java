package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class UiLayoutTest extends UiTestSupport {
    @Test
    void scrollClipsContentAndConsumesWheel() {
        var state = new ScrollState();
        var activations = new int[1];
        App app = ui -> ui.scroll(state, 42, () -> {
            ui.button("First", ButtonVariant.SECONDARY);
            ui.button("Second", ButtonVariant.SECONDARY);
            if (ui.button("Third", ButtonVariant.SECONDARY)) activations[0]++;
        });
        this.frame(app);
        assertTrue(this.ui.commands().getFirst() instanceof Cmd.Clipped clip && clip.h() == 42,
                "Scroll children should share the viewport clip");
        this.input.mouseX = 10;
        this.input.mouseY = 84;
        this.input.down = this.input.pressed = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(0, activations[0], "An offscreen button must not respond to clicks");
        this.input.mouseY = 20;
        this.input.scrollY = -56;
        this.frame(app);
        assertEquals(56, state.offset(), "Wheel distance should be applied once");
        this.input.mouseY = 24;
        this.input.down = this.input.pressed = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(1, activations[0], "A formerly clipped button should respond when scrolled into view");
    }

    @Test
    void virtualListBuildsVisibleRowsOnly() {
        var state = new ScrollState();
        var visible = new java.util.ArrayList<Integer>();
        App app = ui -> ui.virtualList(state, 84, 30, 20_000, Integer::valueOf, index -> {
            visible.add(index);
            ui.navItem("Row " + index, false);
        });
        this.frame(app);
        assertEquals(List.of(0, 1, 2), visible);
        assertTrue(this.ui.commands().size() < 20);

        visible.clear();
        state.offset(300_025);
        this.frame(app);
        assertEquals(List.of(10_000, 10_001, 10_002, 10_003), visible);
        assertTrue(this.ui.commands().size() < 20);
    }

    @Test
    void virtualListBuildsOnlyRowsInsideAncestorViewport() {
        var outer = new ScrollState();
        var inner = new ScrollState();
        var visible = new ArrayList<Integer>();
        App app = ui -> ui.scroll(outer, 100, () -> {
            ui.space(396);
            ui.virtualList(inner, 360_000, 36, 10_000, Integer::valueOf, visible::add);
        });
        this.frame(app);
        assertTrue(visible.isEmpty());

        outer.offset(480);
        this.frame(app);
        assertEquals(List.of(2, 3, 4), visible);
    }

    @Test
    void topLevelCardsStackAndAdvanceTheLayout() {
        this.frame(ui -> {
            ui.card(140, () -> ui.heading("First"));
            ui.card(120, () -> ui.heading("Second"));
            ui.text("After");
        });
        var cards = this.ui.commands().stream()
                .filter(Cmd.Box.class::isInstance)
                .map(Cmd.Box.class::cast)
                .toList();
        assertEquals(2, cards.size());
        var first = cards.getFirst();
        var second = cards.getLast();
        assertEquals(100, first.x() + first.w() / 2);
        assertEquals(100, second.x() + second.w() / 2);
        assertTrue(second.y() >= first.y() + first.h());
        assertTrue(this.ui.commands().getLast().y() >= second.y() + second.h());
    }

    @Test
    void scrollbarChangesDoNotMoveFocusToAnotherAction() {
        var scroll = new ScrollState();
        var expanded = new boolean[1];
        var activated = new String[1];
        App app = u -> {
            u.scroll(scroll, 40, () -> u.space(expanded[0] ? 100 : 20));
            if (u.button("Archive", ButtonVariant.SECONDARY)) activated[0] = "Archive";
            if (u.button("Publish", ButtonVariant.PRIMARY)) activated[0] = "Publish";
        };

        this.frame(app);
        this.tab(app, true);
        expanded[0] = true;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals("Publish", activated[0]);

        activated[0] = null;
        expanded[0] = false;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals("Publish", activated[0]);
    }

    @Test
    void scrollbarKeepsItsFocusWhenContentAddsAControl() {
        var scroll = new ScrollState();
        var expanded = new boolean[1];
        App app = u -> u.scroll(scroll, 40, () -> {
            if (expanded[0]) u.button("Details", ButtonVariant.SECONDARY);
            u.space(100);
        });
        this.frame(app);
        this.tab(app, true);
        expanded[0] = true;
        this.frame(app);
        this.input.key = Input.Key.END;
        this.frame(app);
        assertTrue(scroll.offset() > 0);
    }
}
