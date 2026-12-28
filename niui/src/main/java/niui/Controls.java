package niui;

import java.util.List;
import niui.Interaction.Response;
import niui.Layout.Rect;

/// Built-in controls that use shared layout, interaction and painting.
final class Controls {
    private static final Motion TAB_MOTION = new Motion(0.17, new Motion.CubicBezier(0.2, 0, 0.2, 1));
    private record SwitchMotion(Object id) {}
    private record ButtonHover(Object id) {}
    private enum TabMotion { INDICATOR }
    private enum OptionStyle { STANDARD, POPUP, TAB }
    record Trigger(Rect bounds, boolean clicked) {}

    private final Layout layout;
    private final Interaction interaction;
    private final Painter painter;
    private final Animations animations;

    Controls(Layout layout, Interaction interaction, Painter painter, Animations animations) {
        this.layout = layout;
        this.interaction = interaction;
        this.painter = painter;
        this.animations = animations;
    }

    private void ring(Rect r, float radius, Response hit) {
        var color = hit.showFocus() ? this.painter.theme().focus() : 0;
        this.painter.outline(r.inset(-2), radius + 2, 0, color, 2);
    }

    boolean button(String label, ButtonVariant variant, boolean enabled) {
        var theme = this.painter.theme();
        var m = this.painter.measure(label, 13, true);
        var r = this.layout.place(m.width() + 32, 32);
        var hit = this.interaction.hit(r, enabled, true);
        var hover = (float) this.animations.fade(new ButtonHover(hit.id()), hit.hover(), Motion.QUICK);
        var overlay = hit.held() ? theme.pressed() : opacity(theme.hover(), hover);
        var fill = !enabled ? theme.hover() : switch (variant) {
            case PRIMARY -> hit.held() ? theme.accentPressed() : mix(theme.accent(), theme.accentHover(), hover);
            case SECONDARY -> hit.held() ? theme.pressed() : mix(theme.surface(), theme.hover(), hover);
            case OUTLINE, GHOST, LINK -> overlay;
            case DANGER -> hit.held() ? 0xFF8E2635 : mix(0xFFC33D50, 0xFFAB3445, hover);
        };
        var border = !enabled || variant == ButtonVariant.SECONDARY || variant == ButtonVariant.OUTLINE
                ? theme.border() : fill;
        var text = !enabled ? theme.muted() : switch (variant) {
            case PRIMARY -> theme.onAccent();
            case DANGER -> 0xFFFFFFFF;
            case LINK -> Tone.INFO.foreground(theme);
            default -> theme.text();
        };
        this.ring(r, 6, hit);
        this.painter.outline(r, 6, fill, border, 1);
        this.painter.label(r, 0.5f, label, 13, true, text);
        return hit.clicked();
    }

    boolean option(String label, boolean selected, float width, float alignment) {
        var m = this.painter.measure(label, 13, selected);
        var r = this.layout.place(width > 0 ? width : m.width() + 22, 30);
        return this.optionAt(r, label, selected, OptionStyle.STANDARD, alignment);
    }

    boolean popupOption(String label, boolean selected, float width, float height) {
        return this.optionAt(this.layout.place(width, height), label, selected, OptionStyle.POPUP, 0);
    }

    private boolean optionAt(Rect r, String label, boolean selected, OptionStyle style, float alignment) {
        var theme = this.painter.theme();
        var hit = this.interaction.hit(r, r.w() > 0, true);
        this.ring(r, 5, hit);
        var highlighted = switch (style) {
            case STANDARD -> selected;
            case POPUP -> hit.focused();
            case TAB -> false;
        };
        var fill = highlighted ? theme.selection() : hit.held() ? theme.pressed() : hit.hover() ? theme.hover() : 0;
        this.painter.fill(r, 5, fill);
        var padding = Math.min(8, r.w() / 10);
        var textWidth = r.w() - 2 * padding;
        this.painter.label(new Rect(r.x() + padding, r.y(), textWidth, r.h()),
                alignment, this.painter.fit(label, textWidth, 13, selected), 13, selected, theme.text());
        return hit.clicked();
    }

    int tabs(int selected, List<String> labels) {
        if (labels.isEmpty()) return -1;
        var current = Math.clamp(selected, 0, labels.size() - 1);
        var area = this.layout.place(this.layout.availableWidth(), 32);
        if (area.w() < labels.size()) return current;
        var theme = this.painter.theme();
        var width = area.w() / labels.size();
        var next = current;
        for (var i = 0; i < labels.size(); i++) {
            var bounds = new Rect(area.x() + i * width, area.y(), width, 29);
            if (this.optionAt(bounds, labels.get(i), i == current, OptionStyle.TAB, 0.5f)) next = i;
        }
        this.painter.fill(new Rect(area.x(), area.y() + 31, area.w(), 1), 0, theme.border());
        // Animate a normalized position so timing does not depend on window width.
        var fraction = labels.size() == 1 ? 0 : (double) current / (labels.size() - 1);
        var value = this.animations.animate(this.interaction.scopedKey(TabMotion.INDICATOR), fraction, TAB_MOTION);
        var x = area.x() + (float) value * (area.w() - width);
        this.painter.fill(new Rect(x, area.y() + 30, width, 2), 1, theme.accent());
        return next;
    }

    void headerCell(String label, float width) {
        var bounds = this.layout.place(width, 21);
        this.painter.label(bounds, 0.5f, this.painter.fit(label, width, 11, true), 11, true, this.painter.theme().muted());
    }

    Trigger popupTrigger(String label, boolean enabled, float width) {
        var theme = this.painter.theme();
        var bounds = this.layout.place(width, 32);
        var hit = this.interaction.hit(bounds, enabled, true);
        this.ring(bounds, 6, hit);
        this.painter.outline(bounds, 6, enabled ? this.controlFill(hit) : theme.hover(), theme.border(), 1);
        var text = new Rect(bounds.x() + 10, bounds.y(), Math.max(0, bounds.w() - 32), bounds.h());
        var display = this.painter.fit(label, text.w(), 13, false);
        this.painter.label(text, 0, display, 13, false, enabled ? theme.text() : theme.muted());
        if (bounds.w() >= 24) {
            this.painter.label(new Rect(bounds.x() + bounds.w() - 24, bounds.y(), 24, bounds.h()),
                    0.5f, "▾", 11, true, theme.muted());
        }
        return new Trigger(this.interaction.visibleBounds(bounds), hit.clicked());
    }

    /// A full-width option for navigation. Returns true when activated.
    boolean navItem(String label, boolean selected) {
        var theme = this.painter.theme();
        var r = this.layout.place(this.layout.availableWidth(), 34);
        var hit = this.interaction.hit(r, true, true);
        this.ring(r, 6, hit);
        var fill = selected ? theme.selection() : hit.held() ? theme.pressed()
                : hit.hover() ? theme.hover() : 0;
        this.painter.fill(r, 6, fill);
        this.painter.label(new Rect(r.x() + 11, r.y(), r.w() - 22, r.h()), 0, label, 13, selected, theme.text());
        return hit.clicked();
    }

    private int controlFill(Response hit) {
        var theme = this.painter.theme();
        return hit.held() ? theme.pressed() : hit.hover() ? theme.hover() : theme.surface();
    }

    private int choiceFill(Response hit, boolean on) {
        var theme = this.painter.theme();
        return on ? hit.held() ? theme.accentPressed()
                : hit.hover() ? theme.accentHover() : theme.accent() : this.controlFill(hit);
    }

    /// Returns the new value.
    boolean checkbox(String label, boolean value) {
        return this.choice(label, value, false);
    }

    /// Returns true when the option is selected. The app owns the value shared by a group.
    boolean radio(String label, boolean selected) {
        return this.choice(label, selected, true);
    }

    private boolean choice(String label, boolean value, boolean radio) {
        var theme = this.painter.theme();
        var m = this.painter.measure(label, 13, false);
        var r = this.layout.place(24 + m.width(), 22);
        var hit = this.interaction.hit(r, true, true);
        var on = radio ? hit.clicked() || value : hit.clicked() != value;
        var box = new Rect(r.x(), r.y() + 3, 16, 16);
        var radius = radio ? 8 : 4;
        var fill = this.choiceFill(hit, on);
        this.ring(box, radius, hit);
        this.painter.outline(box, radius, fill, on ? fill : theme.border(), 1);
        if (radio) {
            this.painter.fill(box.inset(5), 3, on ? theme.onAccent() : 0);
        } else {
            this.painter.label(box, 0.5f, "✓", 12, true, on ? theme.onAccent() : 0);
        }
        this.painter.label(new Rect(r.x() + 24, r.y(), m.width(), r.h()), 0, label, 13, false, theme.text());
        return on;
    }

    /// Returns the new on/off value.
    boolean toggleSwitch(String label, boolean value) {
        var theme = this.painter.theme();
        var m = this.painter.measure(label, 13, false);
        var r = this.layout.place(45 + m.width(), 24);
        var hit = this.interaction.hit(r, true, true);
        var on = hit.clicked() != value;
        var track = new Rect(r.x(), r.y() + 2, 36, 20);
        this.ring(track, 10, hit);
        // The app adopts the click result during this pass. The next pass starts the motion.
        var position = (float) this.animations.animate(new SwitchMotion(hit.id()), value ? 1 : 0, Motion.QUICK);
        var fill = mix(theme.border(), this.choiceFill(hit, true), position);
        this.painter.fill(track, 10, fill);
        this.painter.fill(new Rect(track.x() + 2 + 16 * position, track.y() + 2, 16, 16), 8,
                mix(theme.surface(), theme.onAccent(), position));
        this.painter.label(new Rect(r.x() + 45, r.y(), m.width(), r.h()), 0, label, 13, false, theme.text());
        return on;
    }

    private static int opacity(int color, float amount) {
        return color & 0x00FFFFFF | Math.round((color >>> 24) * amount) << 24;
    }

    private static int mix(int from, int to, float fraction) {
        if (fraction == 0) return from;
        if (fraction == 1) return to;
        var color = 0;
        for (var shift = 0; shift < 32; shift += 8) {
            var a = from >>> shift & 255;
            var b = to >>> shift & 255;
            color |= Math.round(a + (b - a) * fraction) << shift;
        }
        return color;
    }

    static double fraction(double value) {
        return Double.isNaN(value) ? 0 : Math.clamp(value, 0, 1);
    }

    /// A draggable value between 0 and 1. Arrow keys adjust it by one percentage point.
    double slider(double value) {
        var theme = this.painter.theme();
        var current = fraction(value);
        var r = this.layout.place(this.layout.availableWidth(), 24);
        var track = new Rect(r.x() + 8, r.y() + 9, Math.max(0, r.w() - 16), 6);
        var hit = this.interaction.hit(r, track.w() > 0, false);
        var next = this.sliderValue(track, hit, current, 0, 1);
        if (track.w() > 0) {
            this.ring(r, 12, hit);
            this.painter.fill(track, 3, theme.border());
            this.painter.fill(new Rect(track.x(), track.y(), (float) (track.w() * next), track.h()), 3, theme.accent());
            var thumb = new Rect(track.x() + (float) (track.w() * next) - 8, r.y() + 4, 16, 16);
            this.painter.outline(thumb, 8, this.controlFill(hit), theme.accent(), 2);
        }
        return next;
    }

    Ui.Range rangeSlider(Ui.Range range) {
        var a = fraction(range.low());
        var b = fraction(range.high());
        var low = Math.min(a, b);
        var high = Math.max(a, b);
        var bounds = this.layout.place(this.layout.availableWidth(), 24);
        var track = new Rect(bounds.x() + 8, bounds.y() + 9, Math.max(0, bounds.w() - 16), 6);
        if (track.w() == 0) return new Ui.Range(low, high);

        var split = (float) (8 + track.w() * (low + high) / 2);
        var lowHit = this.interaction.hit(new Rect(bounds.x(), bounds.y(), split, bounds.h()), true, false);
        var highHit = this.interaction.hit(new Rect(bounds.x() + split, bounds.y(),
                bounds.w() - split, bounds.h()), true, false);
        low = this.sliderValue(track, lowHit, low, 0, high);
        high = this.sliderValue(track, highHit, high, low, 1);

        var theme = this.painter.theme();
        var start = track.x() + (float) (track.w() * low);
        var end = track.x() + (float) (track.w() * high);
        this.painter.fill(track, 3, theme.border());
        this.painter.fill(new Rect(start, track.y(), end - start, track.h()), 3, theme.accent());
        this.thumb(start, bounds.y() + 4, lowHit);
        this.thumb(end, bounds.y() + 4, highHit);
        return new Ui.Range(low, high);
    }

    private void thumb(float x, float y, Response hit) {
        var thumb = new Rect(x - 8, y, 16, 16);
        this.ring(thumb, 8, hit);
        this.painter.outline(thumb, 8, this.controlFill(hit), this.painter.theme().accent(), 2);
    }

    private double sliderValue(Rect track, Response hit, double current, double minimum, double maximum) {
        var input = this.interaction.input();
        var next = current;
        if (hit.captured() && (input.pressed || input.dragged && input.down || input.released)) {
            next = fraction((input.mouseX - track.x()) / track.w());
        } else if (hit.focused() && input.key != null) {
            next = switch (input.key) {
                case LEFT, DOWN -> fraction(current - 0.01);
                case RIGHT, UP -> fraction(current + 0.01);
                case HOME -> minimum;
                case END -> maximum;
                default -> current;
            };
        }
        return Math.clamp(next, minimum, maximum);
    }

    /// A read-only bar as wide as its column, filled to `fraction`.
    void progress(double fraction) {
        var theme = this.painter.theme();
        var r = this.layout.place(this.layout.availableWidth(), 8);
        this.painter.fill(r, 4, theme.border());
        this.painter.fill(new Rect(r.x(), r.y(), (float) (r.w() * fraction(fraction)), r.h()), 4, theme.accent());
    }
}
