package niui;

import java.util.Objects;
import niui.Layout.Rect;

/// Shared behavior for anchored commands, selection and searchable selection.
final class PopupChoices {
    private static final float MIN_ROW = 24;
    private static final float ROW = 34;
    private static final int VISIBLE_ROWS = 7;
    private static final float FILTER_HEIGHT = 36;

    private enum Part { PANEL }
    private record MenuKey(Object key) {}
    private record SelectKey(SelectState state) {}
    private record OptionKey(ChoiceList options, int index) {}

    private PopupChoices() {}

    static boolean select(Ui ui, Controls controls, Interaction input, Animations motion, Popups popups,
            SelectState state, String placeholder, ChoiceList options, boolean searchable) {
        return input.key(new SelectKey(state), () -> {
            var previous = state.index();
            var selected = previous >= 0 && previous < options.size() ? previous : -1;
            var label = selected < 0 ? placeholder : options.label(selected);
            var next = show(ui, controls, input, motion, popups, label, options, selected, searchable ? state : null);
            var index = next >= 0 ? next : selected;
            if (index == previous) return false;
            state.index(index);
            input.markChanged();
            return true;
        });
    }

    static int menu(Ui ui, Controls controls, Interaction input, Animations motion, Popups popups,
            Object key, String label, ChoiceList items) {
        return input.key(new MenuKey(Objects.requireNonNull(key)),
                () -> show(ui, controls, input, motion, popups, label, items, -1, null));
    }

    private static int show(Ui ui, Controls controls, Interaction input, Animations motion, Popups popups,
            String label, ChoiceList options, int selected, SelectState searchable) {
        var key = input.scopedKey(Part.PANEL);
        var next = popups.take(key, options, input);
        var filter = searchable == null ? null : searchable.filter;
        var anchor = controls.popupTrigger(label, options.size() > 0, Math.min(260, ui.availableWidth()));
        if (anchor.clicked()) {
            if (filter != null) filter.text("");
            popups.open(key, input, motion);
        }
        if (popups.open(key) && options.size() > 0) {
            var matches = searchable == null ? options.all() : searchable.matches(options);
            var width = Math.max(180, anchor.bounds().w());
            var height = 2 * Popups.INSET + Math.clamp(matches.size(), 1, VISIBLE_ROWS) * ROW + (filter == null ? 0 : FILTER_HEIGHT);
            popups.declare(key, anchor.bounds(), width, height, MIN_ROW,
                    bounds -> contents(ui, controls, input, popups, options, matches, selected, filter, bounds));
        }
        return next < options.size() ? next : -1;
    }

    private static void contents(Ui ui, Controls controls, Interaction input, Popups popups, ChoiceList options,
            ChoiceList.Matches matches, int selected, TextFieldState filter, Rect bounds) {
        var height = bounds.h();
        if (filter != null && height >= FILTER_HEIGHT + MIN_ROW) {
            if (ui.textInput(filter, "Search options").changed()) popups.scroll().offset(0);
            height -= FILTER_HEIGHT;
        } else if (filter != null) {
            matches = options.all();
        }
        if (matches.size() == 0) {
            ui.text("No matches");
            return;
        }

        var visibleOptions = matches;
        var rowHeight = Math.min(ROW, height);
        var focusRow = navigate(input, popups.scroll(), options, visibleOptions, rowHeight, height);
        ui.virtualList(popups.scroll(), height, rowHeight, visibleOptions.size(),
                row -> new OptionKey(options, visibleOptions.index(row)), row -> {
                    var index = visibleOptions.index(row);
                    ui.space(2);
                    ui.row(0, () -> {
                        ui.space(2);
                        if (row == focusRow) input.focusNext();
                        if (controls.popupOption(options.label(index), selected == index,
                                Math.max(1, ui.availableWidth() - 2), rowHeight - 4)) {
                            popups.choose(options, index, input);
                        }
                    });
                });
    }

    private static int navigate(Interaction input, ScrollState scroll, ChoiceList options,
            ChoiceList.Matches matches, float rowHeight, float height) {
        var event = input.input();
        if (event.key != Input.Key.DOWN && event.key != Input.Key.UP) return -1;

        var direction = event.key == Input.Key.DOWN ? 1 : -1;
        var focused = input.focusedKey(OptionKey.class);
        var current = focused == null || focused.options() != options ? -1 : matches.row(focused.index());
        var next = current < 0 ? (direction > 0 ? 0 : matches.size() - 1)
                : Math.floorMod(current + direction, matches.size());
        var top = rowHeight * next;
        var offset = scroll.offset();
        if (top < offset) scroll.offset(top);
        else if (top + rowHeight > offset + height) scroll.offset(top + rowHeight - height);
        event.key = null;
        input.markChanged();
        return next;
    }
}
