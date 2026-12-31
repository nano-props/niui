package niui;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/// Immutable labels for menus and selection controls. Reuse an instance until the choices change.
public final class ChoiceList {
    record Matches(int size, int @Nullable [] indices) {
        int index(int row) { return this.indices == null ? row : this.indices[row]; }

        int row(int index) {
            var row = this.indices == null ? index : Arrays.binarySearch(this.indices, 0, this.size, index);
            return row >= 0 && row < this.size ? row : -1;
        }
    }

    private final List<String> labels;
    private final List<String> folded;
    private final Matches all;

    /// Copies the labels and prepares them for case-insensitive filtering.
    /// @param labels choices in display order
    public ChoiceList(List<String> labels) {
        this.labels = List.copyOf(labels);
        this.folded = this.labels.stream().map(label -> label.toLowerCase(Locale.ROOT)).toList();
        this.all = new Matches(this.labels.size(), null);
    }

    /// Creates a list from individual labels.
    /// @param labels choices in display order
    /// @return an immutable list of choices
    public static ChoiceList of(String... labels) { return new ChoiceList(List.of(labels)); }

    /// {@return the number of choices before filtering}
    public int size() { return this.labels.size(); }

    /// Looks up a choice in the original list.
    /// @param index zero-based choice index
    /// @return the original display text
    public String label(int index) { return this.labels.get(index); }

    Matches all() { return this.all; }

    Matches match(String query) {
        if (query.isEmpty()) return this.all;
        var indices = new int[this.labels.size()];
        var size = 0;
        for (var i = 0; i < this.folded.size(); i++) {
            if (this.folded.get(i).contains(query)) indices[size++] = i;
        }
        return new Matches(size, indices);
    }
}
