package niui;

import java.util.Locale;

/// Application-owned selected index. Use -1 for no selection.
public final class SelectState {
    private int index;
    private ChoiceList matchedChoices;
    private String query;
    private ChoiceList.Matches matches;
    final TextFieldState filter = new TextFieldState("");

    public SelectState(int index) {
        this.index = index;
    }

    public int index() { return this.index; }

    public void index(int index) { this.index = index; }

    ChoiceList.Matches matches(ChoiceList choices) {
        var query = this.filter.text().strip().toLowerCase(Locale.ROOT);
        if (choices != this.matchedChoices || !query.equals(this.query)) {
            this.matchedChoices = choices;
            this.query = query;
            this.matches = choices.match(query);
        }
        return this.matches;
    }
}
