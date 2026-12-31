package niui;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.IntConsumer;
import niui.icons.Icons;
import org.jspecify.annotations.Nullable;

/// Compositions that return an application-owned choice.
final class Selections {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] DAYS = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};

    private Selections() {}

    static int pagination(Ui ui, Controls controls, int selected, int pages) {
        if (pages <= 1) return 0;
        var current = Math.clamp(selected, 0, pages - 1);
        var next = new int[] {current};
        var available = ui.availableWidth();
        var height = ui.theme().metrics().controlHeight();
        var numbered = available >= 440;
        var numberWidth = Math.clamp(available - 100, 0, 150);
        ui.row().gap(5).children(() -> {
            ui.key("previous", () -> {
                if (ui.button("", ButtonVariant.OUTLINE, Icons.CHEVRON_LEFT, current > 0)) next[0] = current - 1;
            });
            if (!numbered) {
                controls.headerCell((current + 1) + " / " + pages, numberWidth, height);
            } else if (pages <= 7) {
                for (var i = 0; i < pages; i++) page(ui, controls, current, i, next);
            } else {
                var middle = Math.clamp(current, 3, pages - 4);
                page(ui, controls, current, 0, next);
                if (middle == 3) page(ui, controls, current, 1, next);
                else controls.headerCell("…", 42, height);
                for (var i = middle - 1; i <= middle + 1; i++) page(ui, controls, current, i, next);
                if (middle == pages - 4) page(ui, controls, current, pages - 2, next);
                else controls.headerCell("…", 42, height);
                page(ui, controls, current, pages - 1, next);
            }
            ui.key("next", () -> {
                if (ui.button("", ButtonVariant.OUTLINE, Icons.CHEVRON_RIGHT, current < pages - 1)) next[0] = current + 1;
            });
        });
        return next[0];
    }

    private static void page(Ui ui, Controls controls, int current, int index, int[] next) {
        ui.key(index, () -> {
            if (controls.option(Integer.toString(index + 1), current == index, 42, 0.5f)) next[0] = index;
        });
    }

    static int breadcrumb(Ui ui, Controls controls, List<String> path) {
        var selected = new int[] {-1};
        ui.row().gap(4).children(() -> {
            for (var i = 0; i < path.size(); i++) {
                if (i != 0) controls.breadcrumbSeparator();
                if (i == path.size() - 1) controls.breadcrumbEnd(path.get(i));
                else if (ui.button(path.get(i), ButtonVariant.LINK)) selected[0] = i;
            }
        });
        return selected[0];
    }

    static int numberInput(Ui ui, Indicators indicators, int value, int minimum, int maximum, int step) {
        if (step <= 0) throw new IllegalArgumentException("Step must be positive");
        var current = Math.clamp(value, minimum, maximum);
        var next = new int[] {current};
        ui.row().gap(8).children(() -> {
            if (ui.button("", ButtonVariant.OUTLINE, Icons.MINUS, current > minimum)) {
                next[0] = (int) Math.max(minimum, (long) current - step);
            }
            indicators.key(Integer.toString(current), ui.theme().metrics().controlHeight());
            if (ui.button("", ButtonVariant.OUTLINE, Icons.PLUS, current < maximum)) {
                next[0] = (int) Math.min(maximum, (long) current + step);
            }
        });
        return next[0];
    }

    static boolean disclosureRow(Ui ui, String label, boolean expanded) {
        var icon = expanded ? Icons.CHEVRON_DOWN : Icons.CHEVRON_RIGHT;
        return ui.navItem(label, "", new Ui.LeadingGraphic.Glyph(icon, ui.theme().muted()), "", expanded);
    }

    static boolean disclosure(Ui ui, String title, boolean open, Runnable contents) {
        var next = disclosureRow(ui, title, open) != open;
        ui.group(() -> {
            if (next) ui.column().gap(8).children(contents);
        });
        return next;
    }

    static int accordion(Ui ui, int selected, List<String> titles, IntConsumer content) {
        var current = selected >= 0 && selected < titles.size() ? selected : -1;
        var next = current;
        for (var i = 0; i < titles.size(); i++) {
            var index = i;
            var wasOpen = current == i;
            var open = disclosureRow(ui, titles.get(i), wasOpen) != wasOpen;
            if (open != wasOpen) next = open ? i : -1;
            if (open && (next == i || next == current)) {
                ui.key(index, () -> ui.column().gap(8).children(() -> content.accept(index)));
            }
        }
        return next;
    }

    static boolean datePicker(Ui ui, Indicators indicators, DatePickerState state) {
        var before = state.date();
        ui.key(state, () -> {
            var label = before == null ? "Choose a date" : before.toString();
            var graphic = new Ui.LeadingGraphic.Glyph(Icons.CALENDAR, ui.theme().muted());
            if (ui.navItem(label, "", graphic, "", state.open)) state.open = !state.open;
            if (!state.open) return;
            ui.row().gap(6).children(() -> {
                var canGoBack = state.month.getYear() > Year.MIN_VALUE || state.month.getMonthValue() > 1;
                if (ui.button("", ButtonVariant.OUTLINE, Icons.CHEVRON_LEFT, canGoBack)) state.month = state.month.minusMonths(1);
                indicators.badge(state.month.toString(), Tone.INFO, ui.theme().metrics().controlHeight());
                var canGoForward = state.month.getYear() < Year.MAX_VALUE || state.month.getMonthValue() < 12;
                if (ui.button("", ButtonVariant.OUTLINE, Icons.CHEVRON_RIGHT, canGoForward)) state.month = state.month.plusMonths(1);
            });
            var date = ui.calendar(state.month, before);
            if (!java.util.Objects.equals(date, before)) {
                state.date(date);
                state.open = false;
            }
        });
        return !java.util.Objects.equals(before, state.date());
    }

    static LocalTime timeInput(Ui ui, Indicators indicators, LocalTime value, int stepMinutes) {
        if (stepMinutes < 1 || stepMinutes >= 1440) throw new IllegalArgumentException("Invalid minute step");
        var next = new LocalTime[] {value};
        ui.row().gap(8).children(() -> {
            if (ui.button("", ButtonVariant.OUTLINE, Icons.MINUS, true)) next[0] = value.minusMinutes(stepMinutes);
            indicators.key(TIME.format(value), ui.theme().metrics().controlHeight());
            if (ui.button("", ButtonVariant.OUTLINE, Icons.PLUS, true)) next[0] = value.plusMinutes(stepMinutes);
        });
        return next[0];
    }

    static @Nullable LocalDate calendar(Ui ui, Controls controls, YearMonth month, @Nullable LocalDate selected) {
        var next = new @Nullable LocalDate[] {selected};
        var first = month.atDay(1).getDayOfWeek().getValue() - 1;
        var cell = Math.min(42, Math.max(0, (ui.availableWidth() - 18) / 7));
        if (cell < 1) return selected;
        ui.row().gap(3).children(() -> {
            for (var day : DAYS) controls.headerCell(day, cell, 21);
        });
        for (var week = 0; week < 6; week++) {
            var start = week * 7 - first;
            ui.row().gap(3).children(() -> {
                for (var column = 0; column < 7; column++) {
                    var day = start + column + 1;
                    if (day < 1 || day > month.lengthOfMonth()) {
                        ui.space(cell);
                    } else {
                        var date = month.atDay(day);
                        ui.key(date, () -> {
                            if (controls.option(Integer.toString(day), date.equals(selected), cell, 0.5f)) {
                                next[0] = date;
                            }
                        });
                    }
                }
            });
        }
        return next[0];
    }
}
