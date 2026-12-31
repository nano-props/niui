package niui;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/// Selection snapshot and search state for a choice popup.
final class SelectState {
    private int index;
    private @Nullable ChoiceList matchedChoices;
    private String query = "";
    private ChoiceList.@Nullable Matches matches;
    final TextFieldState filter = new TextFieldState("");

    /// Creates a selection for a choice control.
    /// @param index zero-based choice index, or `-1` for no selection
    public SelectState(int index) {
        this.index = index;
    }

    /// {@return the zero-based choice index, or `-1` for no selection}
    public int index() { return this.index; }

    /// Changes the selection.
    /// @param index zero-based choice index, or `-1` for no selection
    public void index(int index) { this.index = index; }

    ChoiceList.Matches matches(ChoiceList choices) {
        var query = this.filter.text().strip().toLowerCase(Locale.ROOT);
        if (this.matches == null || choices != this.matchedChoices || !query.equals(this.query)) {
            this.matchedChoices = choices;
            this.query = query;
            this.matches = choices.match(query);
        }
        return this.matches;
    }
}
