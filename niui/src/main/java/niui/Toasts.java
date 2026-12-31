package niui;

import java.util.Objects;
import niui.Layout.Rect;
import org.jspecify.annotations.Nullable;

/// A short status notification. Only the latest message is shown.
final class Toasts {
    private static final long DURATION = 2_800_000_000L;

    private record Notice(String message, Tone tone, long expires, Object motionKey) {}

    private @Nullable Notice notice;

    void show(String message, Tone tone, Animations motion) {
        var key = new Object();
        this.notice = new Notice(Objects.requireNonNull(message), Objects.requireNonNull(tone),
                motion.now() + DURATION, key);
        motion.animate(key, 0, Motion.QUICK);
    }

    void paint(Painter painter, Layout layout, Animations motion) {
        var current = this.notice;
        if (current == null) return;
        var shown = motion.now() - current.expires() < 0;
        var alpha = motion.animate(current.motionKey(), shown ? 1 : 0, Motion.QUICK);
        if (shown) motion.wakeAt(current.expires());
        else if (alpha == 0) {
            this.notice = null;
            return;
        }
        if (alpha == 0) return;

        var width = Math.min(360, Math.max(0, layout.width() - 24));
        var bounds = new Rect(layout.width() - width - 12, Math.max(0, layout.height() - 58), width, 44);
        var theme = painter.theme();
        var shade = current.tone().background(theme);
        var color = current.tone().foreground(theme);
        var body = bounds.inset(12);
        var display = painter.fit(current.message(), Math.max(0, body.w()), 13, true);
        painter.paint(painter.capture(() -> {
            painter.outline(bounds, 8, shade, theme.border(), 1);
            painter.label(body, 0, display, 13, true, color);
        }), alpha);
    }
}
