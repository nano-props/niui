package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class UiFocusTest extends UiTestSupport {
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void tabContinuesFromDisabledControl(boolean backwards) {
        var form = new App() {
            boolean canReset = true;

            @Override
            public void ui(Ui ui) {
                ui.button("Previous", ButtonVariant.SECONDARY);
                if (ui.button("Reset", ButtonVariant.SECONDARY, this.canReset)) this.canReset = false;
                ui.button("Next", ButtonVariant.SECONDARY);
            }
        };
        this.frame(form);
        this.tab(form, backwards);
        this.tab(form, backwards);
        assertEquals(30, this.focusRingY(), "Reset should be focused");

        this.input.key = Input.Key.ENTER;
        this.frame(form);
        assertEquals(-1, this.focusRingY(), "A disabled button should have no focus ring");
        this.tab(form, backwards);
        assertEquals(backwards ? -2 : 62, this.focusRingY(), "Tab should continue from Reset");
    }

    @Test
    void focusRingKeepsCommandPosition() {
        Widget<Boolean> component = ui -> ui.button("Button", ButtonVariant.SECONDARY);
        App button = ui -> ui.add(component);
        this.frame(button);
        var before = List.copyOf(this.ui.commands());
        this.tab(button, false);
        var after = List.copyOf(this.ui.commands());
        assertEquals(before.size(), after.size(), "Focusing a button should keep the command count");
        assertEquals(before.subList(1, before.size()), after.subList(1, after.size()),
                "Only the focus ring should change");
        assertEquals(-2, this.focusRingY(), "The focus ring should be visible");

        this.input.mouseX = 190;
        this.input.mouseY = 190;
        this.input.pressed = this.input.down = true;
        this.frame(button);
        assertEquals(before, this.ui.commands(), "Removing focus should restore the original commands");
    }

    @Test
    void keyedComponentsKeepTheirFocus() {
        var buttons = new App() {
            boolean reversed;
            String activated;

            @Override
            public void ui(Ui ui) {
                this.button(ui, this.reversed ? "Second" : "First");
                this.button(ui, this.reversed ? "First" : "Second");
            }

            private void button(Ui ui, String name) {
                ui.key(name, () -> {
                    if (ui.add(component -> component.button(name, ButtonVariant.SECONDARY))) this.activated = name;
                });
            }
        };
        this.frame(buttons);
        this.tab(buttons, false);
        this.tab(buttons, false);

        buttons.reversed = true;
        this.frame(buttons);
        this.input.key = Input.Key.ENTER;
        this.frame(buttons);
        assertEquals("Second", buttons.activated, "Focus should follow the keyed component after reordering");
    }

    @Test
    void dialogBlocksBackgroundAndReturnsFocus() {
        var dialog = new Object();
        var background = new int[1];
        var foreground = new int[1];
        App app = ui -> {
            if (ui.button("Open", ButtonVariant.SECONDARY)) {
                background[0]++;
                ui.openDialog(dialog);
            }
            ui.dialog(dialog, "Dialog", () -> {
                if (ui.button("Confirm", ButtonVariant.SECONDARY)) foreground[0]++;
            });
        };
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertTrue(this.ui.isDialogOpen(dialog) && background[0] == 1, "The trigger should open the dialog");
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertTrue(foreground[0] == 1 && background[0] == 1, "Modal keyboard activation must stay in the dialog");
        this.input.key = Input.Key.ESCAPE;
        this.frame(app);
        assertFalse(this.ui.isDialogOpen(dialog), "Escape should close the dialog");
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertTrue(this.ui.isDialogOpen(dialog) && background[0] == 2, "Closing the dialog should restore trigger focus");
    }

    @Test
    void programmaticDialogChangesDoNotRedirectPendingKeyboardActivation() {
        var dialog = new Object();
        var background = new int[1];
        App app = ui -> {
            if (ui.button("Delete", ButtonVariant.DANGER)) background[0]++;
            ui.dialog(dialog, "Confirm", () -> ui.button("Cancel", ButtonVariant.SECONDARY));
        };
        this.frame(app);
        this.tab(app, false);

        this.ui.openDialog(dialog);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertTrue(this.ui.isDialogOpen(dialog));
        assertEquals(0, background[0]);

        this.ui.closeDialog(dialog);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(0, background[0]);

        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(1, background[0], "A new event should reach the restored focus");
    }

    @Test
    void openingADialogBetweenPressAndReleaseCancelsBackgroundCapture() {
        var dialog = new Object();
        var background = new int[1];
        App app = ui -> {
            if (ui.button("Delete", ButtonVariant.DANGER)) background[0]++;
            ui.dialog(dialog, "Confirm", () -> ui.button("Cancel", ButtonVariant.SECONDARY));
        };
        this.frame(app);
        this.input.mouseX = 10;
        this.input.mouseY = 10;
        this.input.down = this.input.pressed = true;
        this.frame(app);

        this.ui.openDialog(dialog);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertTrue(this.ui.isDialogOpen(dialog));
        assertEquals(0, background[0]);
    }

    @Test
    void siblingDialogsStackInOpeningOrder() {
        App app = ui -> {
            ui.dialog("first", "First", () -> {});
            ui.dialog("second", "Second", () -> {});
        };
        this.ui.openDialog("second");
        this.frame(app);
        this.ui.openDialog("first");
        this.frame(app);

        this.input.key = Input.Key.ESCAPE;
        this.frame(app);
        assertFalse(this.ui.isDialogOpen("first"));
        assertTrue(this.ui.isDialogOpen("second"));
    }

    @Test
    void nestedDialogsRestoreFocusOneLayerAtATime() {
        var outer = new Object();
        var inner = new Object();
        var confirmed = new int[1];
        App app = ui -> {
            if (ui.button("Open outer", ButtonVariant.SECONDARY)) ui.openDialog(outer);
            ui.dialog(outer, "Outer", () -> {
                if (ui.button("Open inner", ButtonVariant.SECONDARY)) ui.openDialog(inner);
                ui.dialog(inner, "Inner", () -> {
                    if (ui.button("Confirm", ButtonVariant.PRIMARY)) confirmed[0]++;
                });
            });
        };
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(1, confirmed[0]);

        this.input.key = Input.Key.ESCAPE;
        this.frame(app);
        assertTrue(this.ui.isDialogOpen(outer));
        assertFalse(this.ui.isDialogOpen(inner));
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertTrue(this.ui.isDialogOpen(inner), "Focus should return to the inner dialog's trigger");

        this.input.key = Input.Key.ESCAPE;
        this.frame(app);
        this.input.key = Input.Key.ESCAPE;
        this.frame(app);
        assertFalse(this.ui.isDialogOpen(outer));
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertTrue(this.ui.isDialogOpen(outer), "Focus should return to the outer dialog's trigger");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void expandingChildrenKeepsFocusOnTheFollowingControl(boolean tree) {
        var expanded = new boolean[1];
        var activated = new ArrayList<String>();
        App app = ui -> {
            Runnable child = () -> {
                if (ui.button("Child", ButtonVariant.SECONDARY)) activated.add("Child");
            };
            expanded[0] = tree ? ui.treeItem("More", expanded[0], child)
                    : ui.collapsible("More", expanded[0], child);
            if (ui.button("After", ButtonVariant.PRIMARY)) activated.add("After");
        };
        this.frame(app);
        this.tab(app, false);
        this.tab(app, false);

        expanded[0] = true;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);

        expanded[0] = false;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(List.of("After", "After"), activated);
    }

    private float focusRingY() {
        for (var command : this.ui.commands()) {
            if (command instanceof Cmd.Box box && box.borderWidth() == 2 && box.border() == this.ui.theme().focus()) {
                return box.y();
            }
        }
        return -1;
    }

    @Test
    void neighboringAccordionsKeepSeparateKeyboardTargets() {
        var activated = new ArrayList<String>();
        App app = ui -> {
            ui.accordion(0, new String[] {"First"}, index -> {
                if (ui.button("Save", ButtonVariant.PRIMARY)) activated.add("Save");
            });
            ui.accordion(0, new String[] {"Second"}, index -> {
                if (ui.button("Delete", ButtonVariant.DANGER)) activated.add("Delete");
            });
        };
        this.frame(app);
        this.tab(app, false);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(List.of("Save"), activated);
    }

    @Test
    void aGrowingListKeepsFocusOnTheFollowingControl() {
        var rows = new ArrayList<String>();
        var selected = new int[] {-1};
        var clicked = new int[1];
        App app = ui -> {
            selected[0] = ui.list(selected[0], rows, rows::get);
            if (ui.button("After", ButtonVariant.PRIMARY)) clicked[0]++;
        };
        this.frame(app);
        this.tab(app, false);
        rows.add("New row");
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(1, clicked[0]);
        assertEquals(-1, selected[0]);
    }

    @Test
    void listFocusFollowsTheRowKeyWhenRowsMove() {
        var rows = new ArrayList<>(List.of("First", "Second"));
        var selected = new int[] {-1};
        App app = ui -> selected[0] = ui.list(selected[0], rows, rows::get);
        this.frame(app);
        this.tab(app, false);
        rows.addFirst("New row");
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals("First", rows.get(selected[0]));
    }

    @Test
    void aButtonOutsideTheWindowCannotBeFocusedOrActivated() {
        var clicked = new int[1];
        App app = ui -> {
            ui.space(150);
            if (ui.button("Offscreen", ButtonVariant.DANGER)) clicked[0]++;
        };
        this.frame(app);
        this.tab(app, false);
        assertTrue(this.focusRingY() >= 0);

        this.input.key = Input.Key.ENTER;
        assertTrue(this.ui.build(app, this.input, 200, 100));
        assertEquals(-1, this.focusRingY(), "A resize should hide an offscreen focus ring");
        this.input.key = Input.Key.TAB;
        assertTrue(this.ui.build(app, this.input, 200, 100));
        assertEquals(-1, this.focusRingY(), "Tab should skip a fully clipped control");
        this.input.key = Input.Key.ENTER;
        assertTrue(this.ui.build(app, this.input, 200, 100));
        assertEquals(0, clicked[0]);
    }
}
