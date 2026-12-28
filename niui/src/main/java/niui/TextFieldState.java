package niui;

import java.util.Objects;

/// Application-owned value and caret for a single-line text field.
public final class TextFieldState {
    private String text;
    int caret;
    int anchor;
    boolean secondary;
    private TextCarets visualCarets;
    float offset;

    /// Places the caret at the end of the initial value.
    /// @param text initial text with line breaks removed on input
    public TextFieldState(String text) {
        this.text(text);
    }

    /// {@return the current single-line value}
    public String text() { return this.text; }

    /// Removes CR and LF, clears the selection and moves the caret to the end.
    /// @param text replacement text
    public void text(String text) {
        this.text = Objects.requireNonNull(text).replace("\r", "").replace("\n", "");
        this.setCaret(this.text.length());
        this.visualCarets = null;
        this.offset = 0;
    }

    void replace(int start, int end, String text) {
        if (start == end && text.isEmpty()) return;
        this.text = this.text.substring(0, start) + text + this.text.substring(end);
        this.setCaret(start + text.length());
        this.visualCarets = null;
    }

    void setCaret(int index) {
        this.caret = this.anchor = index;
        this.secondary = false;
    }

    void setCaret(TextCarets.Stop stop, boolean extend) {
        this.caret = stop.index();
        if (!extend) this.anchor = this.caret;
        this.secondary = stop.secondary();
    }

    int selectionStart() { return Math.min(this.anchor, this.caret); }

    int selectionEnd() { return Math.max(this.anchor, this.caret); }

    boolean hasSelection() { return this.anchor != this.caret; }

    void selectAll() {
        this.setCaret(this.text.length());
        this.anchor = 0;
    }

    TextCarets visualCarets(Fonts fonts, float size) {
        if (this.visualCarets == null || !this.visualCarets.matches(fonts, size)) {
            this.visualCarets = new TextCarets(fonts, this.text, size);
        }
        return this.visualCarets;
    }
}
