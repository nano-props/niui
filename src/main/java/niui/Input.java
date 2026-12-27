package niui;

/// Input for one frame. Pointer coordinates are logical pixels from the top left of the content.
public final class Input {
    public enum Key { TAB, SPACE, ENTER, ESCAPE, LEFT, RIGHT, UP, DOWN, HOME, END, BACKSPACE, DELETE, SELECT_ALL, COPY, CUT, PASTE }

    public Clipboard clipboard;

    public float mouseX = -1, mouseY = -1;
    public boolean down;
    /// The button went down or up since the last frame.
    public boolean pressed, released;
    /// The pointer moved while the button was down.
    public boolean dragged;
    /// Vertical wheel or trackpad motion in logical pixels. Positive scrolls toward the top.
    public double scrollY;
    public Key key;
    /// Text produced by the keyboard for this frame.
    public String text = "";
    public boolean shift, repeat;

    boolean hasEdges() {
        return this.pressed || this.released || this.dragged || this.scrollY != 0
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
        this.released = false;
        this.dragged = false;
        this.scrollY = 0;
        this.key = null;
        this.text = "";
        this.shift = false;
        this.repeat = false;
    }
}
