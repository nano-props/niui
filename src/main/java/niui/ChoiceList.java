package niui;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/// Immutable labels for menus and selection controls. Reuse an instance until the choices change.
public final class ChoiceList {
    record Matches(int size, int[] indices) {
        int index(int row) { return this.indices == null ? row : this.indices[row]; }

        int row(int index) {
            var row = this.indices == null ? index : Arrays.binarySearch(this.indices, 0, this.size, index);
            return row >= 0 && row < this.size ? row : -1;
        }
    }

    private final List<String> labels;
    private final List<String> folded;
    private final Matches all;

    public ChoiceList(List<String> labels) {
        this.labels = List.copyOf(labels);
        this.folded = this.labels.stream().map(label -> label.toLowerCase(Locale.ROOT)).toList();
        this.all = new Matches(this.labels.size(), null);
    }

    public static ChoiceList of(String... labels) { return new ChoiceList(List.of(labels)); }

    public int size() { return this.labels.size(); }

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
