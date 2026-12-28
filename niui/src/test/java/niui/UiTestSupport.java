package niui;

import static org.junit.jupiter.api.Assertions.assertTrue;

abstract class UiTestSupport {
    static class MonospaceFonts implements Fonts {
        @Override
        public Metrics measure(String text, float size, boolean bold) {
            return new Metrics(text.length() * 7, 11, 3);
        }

        @Override
        public CaretOffsets caretOffsets(String text, float size, int offset) {
            return new CaretOffsets(offset * 7, offset * 7);
        }

        @Override
        public int textIndex(String text, float size, float x) {
            return Math.clamp(Math.round(x / 7), 0, text.length());
        }
    }

    final Ui ui = new Ui(new MonospaceFonts());
    final Input input = new Input();

    final void tab(App app, boolean backwards) {
        this.input.key = Input.Key.TAB;
        this.input.shift = backwards;
        this.frame(app);
    }

    final void frame(App app) {
        assertTrue(this.ui.build(app, this.input, 200, 240), "Frame did not stabilize");
    }
}
