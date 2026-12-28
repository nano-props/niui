package niui;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import niui.Layout.Rect;

/// A vertical viewport with clipped painting and pointer hit testing.
final class ScrollArea {
    private static final float BAR = 6, BAR_WIDE = 10, INSET = 2, MIN_THUMB = 24;
    private static final float GUTTER = BAR_WIDE + 2 * INSET;
    private static final long HIDE_DELAY = 600_000_000L;
    private record Fade(Object id) {}
    private record Width(Object id) {}

    @FunctionalInterface
    private interface Content {
        float show(Rect bounds, float offset);
    }
    private ScrollArea() {}

    static void show(Layout layout, Painter painter, Interaction interaction, Animations motion, ScrollState state,
            float height, ScrollOptions options, Runnable body) {
        interaction.key(state, () -> show(layout, painter, interaction, motion, state, height, options,
                (bounds, offset) -> layout.scrollContent(bounds, offset, body)));
    }

    static void virtualList(Layout layout, Painter painter, Interaction interaction, Animations motion, ScrollState state,
            float height, float rowHeight, int count, ScrollOptions options, IntFunction<?> key, IntConsumer row) {
        var contentHeight = rowHeight * count;
        if (!Float.isFinite(contentHeight) || !(rowHeight > 0) || count < 0) {
            throw new IllegalArgumentException("Invalid list dimensions");
        }
        interaction.key(state, () -> show(layout, painter, interaction, motion, state, height, options, (bounds, offset) -> {
            var visible = interaction.visibleBounds(bounds);
            var visibleOffset = Math.min(offset, Math.max(0, contentHeight - height));
            layout.virtualRows(bounds, visible, visibleOffset, rowHeight, count,
                    index -> interaction.key(key.apply(index), () -> row.accept(index)));
            return contentHeight;
        }));
    }

    private static void show(Layout layout, Painter painter, Interaction interaction, Animations motion,
            ScrollState state, float height, ScrollOptions options, Content body) {
        if (!Float.isFinite(height) || height < 0) throw new IllegalArgumentException("Invalid viewport height");
        var bounds = layout.place(layout.availableWidth(), height);
        var mode = options.scrollbar();
        var gutter = options.gutter() && mode != ScrollOptions.Scrollbar.NEVER ? GUTTER : 0;
        var content = new Rect(bounds.x(), bounds.y(), Math.max(0, bounds.w() - gutter), height);
        var offset = state.offset;
        var measured = new float[1];
        var input = interaction.input();
        var onEdge = interaction.containsPointer(new Rect(bounds.x() + bounds.w() - GUTTER,
                bounds.y(), GUTTER, height));

        // The pointer press goes to the overlay thumb when it covers a child control.
        var pressOnThumb = input.pressed && mode != ScrollOptions.Scrollbar.NEVER && state.thumb != null
                && interaction.containsPointer(bounds.intersect(state.thumb));
        if (pressOnThumb) input.pressed = false;
        try {
            // Give the content its own ID sequence so changing its rows preserves the scrollbar ID.
            painter.clip(content, () -> interaction.clip(content,
                    () -> interaction.group(() -> measured[0] = body.show(content, offset))));
        } finally {
            if (pressOnThumb) input.pressed = true;
        }
        var maximum = Math.max(0, measured[0] - height);
        var next = Math.min(offset, maximum);

        // The innermost viewport that can move consumes the wheel event.
        var moved = false;
        var over = interaction.containsPointer(bounds);
        if (input.scrollY != 0 && over) {
            var scrolled = (float) Math.clamp(next - input.scrollY, 0, maximum);
            moved = scrolled != next;
            if (moved) input.scrollY = 0;
            next = scrolled;
        }

        state.thumb = null;
        if (maximum > 0 && height > 0 && bounds.w() > 0) {
            var track = Math.max(0, height - 2 * INSET);
            var thumbHeight = Math.min(track, Math.max(MIN_THUMB, track * height / measured[0]));
            var travel = track - thumbHeight;
            var top = bounds.y() + INSET;
            var thumbY = top + travel * next / maximum;
            var thumbWidth = Math.min(BAR_WIDE, Math.max(0, bounds.w() - INSET));
            var thumbX = bounds.x() + bounds.w() - INSET - thumbWidth;
            var thumb = new Rect(thumbX, thumbY, thumbWidth, thumbHeight);
            var hit = interaction.scrollbarHit(bounds, thumb, mode != ScrollOptions.Scrollbar.NEVER && travel > 0);
            if (hit.captured() && input.pressed) state.grabOffset = input.mouseY - thumbY;
            if (hit.captured() && (input.dragged || input.released) && travel > 0) {
                next = Math.clamp((input.mouseY - top - state.grabOffset) / travel, 0, 1) * maximum;
                moved = true;
            } else if (hit.focused() && input.key != null) {
                var keyboard = switch (input.key) {
                    case UP -> Math.max(0, next - 24);
                    case DOWN -> Math.min(maximum, next + 24);
                    case HOME -> 0;
                    case END -> maximum;
                    default -> next;
                };
                moved |= keyboard != next;
                next = keyboard;
            }

            var wanted = mode != ScrollOptions.Scrollbar.NEVER && (hit.captured() || hit.showFocus() || moved
                    || switch (mode) {
                        case HOVER -> over;
                        case SCROLL -> onEdge;
                        case AUTO -> true;
                        case NEVER -> false;
                    });
            var now = motion.now();
            if (wanted || state.wanted) state.hideAt = now + HIDE_DELAY;
            state.wanted = wanted;
            var linger = mode != ScrollOptions.Scrollbar.NEVER && state.hideAt != Long.MIN_VALUE && now - state.hideAt < 0;
            if (linger && !wanted) motion.wakeAt(state.hideAt);
            var alpha = mode == ScrollOptions.Scrollbar.NEVER ? 0
                    : motion.fade(new Fade(hit.id()), wanted || linger, Motion.QUICK);
            if (alpha > 0 || wanted) {
                var wide = motion.animate(new Width(hit.id()), onEdge || hit.captured() ? 1 : 0, Motion.QUICK);
                var width = Math.min(thumbWidth, (float) (BAR + (BAR_WIDE - BAR) * wide));
                var y = top + travel * next / maximum;
                state.thumb = new Rect(thumbX, y, thumbWidth, thumbHeight);
                var ink = painter.theme().text();
                var opacity = hit.showFocus() ? 0.75 : 0.3 + 0.2 * wide;
                var color = (ink & 0x00FFFFFF) | (int) Math.round((ink >>> 24) * opacity * alpha) << 24;
                var bar = new Rect(bounds.x() + bounds.w() - INSET - width, y, width, thumbHeight);
                painter.clip(bounds, () -> painter.fill(bar, width / 2, color));
            }
        } else {
            state.wanted = false;
            state.hideAt = Long.MIN_VALUE;
        }
        if (offset != next) {
            state.offset = next;
            interaction.markChanged();
        }
    }
}
