package niui;

import niui.Layout.Rect;

/// Non-interactive elements for conveying status.
final class Indicators {
    /// The number of dots in a progress ring or spinner.
    static final int DOTS = 24;

    private final Layout layout;
    private final Painter painter;

    Indicators(Layout layout, Painter painter) {
        this.layout = layout;
        this.painter = painter;
    }

    void badge(String text, Tone tone) { this.badge(text, tone, 24); }

    void badge(String text, Tone tone, float rowHeight) {
        var theme = this.painter.theme();
        var width = this.layout.availableWidth();
        var padding = Math.min(theme.metrics().spacing() + 2, width / 4);
        var label = this.painter.fit(text, width - 2 * padding, 12, true);
        var slot = this.layout.place(2 * padding + this.painter.measure(label, 12, true).width(), rowHeight);
        var height = Math.min(24, rowHeight);
        var bounds = new Rect(slot.x(), slot.y() + (rowHeight - height) / 2, slot.w(), height);
        this.painter.fill(bounds, height / 2, tone.background(theme));
        this.painter.label(bounds, 0.5f, label, 12, true, tone.foreground(theme));
    }

    void alert(String text, Tone tone) {
        var theme = this.painter.theme();
        var width = this.layout.availableWidth();
        var padding = Math.min(theme.metrics().spacing() + 4, width / 4);
        var textWidth = width - 2 * padding;
        var line = this.painter.fit(text, textWidth, 13, true);
        var bounds = this.layout.place(width, Math.max(theme.metrics().controlHeight(), 32));
        this.painter.outline(bounds, theme.metrics().controlRadius(), tone.background(theme), theme.border(), 1);
        this.painter.label(new Rect(bounds.x() + padding, bounds.y(), textWidth, bounds.h()), 0,
                line, 13, true, tone.foreground(theme));
    }

    void key(String shortcut) { this.key(shortcut, 22); }

    void key(String shortcut, float rowHeight) {
        var theme = this.painter.theme();
        var width = this.layout.availableWidth();
        var padding = Math.min(7, width / 4);
        var label = this.painter.fit(shortcut, width - 2 * padding, 11, true);
        var slot = this.layout.place(this.painter.measure(label, 11, true).width() + 2 * padding, rowHeight);
        var height = Math.min(22, rowHeight);
        var bounds = new Rect(slot.x(), slot.y() + (rowHeight - height) / 2, slot.w(), height);
        this.painter.outline(bounds, 4, theme.hover(), theme.border(), 1);
        this.painter.label(bounds, 0.5f, label, 11, true, theme.text());
    }

    /// Draws `phase` dots of a ring, or the head of a spinner at dot `phase`.
    void ring(int phase, boolean spinning) { this.ring(phase, spinning, this.painter.theme().accent()); }

    /// Draws `phase` dots of a ring in `color`, or the head of a spinner at dot `phase`.
    void ring(int phase, boolean spinning, int color) {
        var theme = this.painter.theme();
        var size = Math.min(24, this.layout.availableWidth());
        var bounds = this.layout.place(size, 24);
        var scale = size / 24;
        for (var i = 0; i < DOTS; i++) {
            var angle = (double) i / DOTS * 2 * Math.PI - Math.PI / 2;
            var x = bounds.x() + (10 + (float) Math.cos(angle) * 10) * scale;
            var y = bounds.y() + 12 + ((float) Math.sin(angle) * 10 - 2) * scale;
            var active = spinning ? Math.floorMod(phase - i, DOTS) < 7 : i < phase;
            this.painter.fill(new Rect(x, y, 4 * scale, 4 * scale), 2 * scale, active ? color : theme.border());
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
