package niui;

import java.util.List;
import java.util.function.IntFunction;
import niui.Layout.Rect;

/// Read-only structures and selectable rows.
final class DataViews {
    private DataViews() {}

    static int table(Ui ui, Layout layout, Painter painter, Interaction input,
            String[] columns, List<List<String>> rows, int selected, IntFunction<?> rowKey) {
        if (columns.length == 0) return -1;
        var current = selected >= 0 && selected < rows.size() ? selected : -1;
        var width = ui.availableWidth();
        var theme = painter.theme();
        var metrics = theme.metrics();
        var header = layout.place(width, metrics.rowHeight());
        painter.fill(header, metrics.smallRadius(), theme.hover());
        cells(painter, header, List.of(columns), columns.length, true);
        if (rows.isEmpty()) {
            ui.text("No rows");
            return -1;
        }

        var next = current;
        for (var i = 0; i < rows.size(); i++) {
            var bounds = layout.place(width, metrics.rowHeight());
            var response = input.key(rowKey.apply(i), () -> input.hit(bounds, width > 0, true));
            if (response.clicked()) next = i;
            var fill = current == i ? theme.selection() : response.hover() ? theme.hover() : theme.surface();
            painter.outline(bounds, metrics.smallRadius(), fill, response.showFocus() ? theme.focus() : 0, response.showFocus() ? 2 : 0);
            painter.fill(new Rect(bounds.x(), bounds.y() + bounds.h() - 1, width, 1), 0, theme.border());
            cells(painter, bounds, rows.get(i), columns.length, false);
        }
        return next;
    }

    private static void cells(Painter painter, Rect row, List<String> entries, int count, boolean heading) {
        var width = row.w() / count;
        var padding = painter.theme().metrics().spacing();
        if (width <= 2 * padding) return;
        for (var i = 0; i < Math.min(entries.size(), count); i++) {
            var cell = new Rect(row.x() + width * i + padding, row.y(), width - 2 * padding, row.h());
            var text = painter.fit(entries.get(i), cell.w(), 13, heading);
            painter.label(cell, 0, text, 13, heading, heading ? painter.theme().muted() : painter.theme().text());
        }
    }

    static void details(Ui ui, List<Ui.Detail> details) {
        var labelWidth = Math.min(140, ui.availableWidth() * 0.35f);
        for (var detail : details) {
            ui.row(10, () -> {
                ui.column(labelWidth, 0, () -> ui.label(detail.label(), 13, true, ui.theme().text(), 13 * 1.45f));
                ui.paragraph(detail.value(), 13, ui.theme().muted());
            });
        }
    }
}
