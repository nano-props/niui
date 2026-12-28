package niui;

/// An application. It describes its whole interface each time [#ui] is called.
@FunctionalInterface
public interface App {
    void ui(Ui ui);
}
