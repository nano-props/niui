package niui;

/// An application. It describes its whole interface each time [#ui] is called.
@FunctionalInterface
public interface App {
    /// Describes the current frame. The host may invoke this again as widget state settles.
    /// @param ui builder for this frame
    void ui(Ui ui);
}
