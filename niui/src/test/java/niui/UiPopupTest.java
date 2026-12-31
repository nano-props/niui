package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class UiPopupTest extends UiTestSupport {
    @Test
    void dialogCentersOnFirstBuildAndTracksContentAndWindowHeight() {
        var dialog = new Object();
        var extra = new float[] {0};
        var saved = new int[1];
        App app = ui -> ui.dialog(dialog, "Settings", () -> {
            ui.space(extra[0]);
            if (ui.button("Save", ButtonVariant.PRIMARY)) saved[0]++;
        });
        this.ui.openDialog(dialog);
        this.frame(app);
        var initial = this.dialogPanel();
        assertEquals(240f, 2 * initial.y() + initial.h());

        extra[0] = 36;
        this.frame(app);
        var resized = this.dialogPanel();
        assertEquals(initial.y() - 18, resized.y());
        assertEquals(240f, 2 * resized.y() + resized.h());

        assertTrue(this.ui.build(app, this.input, 200, 320));
        assertEquals(320f, 2 * this.dialogPanel().y() + resized.h());
        var button = this.ui.commands().stream()
                .filter(command -> command instanceof Cmd.Text text && text.text().equals("Save"))
                .findFirst().orElseThrow();
        this.input.mouseX = button.x() + button.w() / 2;
        this.input.mouseY = button.y() + button.h() / 2;
        this.input.pressed = this.input.down = true;
        assertTrue(this.ui.build(app, this.input, 200, 320));
        this.input.down = false;
        this.input.released = true;
        assertTrue(this.ui.build(app, this.input, 200, 320));
        assertEquals(1, saved[0]);
        assertTrue(this.ui.isDialogOpen(dialog));
    }

    private Cmd.Box dialogPanel() {
        return (Cmd.Box) this.ui.commands().get(1);
    }

    @Test
    void selectFadesInAndOut() {
        var choices = ChoiceList.of("Light", "Dark");
        var selection = new SelectState(0);
        App app = ui -> ui.choose(selection, "Appearance", choices, false);
        this.ui.buildAt(app, this.input, 420, 240, 0);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.ui.buildAt(app, this.input, 420, 240, 100_000_000);
        assertEquals(0, this.popupAlpha());
        this.ui.buildAt(app, this.input, 420, 240, 160_000_000);
        assertEquals(191, this.popupAlpha());
        this.ui.buildAt(app, this.input, 420, 240, 220_000_000);
        assertEquals(255, this.popupAlpha());

        this.input.key = Input.Key.ESCAPE;
        this.ui.buildAt(app, this.input, 420, 240, 240_000_000);
        this.ui.buildAt(app, this.input, 420, 240, 300_000_000);
        assertEquals(64, this.popupAlpha());
        this.ui.buildAt(app, this.input, 420, 240, 360_000_000);
        assertEquals(0, this.popupAlpha());
        assertFalse(this.ui.needsFrame());
    }

    private int popupAlpha() {
        return this.ui.commands().stream()
                .filter(command -> command instanceof Cmd.Box box && box.y() > 0 && box.w() > 400)
                .mapToInt(command -> ((Cmd.Box) command).fill() >>> 24)
                .findFirst().orElse(0);
    }

    @Test
    void pointerOpenedSelectKeepsTheCurrentValueAndDoesNotShadeTheFirstOption() {
        var choices = ChoiceList.of("简体中文", "English", "日本語", "한국어");
        var selection = new SelectState(3);
        App app = ui -> ui.choose(selection, "Language", choices, false);
        this.ui.reducedMotion(true);
        assertTrue(this.ui.build(app, this.input, 420, 240));
        assertTrue(this.ui.commands().stream().anyMatch(command -> command instanceof Cmd.Box box && box.w() == 420));

        this.input.mouseX = this.input.mouseY = 12;
        this.input.down = this.input.pressed = true;
        assertTrue(this.ui.build(app, this.input, 420, 240));
        this.input.down = false;
        this.input.released = true;
        assertTrue(this.ui.build(app, this.input, 420, 240));
        assertFalse(this.ui.commands().stream().map(UiPopupTest::unclip)
                .anyMatch(command -> command instanceof Cmd.Box box && box.fill() == this.ui.theme().selection()));
        this.input.key = Input.Key.ENTER;
        assertTrue(this.ui.build(app, this.input, 420, 240));
        assertEquals(3, selection.index());
    }

    @Test
    void keyboardStartsAtTheSelectedRowEvenWhenItIsBelowTheInitialViewport() {
        var choices = new ChoiceList(java.util.stream.IntStream.range(0, 24).mapToObj(Integer::toString).toList());
        var selection = new SelectState(19);
        App app = ui -> ui.choose(selection, "Choose", choices, false);
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.key = Input.Key.DOWN;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(20, selection.index());
    }

    @Test
    void selectUsesAnchoredMenuAndKeyboard() {
        var selection = new SelectState(-1);
        var choices = ChoiceList.of("Markdown", "Plain text");
        App app = ui -> ui.choose(selection, "Format", choices, false);
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.key = Input.Key.DOWN;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(1, selection.index());
    }

    @Test
    void selectReportsAndRedrawsWhenItsSnapshotInvalidatesTheSelection() {
        var selection = new SelectState(1);
        var choices = ChoiceList.of("Markdown");
        var changes = new int[1];
        this.frame(ui -> {
            ui.text("Selection " + selection.index());
            if (ui.choose(selection, "Format", choices, false)) changes[0]++;
        });
        assertEquals(-1, selection.index());
        assertEquals(1, changes[0]);
        assertTrue(this.ui.commands().stream()
                .anyMatch(command -> command instanceof Cmd.Text text && text.text().equals("Selection -1")));
    }

    @Test
    void selectSettlesWhenTheAppKeepsAnIndexOutsideTheCurrentChoices() {
        var choices = ChoiceList.of("Markdown");
        var key = new Object();
        App app = ui -> assertEquals(-1, ui.select(key, 1, "Choose a format", choices));

        assertTrue(this.ui.build(app, this.input, 420, 240));
        assertFalse(this.ui.needsFrame());
    }

    @Test
    void searchableChoiceFiltersAndReturnsOriginalIndex() {
        var selection = new SelectState(-1);
        var choices = ChoiceList.of("Markdown", "Plain text", "PDF");
        App app = ui -> ui.choose(selection, "Format", choices, true);
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.text = "pdf";
        this.frame(app);
        this.input.key = Input.Key.DOWN;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(2, selection.index());
    }

    @Test
    void searchableChoicesCacheMatchesUntilTheQueryOrSnapshotChanges() {
        var labels = new ArrayList<>(List.of("Markdown", "Plain text", "PDF"));
        var choices = new ChoiceList(labels);
        labels.set(2, "HTML");
        assertEquals("PDF", choices.label(2));

        var selection = new SelectState(-1);
        selection.filter.text(" PDF ");
        var match = selection.matches(choices);
        assertEquals(1, match.size());
        assertEquals(2, match.index(0));
        assertEquals(0, match.row(2));
        assertEquals(-1, match.row(1));
        selection.filter.text("pdf");
        assertSame(match, selection.matches(choices));
        assertEquals(0, selection.matches(new ChoiceList(labels)).size());

        selection.filter.text("text");
        var updated = selection.matches(choices);
        assertNotSame(match, updated);
        assertEquals(1, updated.index(0));
    }

    @Test
    void openMenuDismissesOutsideWithoutActivatingBackground() {
        var invoked = new int[1];
        var choices = ChoiceList.of("Open");
        App app = ui -> {
            ui.menu("actions", "Actions", choices);
            if (ui.button("Background", ButtonVariant.PRIMARY)) invoked[0]++;
        };
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.mouseX = 10;
        this.input.mouseY = 34;
        // Outside the popup (placed 4px below the 32px trigger), over the background button.
        this.input.pressed = this.input.down = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(0, invoked[0]);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void menuActivatesTheHighlightedKeyboardTarget(boolean tabBeforeActivation) {
        var selected = new int[] {-1};
        var choices = ChoiceList.of("Open", "Archive", "Delete");
        App app = ui -> {
            var picked = ui.menu("actions", "Actions", choices);
            if (picked >= 0) selected[0] = picked;
        };
        this.ui.reducedMotion(true);
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.key = Input.Key.DOWN;
        this.frame(app);
        if (tabBeforeActivation) this.tab(app, false);
        var commands = this.ui.commands().stream().map(UiPopupTest::unclip).toList();
        var highlighted = commands.stream()
                .filter(command -> command instanceof Cmd.Box box && box.fill() == this.ui.theme().selection())
                .toList();
        assertEquals(1, highlighted.size());
        var row = highlighted.getFirst();
        var expected = tabBeforeActivation ? 2 : 1;
        assertTrue(commands.stream()
                .anyMatch(command -> command instanceof Cmd.Text text && text.y() >= row.y()
                        && text.y() + text.h() <= row.y() + row.h()
                        && text.text().equals(choices.label(expected))));
        this.input.key = tabBeforeActivation ? Input.Key.ENTER : Input.Key.SPACE;
        this.frame(app);
        assertEquals(expected, selected[0]);
    }

    @Test
    void contextMenuUsesTheVisibleTargetAndDeliversOnlyOneAction() {
        var choices = ChoiceList.of("Copy package", "Update package");
        var picked = new ArrayList<Integer>();
        var backgroundClicks = new int[1];
        App app = ui -> ui.container(ContainerStyle.column()).width(100).height(20).children(() -> {
            var action = ui.contextMenu("package", choices, () -> {
                if (ui.button("Package", ButtonVariant.GHOST)) backgroundClicks[0]++;
            });
            if (action >= 0) picked.add(action);
        });
        this.ui.reducedMotion(true);
        this.frame(app);
        this.input.mouseX = 10;
        this.input.mouseY = 25;
        this.input.secondaryPressed = true;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(List.of(), picked);

        this.input.mouseY = 10;
        this.input.secondaryPressed = true;
        this.frame(app);
        this.input.key = Input.Key.DOWN;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.frame(app);
        assertEquals(List.of(1), picked);
        assertEquals(0, backgroundClicks[0]);

        this.input.secondaryPressed = true;
        this.frame(app);
        this.input.key = Input.Key.ESCAPE;
        this.frame(app);
        this.input.key = Input.Key.DOWN;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(List.of(1), picked);
    }

    @Test
    void actionMenuAcceptsASingleRowWithCompactThemeMetrics() {
        var theme = Theme.LIGHT;
        var compact = new Theme(theme.background(), theme.surface(), theme.border(), theme.text(), theme.muted(),
                theme.accent(), theme.accentHover(), theme.accentPressed(), theme.onAccent(), theme.focus(),
                theme.hover(), theme.pressed(), theme.selection(), new Theme.Metrics(24, 18, 4, 6, 10, 6));
        var choices = ChoiceList.of("Copy");
        var picked = new ArrayList<Integer>();
        App app = ui -> {
            ui.theme(compact);
            var action = ui.menu("compact", "Actions", choices);
            if (action >= 0) picked.add(action);
        };
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(List.of(0), picked);
    }

    @Test
    void secondaryPressReplacesAnOpenMenuOnlyOutsideItsPanel() {
        var first = ChoiceList.of("Copy first");
        var second = ChoiceList.of("Copy second");
        var picked = new ArrayList<String>();
        App app = ui -> {
            if (ui.contextMenu("first", first, () -> ui.space(20)) >= 0) picked.add("first");
            if (ui.contextMenu("second", second, () -> ui.space(150)) >= 0) picked.add("second");
        };
        this.ui.reducedMotion(true);
        this.frame(app);
        this.input.mouseX = 20;
        this.input.mouseY = 10;
        this.input.secondaryPressed = true;
        this.frame(app);

        this.input.mouseY = 30;
        this.input.secondaryPressed = true;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(List.of("first"), picked);

        this.input.mouseY = 10;
        this.input.secondaryPressed = true;
        this.frame(app);
        this.input.mouseY = 110;
        this.input.secondaryPressed = true;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(List.of("first", "second"), picked);
    }

    @Test
    void actionMenuCanNavigateBeyondItsVisibleRows() {
        var selected = new int[] {-1};
        var labels = new ChoiceList(java.util.stream.IntStream.range(0, 20).mapToObj(i -> "Action " + i).toList());
        App app = ui -> {
            var picked = ui.menu("actions", "Actions", labels);
            if (picked >= 0) selected[0] = picked;
        };
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        for (var i = 0; i < 14; i++) {
            this.input.key = Input.Key.DOWN;
            this.frame(app);
        }
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(14, selected[0]);
    }

    @Test
    void movingKeyedMenusKeepsFocusOnTheSameTrigger() {
        var items = ChoiceList.of("Run");
        var order = new ArrayList<>(List.of("First", "Second"));
        var activated = new ArrayList<String>();
        App app = ui -> {
            for (var name : order) {
                if (ui.menu(name, name, items) >= 0) activated.add(name);
            }
        };
        this.frame(app);
        this.tab(app, false);
        this.tab(app, false);
        Collections.swap(order, 0, 1);
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(List.of("Second"), activated);
    }

    @Test
    void aPopupClosesWhenItsAnchorLeavesTheWindow() {
        var items = ChoiceList.of("Archive");
        var offset = new int[1];
        App app = ui -> {
            ui.space(offset[0]);
            ui.menu("actions", "Actions", items);
        };
        this.ui.reducedMotion(true);
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertTrue(this.ui.commands().stream().map(UiPopupTest::unclip)
                .anyMatch(cmd -> cmd instanceof Cmd.Text text && text.text().equals("Archive")));

        offset[0] = 250;
        this.frame(app);
        assertTrue(this.ui.commands().stream().map(UiPopupTest::unclip)
                .noneMatch(cmd -> cmd instanceof Cmd.Text text && text.text().equals("Archive")));
    }

    @Test
    void replacingChoicesBetweenPressAndReleaseCancelsTheClick() {
        var options = new ChoiceList[] {ChoiceList.of("Duplicate", "Open")};
        var invoked = new ArrayList<String>();
        App app = ui -> {
            var selected = ui.menu("actions", "Actions", options[0]);
            if (selected >= 0) invoked.add(options[0].label(selected));
        };
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.mouseX = 30;
        this.input.mouseY = 52;
        this.input.pressed = this.input.down = true;
        this.frame(app);

        options[0] = ChoiceList.of("Delete", "Open");
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertTrue(invoked.isEmpty());

        this.input.pressed = this.input.down = true;
        this.frame(app);
        this.input.down = false;
        this.input.released = true;
        this.frame(app);
        assertEquals(List.of("Delete"), invoked);
    }

    @Test
    void compactComboBoxKeepsChoicesReachable() {
        var selection = new SelectState(-1);
        var items = ChoiceList.of("One", "Two");
        App app = ui -> ui.choose(selection, "Choose", items, true);
        assertTrue(this.ui.build(app, this.input, 300, 92));
        for (var key : List.of(Input.Key.TAB, Input.Key.ENTER, Input.Key.DOWN, Input.Key.ENTER)) {
            this.input.key = key;
            assertTrue(this.ui.build(app, this.input, 300, 92));
        }
        assertEquals(1, selection.index());
    }

    @Test
    void popupDismissalRestoresFocusToItsDialog() {
        var dialog = new Object();
        this.ui.openDialog(dialog);
        var invoked = new ArrayList<Integer>();
        var items = ChoiceList.of("Run");
        App app = ui -> ui.dialog(dialog, "Dialog", () -> {
            var selected = ui.menu("actions", "Actions", items);
            if (selected >= 0) invoked.add(selected);
        });
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.key = Input.Key.ESCAPE;
        this.frame(app);
        assertTrue(this.ui.isDialogOpen(dialog));
        assertTrue(invoked.isEmpty());

        this.input.key = Input.Key.ENTER;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals(List.of(0), invoked);
        assertTrue(this.ui.isDialogOpen(dialog));
    }

    private static Cmd unclip(Cmd command) {
        while (command instanceof Cmd.Clipped clipped) command = clipped.content();
        return command;
    }
}
