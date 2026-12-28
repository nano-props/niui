package niui;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import niui.Layout.Rect;

/// A vertical viewport with clipped painting and pointer hit testing.
final class ScrollArea {
    @FunctionalInterface
    private interface Content {
        float show(Rect bounds, float offset);
    }
    private ScrollArea() {}

    static void show(Layout layout, Painter painter, Interaction interaction, ScrollState state,
            float height, Runnable body) {
        interaction.key(state, () -> show(layout, painter, interaction, state, height,
                (bounds, offset) -> layout.scrollContent(bounds, offset, body)));
    }

    static void virtualList(Layout layout, Painter painter, Interaction interaction, ScrollState state,
            float height, float rowHeight, int count, IntFunction<?> key, IntConsumer row) {
        var contentHeight = rowHeight * count;
        if (!Float.isFinite(contentHeight) || !(rowHeight > 0) || count < 0) {
            throw new IllegalArgumentException("Invalid list dimensions");
        }
        interaction.key(state, () -> show(layout, painter, interaction, state, height, (bounds, offset) -> {
            var visible = interaction.visibleBounds(bounds);
            var visibleOffset = Math.min(offset, Math.max(0, contentHeight - height));
            layout.virtualRows(bounds, visible, visibleOffset, rowHeight, count,
                    index -> interaction.key(key.apply(index), () -> row.accept(index)));
            return contentHeight;
        }));
    }

    private static void show(Layout layout, Painter painter, Interaction interaction, ScrollState state,
            float height, Content body) {
        if (!Float.isFinite(height) || height < 0) throw new IllegalArgumentException("Invalid viewport height");
        var bounds = layout.place(layout.availableWidth(), height);
        var content = new Rect(bounds.x(), bounds.y(), Math.max(0, bounds.w() - 14), height);
        var offset = state.offset;
        var measured = new float[1];
        // Content has its own ID sequence so changing its rows preserves the scrollbar ID.
        painter.clip(content, () -> interaction.clip(content,
                () -> interaction.group(() -> measured[0] = body.show(content, offset))));
        var maximum = Math.max(0, measured[0] - height);
        var next = Math.min(offset, maximum);
        var input = interaction.input();

        // The innermost viewport that can move consumes the wheel event.
        if (input.scrollY != 0 && interaction.containsPointer(bounds)) {
            var scrolled = (float) Math.clamp(next - input.scrollY, 0, maximum);
            if (scrolled != next) input.scrollY = 0;
            next = scrolled;
        }

        if (maximum > 0 && bounds.w() >= 14 && height > 0) {
            var track = new Rect(bounds.x() + bounds.w() - 10, bounds.y(), 10, height);
            var thumbHeight = Math.min(height, Math.max(18, height * height / measured[0]));
            var travel = height - thumbHeight;
            var thumbTop = track.y() + travel * next / maximum;
            var hit = interaction.hit(track, travel > 0, false);
            if (hit.captured() && input.pressed) {
                state.grabOffset = input.mouseY >= thumbTop && input.mouseY < thumbTop + thumbHeight
                        ? input.mouseY - thumbTop : thumbHeight / 2;
            }
            if (hit.captured() && (input.pressed || input.dragged || input.released)) {
                var position = (input.mouseY - track.y() - state.grabOffset) / travel;
                next = Math.clamp(position, 0, 1) * maximum;
                thumbTop = track.y() + travel * next / maximum;
            } else if (hit.focused() && input.key != null) {
                next = switch (input.key) {
                    case UP -> Math.max(0, next - 24);
                    case DOWN -> Math.min(maximum, next + 24);
                    case HOME -> 0;
                    case END -> maximum;
                    default -> next;
                };
                thumbTop = track.y() + travel * next / maximum;
            }
            var t = painter.theme();
            painter.fill(track, 5, t.hover());
            painter.fill(new Rect(track.x() + 2, thumbTop, 6, thumbHeight), 3,
                    hit.showFocus() || hit.held() ? t.accent() : t.muted());
        }
        if (offset != next) {
            state.offset = next;
            interaction.markChanged();
        }
    }
}
