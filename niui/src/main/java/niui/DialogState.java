package niui;

/// Application-owned visibility of a dialog.
public final class DialogState {
    private boolean open;

    public boolean isOpen() { return this.open; }

    public void open() { this.open = true; }

    public void close() { this.open = false; }
}
