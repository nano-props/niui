package niui;

/// A reusable component composed using [Ui]. The result can be a new value or an action.
@FunctionalInterface
public interface Widget<R> {
    R show(Ui ui);
}
