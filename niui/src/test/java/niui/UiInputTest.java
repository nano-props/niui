package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class UiInputTest extends UiTestSupport {
    private static final class Cascade {
        private final SelectState[] states = new SelectState[6];
        private final ChoiceList items = ChoiceList.of("One");
        private final ChoiceList empty = ChoiceList.of();
        private boolean available = true;

        Cascade() {
            Arrays.setAll(this.states, index -> new SelectState(0));
        }

        void show(Ui ui) {
            for (var i = 0; i < this.states.length; i++) {
                var enabled = i == this.states.length - 1 ? this.available : this.states[i + 1].index() >= 0;
                ui.choose(this.states[i], "Choose", enabled ? this.items : this.empty, false);
            }
        }
    }

    @Test
    void reachingTheBuildLimitRequestsAnotherFrameWithoutInput() {
        var cascade = new Cascade();
        App app = cascade::show;
        this.frame(app);

        this.invalidateChoices(app, cascade);
        this.frame(app);
        assertTrue(Arrays.stream(cascade.states).allMatch(state -> state.index() == -1));
        assertFalse(this.ui.needsFrame());
    }

    @Test
    void waitingTextIsDeliveredOnceAndInOrder() {
        var cascade = new Cascade();
        var editor = new TextFieldState("Text");
        App app = ui -> {
            ui.editText(editor, "", null);
            cascade.show(ui);
        };
        this.frame(app);
        this.tab(app, false);

        this.input.text = "!";
        this.invalidateChoices(app, cascade);
        assertEquals("Text", editor.text());
        assertEquals("", this.input.text);

        this.input.text = "?";
        this.frame(app);
        assertEquals("Text!", editor.text());
        assertTrue(this.ui.needsFrame());
        this.frame(app);
        assertEquals("Text!?", editor.text());
        assertFalse(this.ui.needsFrame());
    }

    @Test
    void textThatArrivesAfterAWaitingTabFollowsTheNewFocus() {
        var cascade = new Cascade();
        var first = new TextFieldState("First");
        var second = new TextFieldState("Second");
        App app = ui -> {
            ui.editText(first, "", null);
            ui.editText(second, "", null);
            cascade.show(ui);
        };
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.TAB;
        this.invalidateChoices(app, cascade);

        this.input.text = "!";
        this.frame(app);
        this.frame(app);
        assertEquals("First", first.text());
        assertEquals("Second!", second.text());
        assertFalse(this.ui.needsFrame());
    }

    @Test
    void waitingReleaseStillActivatesTheCapturedButton() {
        this.ui.reducedMotion(true);
        var cascade = new Cascade();
        var saved = new int[1];
        App app = ui -> {
            if (ui.button("Save", ButtonVariant.PRIMARY)) saved[0]++;
            cascade.show(ui);
        };
        this.frame(app);
        this.input.mouseX = this.input.mouseY = 12;
        this.input.pressed = this.input.down = true;
        this.frame(app);

        this.input.down = false;
        this.input.released = true;
        this.invalidateChoices(app, cascade);
        assertEquals(0, saved[0]);

        this.input.mouseX = 190;
        assertFalse(this.ui.build(app, this.input, 200, 240));
        assertEquals(1, saved[0], "The release should use the original pointer position");
        this.frame(app);
        assertEquals(1, saved[0]);
        assertFalse(this.ui.needsFrame());
    }

    @Test
    void anUnboundPressIsNotReplayedOverAReplacementButton() {
        var cascade = new Cascade();
        var replaced = new boolean[1];
        var deleted = new int[1];
        App app = ui -> {
            var label = replaced[0] ? "Delete" : "Save";
            ui.key(label, () -> {
                if (ui.button(label, ButtonVariant.PRIMARY) && replaced[0]) deleted[0]++;
            });
            cascade.show(ui);
        };
        this.frame(app);
        this.input.mouseX = this.input.mouseY = 12;
        this.input.pressed = this.input.down = true;
        this.invalidateChoices(app, cascade);

        replaced[0] = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(0, deleted[0]);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void aWaitingEventIsCancelledWhenItsTargetOrLayerChanges(boolean openDialog) {
        var cascade = new Cascade();
        var first = new TextFieldState("First");
        var second = new TextFieldState("Second");
        var state = new TextFieldState[] {first};
        var dialog = new Object();
        App app = ui -> {
            ui.editText(state[0], "", null);
            cascade.show(ui);
            ui.dialog(dialog, "Confirm", () -> ui.text("Dialog content"));
        };
        this.frame(app);
        this.tab(app, false);
        this.input.text = "!";
        this.invalidateChoices(app, cascade);

        if (openDialog) this.ui.openDialog(dialog);
        else state[0] = second;
        this.frame(app);
        assertEquals("First", first.text());
        assertEquals("Second", second.text());
        assertFalse(this.ui.needsFrame());
    }

    @Test
    void inputOverflowCancelsTheBacklogAndLeavesTheEditorUsable() {
        var editor = new TextFieldState("");
        var stalled = new boolean[1];
        var passes = new int[1];
        App app = ui -> {
            ui.editText(editor, "", null);
            if (stalled[0]) {
                // Keep changing a measured child on every pass so input stays queued.
                ui.row().fillWidth().alignItems(Container.Alignment.CENTER)
                        .children(() -> ui.space(++passes[0] % 2));
            }
        };
        this.frame(app);
        this.tab(app, false);

        stalled[0] = true;
        for (var i = 0; i < 33; i++) {
            this.input.text = "x";
            assertFalse(this.ui.build(app, this.input, 200, 240));
        }
        stalled[0] = false;
        this.frame(app);
        assertEquals("", editor.text());

        this.input.text = "!";
        this.frame(app);
        assertEquals("!", editor.text());
        assertFalse(this.ui.needsFrame());
    }

    private void invalidateChoices(App app, Cascade cascade) {
        cascade.available = false;
        assertFalse(this.ui.build(app, this.input, 200, 240));
        assertTrue(this.ui.needsFrame());
    }
}
