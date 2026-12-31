package niui;

import org.jspecify.annotations.Nullable;

/// A reusable component composed using [Ui]. The result can be a new value or an action.
/// @param <R> result type returned by the component
@FunctionalInterface
public interface Widget<R extends @Nullable Object> {
    /// Builds the component in the current layout.
    /// @param ui builder for this frame
    /// @return the component’s value or action
    R show(Ui ui);
}
