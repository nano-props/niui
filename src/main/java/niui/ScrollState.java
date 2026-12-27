package niui;

/// Application-owned scroll position in logical pixels.
public final class ScrollState {
    float offset;
    float grabOffset;

    public float offset() { return this.offset; }

    public void offset(float offset) {
        if (!Float.isFinite(offset)) throw new IllegalArgumentException("Invalid scroll offset");
        this.offset = Math.max(0, offset);
    }
}
