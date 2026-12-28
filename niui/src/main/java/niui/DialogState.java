package niui;

/// Application-owned visibility of a dialog.
public final class DialogState {
    /// Creates a closed dialog.
    public DialogState() {}

    private boolean open;

    /// {@return whether the dialog is visible}
    public boolean isOpen() { return this.open; }

    /// Marks the dialog for display.
    public void open() { this.open = true; }

    /// Dismisses the dialog.
    public void close() { this.open = false; }
}
