package niui;

import org.jspecify.annotations.Nullable;

/// Input for one frame. Pointer coordinates are logical pixels from the top left of the content.
public final class Input {
    /// Navigation keys and editing commands delivered separately from typed text.
    public enum Key {
        /// Tab, with Shift for reverse traversal.
        TAB,
        /// Space bar.
        SPACE,
        /// Enter or Return.
        ENTER,
        /// Escape.
        ESCAPE,
        /// Left arrow.
        LEFT,
        /// Right arrow.
        RIGHT,
        /// Up arrow.
        UP,
        /// Down arrow.
        DOWN,
        /// Home.
        HOME,
        /// End.
        END,
        /// Delete backward.
        BACKSPACE,
        /// Delete forward.
        DELETE,
        /// Select all text.
        SELECT_ALL,
        /// Copy the selection.
        COPY,
        /// Cut the selection.
        CUT,
        /// Paste clipboard text.
        PASTE
    }

    /// Creates an idle frame with the pointer outside the content.
    public Input() {}

    /// Host clipboard, or `null` when unavailable.
    public @Nullable Clipboard clipboard;

    /// Pointer coordinates in logical pixels relative to the content origin.
    public float mouseX = -1, mouseY = -1;
    /// Whether the pointer button is held.
    public boolean down;
    /// The button went down or up since the last frame.
    public boolean pressed, released;
    /// The secondary pointer button went down since the last frame.
    public boolean secondaryPressed;
    /// The pointer moved while the button was down.
    public boolean dragged;
    /// Vertical wheel or trackpad motion in logical pixels. Positive scrolls toward the top.
    public double scrollY;
    /// Key or command for this frame, or `null` if absent.
    public @Nullable Key key;
    /// Text produced by the keyboard for this frame.
    public String text = "";
    /// Whether Shift modifies the key event.
    public boolean shift;
    /// Whether the host generated this event by repeating a held key.
    public boolean repeat;

    boolean pointerPressed() { return this.pressed || this.secondaryPressed; }

    boolean hasEdges() {
        return this.pointerPressed() || this.released || this.dragged || this.scrollY != 0
                || this.key != null || !this.text.isEmpty();
    }

    void prepareFrom(Input event) {
        this.clipboard = event.clipboard;
        this.mouseX = event.mouseX;
        this.mouseY = event.mouseY;
        // Keep pointer capture until the release can be dispatched.
        this.down = event.down || event.released;
    }

    Input snapshot() {
        var copy = new Input();
        copy.clipboard = this.clipboard;
        copy.mouseX = this.mouseX;
        copy.mouseY = this.mouseY;
        copy.down = this.down;
        copy.pressed = this.pressed;
        copy.secondaryPressed = this.secondaryPressed;
        copy.released = this.released;
        copy.dragged = this.dragged;
        copy.scrollY = this.scrollY;
        copy.key = this.key;
        copy.text = this.text;
        copy.shift = this.shift;
        copy.repeat = this.repeat;
        return copy;
    }

    boolean samePointer(Input other) {
        return this.mouseX == other.mouseX && this.mouseY == other.mouseY && this.down == other.down;
    }

    /// After dispatch, later build passes see the held state without the input edges.
    public void consumeEdges() {
        this.pressed = false;
        this.secondaryPressed = false;
        this.released = false;
        this.dragged = false;
        this.scrollY = 0;
        this.key = null;
        this.text = "";
        this.shift = false;
        this.repeat = false;
    }
}
