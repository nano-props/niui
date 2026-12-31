package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

final class UiTextTest extends UiTestSupport {
    @Test
    void keyedInputKeepsItsCaretWhileTheAppOwnsAndCanReplaceTheValue() {
        var value = new String[] {"abc"};
        App app = ui -> value[0] = ui.textInput("name", value[0], "Name").text();
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.LEFT;
        this.frame(app);
        this.input.text = "x";
        this.frame(app);
        assertEquals("abxc", value[0]);

        value[0] = "new";
        this.input.text = "!";
        this.frame(app);
        assertEquals("new!", value[0]);
    }

    @Test
    void textFieldEditsCharacters() {
        var state = new TextFieldState("A");
        App app = ui -> ui.editText(state, "Name", null);
        this.frame(app);
        this.tab(app, false);
        this.input.text = "𠮷";
        this.frame(app);
        assertEquals("A𠮷", state.text(), "An input event should insert exactly once");
        this.input.key = Input.Key.BACKSPACE;
        this.frame(app);
        assertEquals("A", state.text(), "Backspace should remove the entire Unicode character");
        this.input.key = Input.Key.HOME;
        this.frame(app);
        this.input.text = "B";
        this.frame(app);
        assertEquals("BA", state.text(), "Home should move the caret to the start");
    }

    @Test
    void replacingTheFocusedEditorDoesNotEditOrSubmitTheReplacement() {
        var first = new TextFieldState("First");
        var second = new TextFieldState("Second");
        var editing = new TextFieldState[] {first};
        var submissions = new int[1];
        App app = ui -> {
            if (ui.editText(editing[0], "Document", null).submitted()) submissions[0]++;
        };
        this.frame(app);
        this.tab(app, false);

        editing[0] = second;
        this.input.key = Input.Key.BACKSPACE;
        this.frame(app);
        this.input.key = Input.Key.ENTER;
        this.frame(app);
        assertEquals("First", first.text());
        assertEquals("Second", second.text());
        assertEquals(0, submissions[0]);

        this.tab(app, false);
        this.input.text = "!";
        this.frame(app);
        assertEquals("Second!", second.text());
    }

    @Test
    void replacingAnEditorCancelsItsPointerCapture() {
        var original = new TextFieldState("abcdef");
        var replacement = new TextFieldState("ghijkl");
        var editing = new TextFieldState[] {original};
        App app = ui -> ui.editText(editing[0], "", null);
        this.frame(app);
        this.input.mouseX = 8;
        this.input.mouseY = 12;
        this.input.pressed = this.input.down = true;
        this.frame(app);
        assertEquals(0, original.caret);

        editing[0] = replacement;
        this.input.mouseX = 22;
        this.input.dragged = true;
        this.frame(app);
        assertFalse(replacement.hasSelection());
        assertEquals(replacement.text().length(), replacement.caret);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void arrowsCollapseSelectionToItsEdge(boolean right) {
        var state = new TextFieldState("abcdef");
        App app = ui -> ui.editText(state, "", null);
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.HOME;
        this.frame(app);
        for (var i = 0; i < 2; i++) {
            this.input.key = Input.Key.RIGHT;
            this.input.shift = true;
            this.frame(app);
        }
        assertEquals(0, state.selectionStart());
        assertEquals(2, state.selectionEnd());
        this.input.key = right ? Input.Key.RIGHT : Input.Key.LEFT;
        this.frame(app);
        assertFalse(state.hasSelection());
        assertEquals(right ? 2 : 0, state.caret);
    }

    @Test
    void textSelectionSupportsCopyCutAndPaste() {
        var clipboard = new Clipboard() {
            String text = "";

            @Override
            public String readText() { return this.text; }

            @Override
            public boolean writeText(String text) {
                this.text = text;
                return true;
            }
        };
        this.input.clipboard = clipboard;
        var state = new TextFieldState("abc");
        App app = ui -> ui.editText(state, "", null);
        this.frame(app);
        this.tab(app, false);
        this.input.key = Input.Key.LEFT;
        this.input.shift = true;
        this.frame(app);
        this.input.key = Input.Key.COPY;
        this.frame(app);
        assertEquals("c", clipboard.text);
        this.input.key = Input.Key.CUT;
        this.frame(app);
        assertEquals("ab", state.text());
        clipboard.text = "one\ntwo";
        this.input.key = Input.Key.SELECT_ALL;
        this.frame(app);
        this.input.key = Input.Key.PASTE;
        this.frame(app);
        assertEquals("one two", state.text());
    }

    @Test
    void textFittingAvoidsMeasuringEveryPrefix() {
        var calls = new int[1];
        var ui = new Ui(new MonospaceFonts() {
            @Override
            public Metrics measure(String text, float size, boolean bold) {
                calls[0]++;
                return super.measure(text, size, bold);
            }
        });
        var longLabel = "W".repeat(4096);
        assertTrue(ui.build(u -> u.alert(longLabel, Tone.INFO), this.input, 240, 200));
        var label = (Cmd.Text) ui.commands().getLast();
        assertTrue(label.text().endsWith("…"));
        assertTrue(label.w() <= 216);
        assertTrue(calls[0] < 24, "Fitting should take logarithmically many measurements");
        calls[0] = 0;
        var editor = new TextFieldState(longLabel);
        assertTrue(ui.build(u -> u.editText(editor, "", null), this.input, 240, 200));
        assertTrue(calls[0] < 8, "Text fields should position one shaped line");
    }

    @Test
    void textFieldUsesVisualCaretAndHitTesting() {
        var fonts = new Fonts() {
            @Override
            public Metrics measure(String text, float size, boolean bold) {
                return new Metrics(text.length() * 7, 11, 3);
            }

            @Override
            public CaretOffsets caretOffsets(String text, float size, int offset) {
                var x = (text.length() - offset) * 7;
                return new CaretOffsets(x, x);
            }

            @Override
            public int textIndex(String text, float size, float x) {
                return Math.clamp(text.length() - Math.round(x / 7), 0, text.length());
            }
        };
        var ui = new Ui(fonts);
        var state = new TextFieldState("שלום");
        App app = u -> u.editText(state, "", null);
        assertTrue(ui.build(app, this.input, 240, 200));
        this.input.key = Input.Key.TAB;
        assertTrue(ui.build(app, this.input, 240, 200));
        var caret = ((Cmd.Clipped) ui.commands().getLast()).content();
        assertEquals(8, caret.x(), "The logical end of an RTL text run is on the left");

        this.input.mouseX = 36;
        this.input.mouseY = 15;
        this.input.pressed = this.input.down = true;
        assertTrue(ui.build(app, this.input, 240, 200));
        assertEquals(0, state.caret, "The right edge of the run should select its logical beginning");
        this.input.key = Input.Key.LEFT;
        assertTrue(ui.build(app, this.input, 240, 200));
        assertEquals(1, state.caret);
    }

    @Test
    void textFieldWalksEveryVisualStopAcrossMixedDirectionRuns() {
        var primary = new float[] {0, 5, 10, 15, 10, 25, 30};
        var secondary = new float[] {0, 5, 20, 15, 20, 25, 30};
        var fonts = new MonospaceFonts() {
            @Override
            public CaretOffsets caretOffsets(String text, float size, int offset) {
                return new CaretOffsets(primary[offset], secondary[offset]);
            }

            @Override
            public int textIndex(String text, float size, float x) {
                return x == 20 ? 2 : -1;
            }
        };
        var ui = new Ui(fonts);
        var state = new TextFieldState("a אב b");
        App field = u -> u.editText(state, "", null);
        assertTrue(ui.build(field, this.input, 240, 200));
        this.input.key = Input.Key.TAB;
        assertTrue(ui.build(field, this.input, 240, 200));

        for (var x = 30; x >= 0; x -= 5) {
            assertEquals(8 + x, caretX(ui));
            this.input.key = Input.Key.LEFT;
            assertTrue(ui.build(field, this.input, 240, 200));
        }
        for (var x = 0; x <= 30; x += 5) {
            assertEquals(8 + x, caretX(ui));
            this.input.key = Input.Key.RIGHT;
            assertTrue(ui.build(field, this.input, 240, 200));
        }
        assertEquals(38, caretX(ui));

        this.input.mouseX = 28;
        this.input.mouseY = 15;
        this.input.pressed = this.input.down = true;
        assertTrue(ui.build(field, this.input, 240, 200));
        assertEquals(2, state.caret);
        assertEquals(28, caretX(ui), "Clicking a split boundary should use its nearest visual position");

        this.input.down = false;
        state.anchor = 2;
        state.caret = 4;
        this.input.key = Input.Key.LEFT;
        assertTrue(ui.build(field, this.input, 240, 200));
        assertFalse(state.hasSelection());
        assertEquals(4, state.caret);
        assertEquals(18, caretX(ui));

        state.anchor = 2;
        this.input.key = Input.Key.RIGHT;
        assertTrue(ui.build(field, this.input, 240, 200));
        assertFalse(state.hasSelection());
        assertEquals(2, state.caret);
        assertTrue(state.secondary);
        assertEquals(28, caretX(ui));
    }

    private static float caretX(Ui ui) {
        return ((Cmd.Clipped) ui.commands().getLast()).content().x();
    }
}
