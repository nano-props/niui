package niui;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.IntConsumer;

/// Compositions that return an application-owned choice.
final class Selections {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] DAYS = {"Mo", "Tu", "We", "Th", "Fr", "Sa", "Su"};

    private Selections() {}

    static int options(Ui ui, Controls controls, int selected, List<String> labels) {
        if (labels.isEmpty()) return -1;
        var current = Math.clamp(selected, 0, labels.size() - 1);
        var next = new int[] {current};
        var width = Math.max(0, (ui.availableWidth() - 4 * (labels.size() - 1)) / labels.size());
        if (width < 1) return current;
        ui.row(4, () -> {
            for (var i = 0; i < labels.size(); i++) {
                if (controls.option(labels.get(i), current == i, width, 0.5f)) next[0] = i;
            }
        });
        return next[0];
    }

    static int pagination(Ui ui, Controls controls, int selected, int pages) {
        if (pages <= 1) return 0;
        var current = Math.clamp(selected, 0, pages - 1);
        var next = new int[] {current};
        var available = ui.availableWidth();
        var numbered = available >= 440;
        var numberWidth = Math.clamp(available - 100, 0, 150);
        ui.row(5, () -> {
            ui.key("previous", () -> {
                if (ui.button("‹", ButtonVariant.OUTLINE, current > 0)) next[0] = current - 1;
            });
            if (!numbered) {
                controls.headerCell((current + 1) + " / " + pages, numberWidth);
            } else if (pages <= 7) {
                for (var i = 0; i < pages; i++) page(ui, controls, current, i, next);
            } else {
                var middle = Math.clamp(current, 3, pages - 4);
                page(ui, controls, current, 0, next);
                if (middle == 3) page(ui, controls, current, 1, next);
                else controls.headerCell("…", 42);
                for (var i = middle - 1; i <= middle + 1; i++) page(ui, controls, current, i, next);
                if (middle == pages - 4) page(ui, controls, current, pages - 2, next);
                else controls.headerCell("…", 42);
                page(ui, controls, current, pages - 1, next);
            }
            ui.key("next", () -> {
                if (ui.button("›", ButtonVariant.OUTLINE, current < pages - 1)) next[0] = current + 1;
            });
        });
        return next[0];
    }

    private static void page(Ui ui, Controls controls, int current, int index, int[] next) {
        ui.key(index, () -> {
            if (controls.option(Integer.toString(index + 1), current == index, 42, 0.5f)) next[0] = index;
        });
    }

    static int breadcrumb(Ui ui, List<String> path) {
        var selected = new int[] {-1};
        ui.row(4, () -> {
            for (var i = 0; i < path.size(); i++) {
                if (i != 0) ui.kbd("›");
                if (i == path.size() - 1) ui.caption(path.get(i));
                else if (ui.button(path.get(i), ButtonVariant.LINK)) selected[0] = i;
            }
        });
        return selected[0];
    }

    static int numberInput(Ui ui, int value, int minimum, int maximum, int step) {
        if (step <= 0) throw new IllegalArgumentException("Step must be positive");
        var current = Math.clamp(value, minimum, maximum);
        var next = new int[] {current};
        ui.row(8, () -> {
            if (ui.button("−", ButtonVariant.OUTLINE, current > minimum)) {
                next[0] = (int) Math.max(minimum, (long) current - step);
            }
            ui.kbd(Integer.toString(current));
            if (ui.button("+", ButtonVariant.OUTLINE, current < maximum)) {
                next[0] = (int) Math.min(maximum, (long) current + step);
            }
        });
        return next[0];
    }

    static boolean disclosure(Ui ui, String title, boolean open, Runnable contents) {
        var next = ui.navItem((open ? "▾  " : "▸  ") + title, open) != open;
        ui.group(() -> {
            if (next) ui.column(ui.availableWidth(), 8, contents);
        });
        return next;
    }

    static int accordion(Ui ui, int selected, List<String> titles, IntConsumer content) {
        var current = selected >= 0 && selected < titles.size() ? selected : -1;
        var next = current;
        for (var i = 0; i < titles.size(); i++) {
            var index = i;
            var wasOpen = current == i;
            var open = ui.navItem((wasOpen ? "▾  " : "▸  ") + titles.get(i), wasOpen) != wasOpen;
            if (open != wasOpen) next = open ? i : -1;
            if (open && (next == i || next == current)) {
                ui.key(index, () -> ui.column(ui.availableWidth(), 8, () -> content.accept(index)));
            }
        }
        return next;
    }

    static boolean datePicker(Ui ui, DatePickerState state) {
        var before = state.date();
        ui.key(state, () -> {
            var label = before == null ? "Choose a date" : before.toString();
            if (ui.navItem((state.open ? "▾  " : "▸  ") + label, false)) state.open = !state.open;
            if (!state.open) return;
            ui.row(6, () -> {
                var canGoBack = state.month.getYear() > Year.MIN_VALUE || state.month.getMonthValue() > 1;
                if (ui.button("‹", ButtonVariant.OUTLINE, canGoBack)) state.month = state.month.minusMonths(1);
                ui.badge(state.month.toString(), Tone.INFO);
                var canGoForward = state.month.getYear() < Year.MAX_VALUE || state.month.getMonthValue() < 12;
                if (ui.button("›", ButtonVariant.OUTLINE, canGoForward)) state.month = state.month.plusMonths(1);
            });
            var date = ui.calendar(state.month, before);
            if (!java.util.Objects.equals(date, before)) {
                state.date(date);
                state.open = false;
            }
        });
        return !java.util.Objects.equals(before, state.date());
    }

    static LocalTime timeInput(Ui ui, LocalTime value, int stepMinutes) {
        if (stepMinutes < 1 || stepMinutes >= 1440) throw new IllegalArgumentException("Invalid minute step");
        var next = new LocalTime[] {value};
        ui.row(8, () -> {
            if (ui.button("−", ButtonVariant.OUTLINE)) next[0] = value.minusMinutes(stepMinutes);
            ui.kbd(TIME.format(value));
            if (ui.button("+", ButtonVariant.OUTLINE)) next[0] = value.plusMinutes(stepMinutes);
        });
        return next[0];
    }

    static LocalDate calendar(Ui ui, Controls controls, YearMonth month, LocalDate selected) {
        var next = new LocalDate[] {selected};
        var first = month.atDay(1).getDayOfWeek().getValue() - 1;
        var cell = Math.min(42, Math.max(0, (ui.availableWidth() - 18) / 7));
        if (cell < 1) return selected;
        ui.row(3, () -> {
            for (var day : DAYS) controls.headerCell(day, cell);
        });
        for (var week = 0; week < 6; week++) {
            var start = week * 7 - first;
            ui.row(3, () -> {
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
