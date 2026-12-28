package niui;

import niui.Layout.Rect;

/// Non-interactive elements for conveying status.
final class Indicators {
    private final Layout layout;
    private final Painter painter;

    Indicators(Layout layout, Painter painter) {
        this.layout = layout;
        this.painter = painter;
    }

    void badge(String text, Tone tone) {
        var theme = this.painter.theme();
        var metrics = this.painter.measure(text, 12, true);
        var bounds = this.layout.place(metrics.width() + 20, 24);
        this.painter.fill(bounds, 12, tone.background(theme));
        this.painter.label(bounds, 0.5f, text, 12, true, tone.foreground(theme));
    }

    void alert(String text, Tone tone) {
        var theme = this.painter.theme();
        var bounds = this.layout.place(this.layout.availableWidth(), 34);
        this.painter.outline(bounds, 7, tone.background(theme), theme.border(), 1);
        var line = this.painter.fit(text, Math.max(0, bounds.w() - 24), 13, true);
        this.painter.label(new Rect(bounds.x() + 12, bounds.y(), bounds.w() - 24, bounds.h()), 0,
                line, 13, true, tone.foreground(theme));
    }

    void key(String shortcut) {
        var theme = this.painter.theme();
        var metrics = this.painter.measure(shortcut, 11, true);
        var bounds = this.layout.place(metrics.width() + 14, 22);
        this.painter.outline(bounds, 4, theme.hover(), theme.border(), 1);
        this.painter.label(bounds, 0.5f, shortcut, 11, true, theme.text());
    }

    void ring(double value, boolean spinning) {
        final int dots = 24;
        var theme = this.painter.theme();
        var bounds = this.layout.place(28, 28);
        var phase = (int) (value * dots);
        for (var i = 0; i < dots; i++) {
            var angle = (double) i / dots * 2 * Math.PI - Math.PI / 2;
            var x = bounds.x() + 12 + (float) Math.cos(angle) * 10;
            var y = bounds.y() + 12 + (float) Math.sin(angle) * 10;
            var active = spinning ? Math.floorMod(phase - i, dots) < 7 : i < phase;
            this.painter.fill(new Rect(x, y, 4, 4), 2, active ? theme.accent() : theme.border());
        }
    }

    void indeterminateProgress(double phase) {
        var theme = this.painter.theme();
        var bounds = this.layout.place(this.layout.availableWidth(), 8);
        this.painter.fill(bounds, 4, theme.border());
        var length = bounds.w() * 0.28f;
        var travel = bounds.w() - length;
        var x = bounds.x() + travel * (float) (0.5 - Math.cos(phase * 2 * Math.PI) / 2);
        this.painter.fill(new Rect(x, bounds.y(), length, bounds.h()), 4, theme.accent());
    }
}
