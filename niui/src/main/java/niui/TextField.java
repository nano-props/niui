package niui;

import java.text.BreakIterator;
import niui.Layout.Rect;
import niui.icons.Icon;
import org.jspecify.annotations.Nullable;

/// Edits graphemes and uses the shaped line for visual positions.
final class TextField {
    private static final float SIZE = 13;

    private TextField() {}

    static Ui.TextEdit show(Layout layout, Painter painter, Interaction input, TextFieldState state,
            String placeholder, @Nullable Icon icon) {
        var theme = painter.theme();
        var metrics = theme.metrics();
        var bounds = layout.placeFillWidth(metrics.controlHeight());
        var padding = metrics.spacing();
        var iconSize = metrics.controlHeight() / 2;
        var leading = icon == null ? padding : padding * 2 + iconSize;
        var interior = new Rect(bounds.x() + leading, bounds.y() + 2,
                Math.max(0, bounds.w() - leading - padding), bounds.h() - 4);
        var hit = input.hit(bounds, interior.w() > 0, false);
        var event = input.input();
        var fonts = painter.fonts();
        var before = state.text();

        if (hit.captured() && (event.pressed || event.dragged)) {
            var x = event.mouseX - interior.x() + state.offset;
            state.setCaret(hitTest(state, fonts, x), event.dragged || event.shift);
        }
        if (hit.focused() && (event.key != null || !event.text.isEmpty())) edit(state, fonts, event);
        var changed = !before.equals(state.text());
        var submitted = hit.focused() && event.key == Input.Key.ENTER && !event.repeat;
        if (changed || submitted) input.markChanged();

        painter.outline(bounds, metrics.controlRadius(), theme.surface(), hit.focused() ? theme.focus() : theme.border(), 1);
        if (icon != null && bounds.w() >= leading) {
            painter.icon(new Rect(bounds.x() + padding, bounds.y(), iconSize, bounds.h()), icon, theme.muted());
        }
        var text = state.text();
        var caret = caretOffset(state, fonts);
        var available = Math.max(0, interior.w() - 1);
        if (caret < state.offset) state.offset = caret;
        else if (caret > state.offset + available) state.offset = caret - available;
        var maximum = Math.max(0, fonts.measure(text, SIZE, false).width() - available);
        state.offset = Math.clamp(state.offset, 0, maximum);

        painter.clip(interior, () -> {
            var line = new Rect(interior.x() - state.offset, interior.y(), interior.w(), interior.h());
            if (hit.focused() && state.hasSelection()) {
                for (var span : state.visualCarets(fonts, SIZE).selection(state.selectionStart(), state.selectionEnd())) {
                    painter.fill(new Rect(line.x() + span.x(), bounds.y() + 6, span.end() - span.x(), bounds.h() - 12),
                            1, theme.selection());
                }
            }
            painter.label(line, 0, text.isEmpty() ? painter.fit(placeholder, interior.w(), SIZE, false) : text, SIZE, false,
                    text.isEmpty() ? theme.muted() : theme.text());
            var x = line.x() + caret;
            painter.fill(new Rect(x, bounds.y() + 7, 1, Math.max(0, bounds.h() - 14)), 0, hit.focused() && !state.hasSelection() ? theme.focus() : 0);
        });
        return new Ui.TextEdit(text, changed, submitted);
    }

    private static void edit(TextFieldState state, Fonts fonts, Input event) {
        var text = state.text();
        if (event.key != null) {
            switch (event.key) {
                case LEFT, RIGHT -> {
                    var carets = state.visualCarets(fonts, SIZE);
                    var right = event.key == Input.Key.RIGHT;
                    if (state.hasSelection() && !event.shift) {
                        state.setCaret(carets.selectionEdge(state.selectionStart(), state.selectionEnd(), right), false);
                    } else {
                        var current = new TextCarets.Stop(state.caret, state.secondary, caretOffset(state, fonts));
                        state.setCaret(carets.move(current, right), event.shift);
                    }
                }
                case HOME, END -> {
                    var index = event.key == Input.Key.HOME ? 0 : text.length();
                    state.setCaret(new TextCarets.Stop(index, false, 0), event.shift);
                }
                case BACKSPACE, DELETE -> {
                    if (state.hasSelection()) {
                        state.replace(state.selectionStart(), state.selectionEnd(), "");
                    } else {
                        var breaks = boundaries(text);
                        var start = event.key == Input.Key.BACKSPACE ? previous(breaks, state.caret) : state.caret;
                        var end = event.key == Input.Key.DELETE ? next(breaks, state.caret, text.length()) : state.caret;
                        state.replace(start, end, "");
                    }
                }
                case SELECT_ALL -> state.selectAll();
                case COPY, CUT -> {
                    if (state.hasSelection() && event.clipboard != null
                            && event.clipboard.writeText(text.substring(state.selectionStart(), state.selectionEnd()))
                            && event.key == Input.Key.CUT) {
                        state.replace(state.selectionStart(), state.selectionEnd(), "");
                    }
                }
                case PASTE -> {
                    if (event.clipboard != null) insert(state, event.clipboard.readText());
                }
                default -> {}
            }
        }
        insert(state, event.text);
        if (!text.equals(state.text())) {
            var edited = boundaries(state.text());
            if (!edited.isBoundary(state.caret)) state.setCaret(next(edited, state.caret, state.text().length()));
        }
    }

    private static void insert(TextFieldState state, @Nullable String text) {
        if (text == null || text.isEmpty()) return;
        var clean = new StringBuilder();
        text.replace("\r\n", " ").replace('\r', ' ').replace('\n', ' ').codePoints()
                .filter(cp -> !Character.isISOControl(cp) && Character.getType(cp) != Character.PRIVATE_USE)
                .forEach(clean::appendCodePoint);
        if (!clean.isEmpty()) state.replace(state.selectionStart(), state.selectionEnd(), clean.toString());
    }

    private static float caretOffset(TextFieldState state, Fonts fonts) {
        var offsets = fonts.caretOffsets(state.text(), SIZE, state.caret);
        return state.secondary ? offsets.secondary() : offsets.primary();
    }

    private static TextCarets.Stop hitTest(TextFieldState state, Fonts fonts, float x) {
        var text = state.text();
        var index = fonts.textIndex(text, SIZE, x);
        if (index < 0 || index > text.length() || !boundaries(text).isBoundary(index)) {
            return state.visualCarets(fonts, SIZE).nearest(x);
        }

        var offsets = fonts.caretOffsets(text, SIZE, index);
        var secondary = Math.abs(offsets.secondary() - x) < Math.abs(offsets.primary() - x);
        return new TextCarets.Stop(index, secondary, secondary ? offsets.secondary() : offsets.primary());
    }

    private static BreakIterator boundaries(String text) {
        var breaks = BreakIterator.getCharacterInstance();
        breaks.setText(text);
        return breaks;
    }

    private static int previous(BreakIterator breaks, int offset) {
        return Math.max(0, breaks.preceding(offset));
    }

    private static int next(BreakIterator breaks, int offset, int length) {
        var next = breaks.following(offset);
        return next == BreakIterator.DONE ? length : next;
    }
}
