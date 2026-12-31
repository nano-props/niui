package niui;

import java.util.List;
import java.util.function.IntFunction;
import niui.Layout.Rect;

/// Read-only structures and selectable rows.
final class DataViews {
    /// Font size of a statistic's figure.
    private static final float STATISTIC = 28;
    /// Width of the column of timeline dots and icons.
    private static final float MARKER = 18;
    private static final float DOT = 9;
    /// Height of a timeline event's title line.
    private static final float TIMELINE_TITLE = 20;
    /// Room between a timeline marker and its line.
    private static final float LINE_GAP = 3;
    /// Space under a timeline event before the next.
    private static final float TIMELINE_GAP = 12;

    private DataViews() {}

    static int table(Ui ui, Layout layout, Painter painter, Interaction input,
            String[] columns, List<List<String>> rows, int selected, IntFunction<?> rowKey, String empty) {
        if (columns.length == 0) return -1;
        var current = selected >= 0 && selected < rows.size() ? selected : -1;
        var width = ui.availableWidth();
        var theme = painter.theme();
        var metrics = theme.metrics();
        var header = layout.place(width, metrics.rowHeight());
        painter.fill(header, metrics.smallRadius(), theme.hover());
        cells(painter, header, List.of(columns), columns.length, true);
        if (rows.isEmpty()) {
            var padding = metrics.spacing();
            var line = layout.place(width, metrics.rowHeight());
            var text = painter.fit(empty, Math.max(0, line.w() - 2 * padding), 13, false);
            painter.label(new Rect(line.x() + padding, line.y(), Math.max(0, line.w() - 2 * padding), line.h()), 0,
                    text, 13, false, theme.muted());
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

    /// A small label over a large figure, followed on its baseline by a unit and a change.
    static void statistic(Ui ui, Layout layout, Painter painter, String label, String value, String unit,
            String change, Tone tone) {
        var theme = painter.theme();
        ui.column().width(layout.availableWidth()).gap(4).children(() -> {
            ui.label(label, 12, false, theme.muted(), 12 * 1.45f);
            var figure = painter.measure(value, STATISTIC, true);
            var line = layout.place(layout.availableWidth(), figure.height());
            var x = line.x();
            x = run(painter, line, x, value, STATISTIC, true, theme.text(), figure.ascent());
            if (!unit.isEmpty()) x = run(painter, line, x + 6, unit, 12, false, theme.muted(), figure.ascent());
            if (!change.isEmpty()) run(painter, line, x + 6, change, 12, false, tone.foreground(theme), figure.ascent());
        });
    }

    /// Draws `text` from `x` on the baseline of `line`, fitted to the room left. Returns its end.
    private static float run(Painter painter, Rect line, float x, String text, float size, boolean bold, int color,
            float ascent) {
        var room = line.x() + line.w() - x;
        if (room <= 0) return x;
        var fitted = painter.fit(text, room, size, bold);
        var width = painter.measure(fitted, size, bold).width();
        painter.text(new Rect(x, line.y(), width, line.h()), fitted, size, bold, color, ascent, false);
        return x + width;
    }

    /// Events one under another, each with a dot or an icon, joined by a line.
    static void timeline(Ui ui, Layout layout, Painter painter, List<Ui.TimelineItem> items) {
        var theme = painter.theme();
        var width = layout.availableWidth();
        var gap = theme.metrics().spacing();
        var style = ContainerStyle.row().gap(gap);
        ui.column().width(width).children(() -> {
            for (var i = 0; i < items.size(); i++) {
                var item = items.get(i);
                var last = i == items.size() - 1;
                var markerBounds = new Rect[1];
                var bounds = layout.container(width, style, () -> {
                    var marker = layout.place(Math.min(MARKER, layout.availableWidth()), TIMELINE_TITLE);
                    markerBounds[0] = marker;
                    var color = item.tone() == Tone.NEUTRAL ? theme.border() : item.tone().solid(theme);
                    if (item.icon() != null) {
                        painter.icon(marker, item.icon(), item.tone() == Tone.NEUTRAL ? theme.muted() : color);
                    } else if (marker.w() >= DOT) {
                        painter.fill(new Rect(marker.x() + (MARKER - DOT) / 2, marker.y() + (TIMELINE_TITLE - DOT) / 2,
                                DOT, DOT), DOT / 2, color);
                    }
                    ui.column().width(layout.availableWidth()).children(() -> {
                        ui.label(item.title(), 13, true, theme.text(), TIMELINE_TITLE);
                        if (!item.description().isEmpty()) ui.paragraph(item.description(), 12, theme.muted());
                        if (!last) ui.space(TIMELINE_GAP);
                    });
                });
                // The line down to the next event starts under the marker.
                if (last) continue;
                var marker = markerBounds[0];
                var top = marker.y() + (TIMELINE_TITLE + (item.icon() != null ? MARKER : DOT)) / 2 + LINE_GAP;
                var below = items.get(i + 1).icon() != null ? MARKER : DOT;
                var bottom = bounds.y() + bounds.h() + (TIMELINE_TITLE - below) / 2 - LINE_GAP;
                if (bottom > top) painter.fill(new Rect(marker.x() + (float) Math.floor(MARKER / 2), top, 1, bottom - top), 0, theme.border());
            }
        });
    }

    static void details(Ui ui, List<Ui.Detail> details) {
        var labelWidth = Math.min(140, ui.availableWidth() * 0.35f);
        for (var detail : details) {
            ui.row().gap(10).children(() -> {
                ui.column().width(labelWidth).children(() -> ui.label(detail.label(), 13, true, ui.theme().text(), 13 * 1.45f));
                ui.paragraph(detail.value(), 13, ui.theme().muted());
            });
        }
    }
}
