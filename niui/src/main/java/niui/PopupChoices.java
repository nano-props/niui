package niui;

import java.util.Objects;
import niui.Layout.Rect;
import niui.icons.Icons;
import org.jspecify.annotations.Nullable;

/// Shared behavior for anchored commands, selection and searchable selection.
final class PopupChoices {
    private static final float MIN_ROW = 24;
    private static final int VISIBLE_ROWS = 7;

    private enum Part { PANEL }
    private record MenuKey(Object key) {}
    private record SelectKey(SelectState state) {}
    private record OptionKey(ChoiceList options, int index) {}

    private PopupChoices() {}

    static boolean select(Ui ui, Controls controls, Interaction input, Popups popups,
            SelectState state, String placeholder, ChoiceList options, boolean searchable) {
        return input.key(new SelectKey(state), () -> {
            var previous = state.index();
            var selected = previous >= 0 && previous < options.size() ? previous : -1;
            var label = selected < 0 ? placeholder : options.label(selected);
            var next = show(ui, controls, input, popups, label, options, selected,
                    searchable ? state : null, ui.availableWidth(), false);
            var index = next >= 0 ? next : selected;
            if (index == previous) return false;
            state.index(input.value(previous, index));
            return true;
        });
    }

    static int menu(Ui ui, Controls controls, Interaction input, Popups popups,
            Object key, String label, ChoiceList items) {
        return input.key(new MenuKey(Objects.requireNonNull(key)),
                () -> show(ui, controls, input, popups, label, items, -1, null,
                        Math.min(260, ui.availableWidth()), true));
    }

    static int contextMenu(Ui ui, Controls controls, Interaction input, Popups popups,
            Rect target, ChoiceList options) {
        var id = input.scopedKey(Part.PANEL);
        var next = popups.take(id, options, input);
        var press = options.size() == 0 ? null : popups.contextPress(target, input);
        if (press != null) popups.openContext(id, input, press);
        if (popups.open(id) && options.size() > 0) {
            declare(ui, controls, input, popups, id, input.visibleBounds(target),
                    menuWidth(ui, controls, popups, options, 192), options, options.all(), -1, null);
        }
        return next;
    }

    private static int show(Ui ui, Controls controls, Interaction input, Popups popups,
            String label, ChoiceList options, int selected, @Nullable SelectState searchable, float triggerWidth,
            boolean actionMenu) {
        var key = input.scopedKey(Part.PANEL);
        var next = popups.take(key, options, input);
        var filter = searchable == null ? null : searchable.filter;
        var anchor = controls.popupTrigger(label, options.size() > 0, popups.open(key), triggerWidth);
        if (anchor.clicked()) {
            if (filter != null) filter.text("");
            popups.open(key, input);
        }
        if (popups.open(key) && options.size() > 0) {
            var matches = searchable == null ? options.all() : searchable.matches(options);
            var width = Math.max(180, anchor.bounds().w());
            if (actionMenu) width = menuWidth(ui, controls, popups, options, width);
            declare(ui, controls, input, popups, key, anchor.bounds(), width,
                    options, matches, selected, filter);
        }
        return next < options.size() ? next : -1;
    }

    private static float menuWidth(Ui ui, Controls controls, Popups popups, ChoiceList options, float minimum) {
        var padding = 2 * (Popups.INSET + 2 + ui.theme().metrics().spacing()) + 18;
        return Math.max(minimum, popups.menuLabelWidth(options, controls) + padding);
    }

    private static void declare(Ui ui, Controls controls, Interaction input, Popups popups, Object key, Rect anchor,
            float width, ChoiceList options, ChoiceList.Matches matches, int selected, @Nullable TextFieldState filter) {
        var height = 2 * Popups.INSET + Math.clamp(matches.size(), 1, VISIBLE_ROWS) * ui.theme().metrics().rowHeight()
                + (filter == null ? 0 : ui.theme().metrics().controlHeight() + 4);
        popups.declare(key, anchor, width, height, minRowHeight(ui),
                bounds -> contents(ui, controls, input, popups, options, matches, selected, filter, bounds));
    }

    private static void contents(Ui ui, Controls controls, Interaction input, Popups popups, ChoiceList options,
            ChoiceList.Matches matches, int selected, @Nullable TextFieldState filter, Rect bounds) {
        var height = bounds.h();
        var filterHeight = ui.theme().metrics().controlHeight() + 4;
        var initial = popups.takeInitialFocus(input);
        if (filter != null && height >= filterHeight + minRowHeight(ui)) {
            if (initial) input.focusNext();
            initial = false;
            if (ui.editText(filter, "Search options", Icons.SEARCH).changed()) popups.scroll().offset(0);
            ui.space(4);
            height -= filterHeight;
        } else if (filter != null) {
            matches = options.all();
        }
        if (matches.size() == 0) {
            ui.text("No matches");
            return;
        }

        var visibleOptions = matches;
        var rowHeight = Math.min(ui.theme().metrics().rowHeight(), height);
        var rowToFocus = initial ? Math.max(0, matches.row(selected))
                : navigate(input, options, visibleOptions);
        if (rowToFocus >= 0) reveal(popups.scroll(), rowToFocus, rowHeight, height);
        ui.virtualList(popups.scroll(), height, rowHeight, visibleOptions.size(), ScrollOptions.DEFAULT,
                row -> new OptionKey(options, visibleOptions.index(row)), row -> {
                    var index = visibleOptions.index(row);
                    ui.space(2);
                    ui.row().children(() -> {
                        ui.space(2);
                        if (row == rowToFocus) input.focusNext();
                        if (controls.popupOption(options.label(index), selected == index,
                                Math.max(1, ui.availableWidth() - 2), rowHeight - 4)) {
                            popups.choose(options, index, input);
                        }
                    });
                });
    }

    private static float minRowHeight(Ui ui) { return Math.min(MIN_ROW, ui.theme().metrics().rowHeight()); }

    private static int navigate(Interaction input, ChoiceList options, ChoiceList.Matches matches) {
        var event = input.input();
        if (event.key != Input.Key.DOWN && event.key != Input.Key.UP) return -1;

        var direction = event.key == Input.Key.DOWN ? 1 : -1;
        var focused = input.focusedKey(OptionKey.class);
        var current = focused == null || focused.options() != options ? -1 : matches.row(focused.index());
        var next = current < 0 ? (direction > 0 ? 0 : matches.size() - 1)
                : Math.floorMod(current + direction, matches.size());
        event.key = null;
        input.markChanged();
        return next;
    }

    private static void reveal(ScrollState scroll, int row, float rowHeight, float height) {
        var top = rowHeight * row;
        var offset = scroll.offset();
        if (top < offset) scroll.offset(top);
        else if (top + rowHeight > offset + height) scroll.offset(top + rowHeight - height);
    }
}
