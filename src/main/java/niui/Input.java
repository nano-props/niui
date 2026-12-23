package niui;

/// Pointer state for one frame, in logical pixels from the top left of the window content.
public final class Input {
    public float mouseX = -1, mouseY = -1;
    public boolean down;
    /// The button went down or up since the last frame.
    public boolean pressed, released;

    /// Later build passes of a frame see the state but not the edges, so a click acts once.
    public void consumeEdges() {
        this.pressed = false;
        this.released = false;
    }
}
