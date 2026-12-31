package niui;

import java.util.List;
import niui.Interaction.Response;
import niui.Layout.Rect;
import niui.icons.Icon;
import niui.icons.Icons;
import org.jspecify.annotations.Nullable;

/// Built-in controls that use shared layout, interaction and painting.
final class Controls {
    private static final Motion TAB_MOTION = new Motion(0.17, new Motion.CubicBezier(0.2, 0, 0.2, 1));
    private record SwitchMotion(Object id) {}
    private record SwitchHover(Object id) {}
    private record SwitchPress(Object id) {}
    private record PopupHover(Object id) {}
    private record ButtonHover(Object id) {}
    private enum TabMotion { INDICATOR }
    private enum OptionStyle { STANDARD, POPUP, TAB, SEGMENT }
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
        this.ring(r, radius, hit.showFocus());
    }

    private void ring(Rect r, float radius, boolean focused) {
        var color = focused ? this.painter.theme().focus() : 0;
        this.painter.outline(r.inset(-2), radius + 2, 0, color, 2);
    }

    boolean button(String label, ButtonVariant variant, @Nullable Icon icon, boolean enabled) {
        var theme = this.painter.theme();
        var m = this.painter.measure(label, 13, true);
        var metrics = theme.metrics();
        var iconSize = metrics.controlHeight() / 2;
        var leading = icon == null ? 0 : iconSize + (label.isEmpty() ? 0 : metrics.spacing());
        var width = Math.min(this.layout.availableWidth(), this.buttonWidth(label, icon, m.width()));
        var padding = Math.min(metrics.spacing() * 2, Math.max(0, (width - leading - Math.min(m.width(), 12)) / 2));
        var r = this.layout.place(width, metrics.controlHeight());
        var hit = this.interaction.hit(r, enabled && width >= Math.min(16, iconSize), true);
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
        this.ring(r, metrics.controlRadius(), hit);
        this.painter.outline(r, metrics.controlRadius(), fill, border, 1);
        if (icon != null && width >= iconSize) {
            var x = label.isEmpty() ? r.x() + (r.w() - iconSize) / 2 : r.x() + padding;
            this.painter.icon(new Rect(x, r.y(), iconSize, r.h()), icon, text);
        }
        var labelWidth = Math.max(0, width - 2 * padding - leading);
        this.painter.label(new Rect(r.x() + padding + leading, r.y(), labelWidth, r.h()), 0,
                this.painter.fit(label, labelWidth, 13, true), 13, true, text);
        return hit.clicked();
    }

    float buttonWidth(String label, @Nullable Icon icon) {
        return this.buttonWidth(label, icon, this.painter.measure(label, 13, true).width());
    }

    private float buttonWidth(String label, @Nullable Icon icon, float textWidth) {
        var metrics = this.painter.theme().metrics();
        if (label.isEmpty() && icon != null) return metrics.controlHeight();
        return (float) Math.ceil(textWidth + 4 * metrics.spacing()
                + (icon == null ? 0 : metrics.controlHeight() / 2 + metrics.spacing()));
    }

    boolean option(String label, boolean selected, float width, float alignment) {
        var m = this.painter.measure(label, 13, selected);
        var metrics = this.painter.theme().metrics();
        var r = this.layout.place(Math.min(this.layout.availableWidth(),
                        width > 0 ? width : m.width() + 2 * (metrics.spacing() + 3)),
                metrics.controlHeight() - 2);
        return this.optionAt(r, label, selected, OptionStyle.STANDARD, alignment);
    }

    boolean popupOption(String label, boolean selected, float width, float height) {
        return this.optionAt(this.layout.place(width, height), label, selected, OptionStyle.POPUP, 0);
    }

    float widestMenuLabel(ChoiceList options) {
        var width = 0f;
        for (var i = 0; i < options.size(); i++) {
            width = Math.max(width, this.painter.measure(options.label(i), 13, false).width());
        }
        return width;
    }

    private boolean optionAt(Rect r, String label, boolean selected, OptionStyle style, float alignment) {
        var hit = this.interaction.hit(r, r.w() > 0, true);
        this.paintOption(r, label, selected, style, alignment, hit.hover(), hit.held(), hit.showFocus());
        return hit.clicked();
    }

    private void paintOption(Rect r, String label, boolean selected, OptionStyle style, float alignment,
            boolean hover, boolean held, boolean showFocus) {
        var theme = this.painter.theme();
        var radius = Math.min(theme.metrics().controlRadius(), r.h() / 2);
        this.ring(r, radius, showFocus);
        var highlighted = switch (style) {
            case STANDARD, SEGMENT -> selected;
            case POPUP -> showFocus;
            case TAB -> false;
        };
        var fill = highlighted ? style == OptionStyle.SEGMENT ? theme.surface() : theme.selection()
                : held ? theme.pressed() : hover ? theme.hover() : 0;
        var border = highlighted && style == OptionStyle.SEGMENT;
        this.painter.outline(r, radius, fill, border ? theme.border() : 0, border ? 1 : 0);
        var padding = Math.min(theme.metrics().spacing(), r.w() / 10);
        var textWidth = r.w() - 2 * padding;
        var tail = style == OptionStyle.POPUP ? 18 : 0;
        var available = Math.max(0, textWidth - tail);
        this.painter.label(new Rect(r.x() + padding, r.y(), available, r.h()),
                alignment, this.painter.fit(label, available, 13, selected), 13, selected, theme.text());
        if (style == OptionStyle.POPUP && selected && r.w() >= 24) {
            this.painter.icon(new Rect(r.x() + r.w() - padding - 14, r.y(), 14, r.h()), Icons.CHECK, theme.accent());
        }
    }

    int segmented(int selected, List<String> labels) {
        if (labels.isEmpty()) return -1;
        var current = Math.clamp(selected, 0, labels.size() - 1);
        var theme = this.painter.theme();
        var metrics = theme.metrics();
        var inset = metrics.spacing() * 0.375f;
        var area = this.layout.place(this.layout.availableWidth(), metrics.controlHeight() + 2 * inset);
        var content = area.inset(inset);
        if (content.w() < labels.size()) {
            this.interaction.skipHit();
            return current;
        }
        this.painter.fill(area, metrics.controlRadius() + inset, theme.hover());
        return this.optionGroup(content, current, labels, OptionStyle.SEGMENT);
    }

    int tabs(int selected, List<String> labels) {
        if (labels.isEmpty()) return -1;
        var current = Math.clamp(selected, 0, labels.size() - 1);
        var theme = this.painter.theme();
        var area = this.layout.place(this.layout.availableWidth(), theme.metrics().controlHeight());
        if (area.w() < labels.size()) {
            this.interaction.skipHit();
            return current;
        }
        var width = area.w() / labels.size();
        var next = this.optionGroup(new Rect(area.x(), area.y(), area.w(), area.h() - 3),
                current, labels, OptionStyle.TAB);
        this.painter.fill(new Rect(area.x(), area.y() + area.h() - 1, area.w(), 1), 0, theme.border());
        // Animate a normalized position so timing does not depend on window width.
        var fraction = labels.size() == 1 ? 0 : (double) current / (labels.size() - 1);
        var value = this.animations.animate(this.interaction.scopedKey(TabMotion.INDICATOR), fraction, TAB_MOTION);
        var x = area.x() + (float) value * (area.w() - width);
        this.painter.fill(new Rect(x, area.y() + area.h() - 2, width, 2), 1, theme.accent());
        return next;
    }

    /// A choice strip has one Tab stop. Arrows select and wrap within it.
    private int optionGroup(Rect area, int current, List<String> labels, OptionStyle style) {
        var gap = style == OptionStyle.SEGMENT ? Math.min(4, area.w() / labels.size() / 3) : 0;
        var width = (area.w() - gap * (labels.size() - 1)) / labels.size();
        var hit = this.interaction.hit(area, true, false);
        var input = this.interaction.input();
        var next = current;
        if (hit.focused() && input.key != null) {
            next = switch (input.key) {
                case LEFT -> Math.floorMod(current - 1, labels.size());
                case RIGHT -> (current + 1) % labels.size();
                case HOME -> 0;
                case END -> labels.size() - 1;
                default -> current;
            };
        }
        for (var i = 0; i < labels.size(); i++) {
            var bounds = new Rect(area.x() + i * (width + gap), area.y(), width, area.h());
            var hover = hit.hover() && this.interaction.containsPointer(bounds);
            var pressed = hit.captured() && this.interaction.containsPress(bounds);
            if (hover && pressed && input.released) next = i;
            this.paintOption(bounds, labels.get(i), i == current, style, 0.5f, hover,
                    hover && pressed && input.down, hit.showFocus() && i == current);
        }
        return next;
    }

    void headerCell(String label, float width, float height) {
        var bounds = this.layout.place(Math.min(width, this.layout.availableWidth()), height);
        this.painter.label(bounds, 0.5f, this.painter.fit(label, bounds.w(), 11, true), 11, true,
                this.painter.theme().muted());
    }

    void breadcrumbSeparator() {
        var theme = this.painter.theme();
        var bounds = this.layout.place(Math.min(16, this.layout.availableWidth()), theme.metrics().controlHeight());
        this.painter.icon(bounds, Icons.CHEVRON_RIGHT, theme.muted());
    }

    void breadcrumbEnd(String label) {
        var theme = this.painter.theme();
        label = this.painter.fit(label, this.layout.availableWidth(), 13, true);
        var bounds = this.layout.place(this.painter.measure(label, 13, true).width(), theme.metrics().controlHeight());
        this.painter.label(bounds, 0, label, 13, true, theme.text());
    }

    Trigger popupTrigger(String label, boolean enabled, boolean open, float width) {
        var theme = this.painter.theme();
        var metrics = theme.metrics();
        var bounds = this.layout.place(width, metrics.controlHeight());
        var hit = this.interaction.hit(bounds, enabled, true);
        this.ring(bounds, metrics.controlRadius(), hit);
        var hover = (float) this.animations.fade(new PopupHover(hit.id()), hit.hover(), Motion.FEEDBACK);
        var fill = !enabled ? theme.hover() : hit.held() ? theme.pressed() : mix(theme.surface(), theme.hover(), hover);
        this.painter.outline(bounds, metrics.controlRadius(), fill, open ? theme.focus() : theme.border(), 1);
        var text = new Rect(bounds.x() + 10, bounds.y(), Math.max(0, bounds.w() - 32), bounds.h());
        var display = this.painter.fit(label, text.w(), 13, false);
        this.painter.label(text, 0, display, 13, false, enabled ? theme.text() : theme.muted());
        if (bounds.w() >= 24) {
            this.painter.icon(new Rect(bounds.x() + bounds.w() - 22, bounds.y(), 14, bounds.h()),
                    Icons.CHEVRON_DOWN, theme.muted());
        }
        return new Trigger(this.interaction.visibleBounds(bounds), hit.clicked());
    }

    /// A full-width option for navigation. Returns true when activated.
    boolean navItem(String label, String subtitle, Ui.@Nullable LeadingGraphic graphic, String detail, boolean selected) {
        var theme = this.painter.theme();
        var metrics = theme.metrics();
        var width = this.layout.availableWidth();
        var padding = Math.min(metrics.spacing() + 3, width / 4);
        var iconSize = metrics.controlHeight() / 2;
        var visibleGraphic = width >= iconSize + 2 * padding ? graphic : null;
        var leading = visibleGraphic == null ? padding : padding + iconSize + metrics.spacing();
        var subtitleWidth = Math.max(0, width - leading - padding);
        var lines = subtitle.isEmpty() ? List.<String>of() : this.painter.wrap(subtitle, subtitleWidth, 12, false);
        var lineHeights = new float[lines.size()];
        var secondary = 0f;
        for (var i = 0; i < lines.size(); i++) {
            lineHeights[i] = Math.max(18, this.painter.measure(lines.get(i), 12, false).height());
            secondary += lineHeights[i];
        }
        var lineHeight = metrics.rowHeight() + (lines.isEmpty() ? 0 : 5);
        var bounds = this.layout.place(width, lineHeight + secondary);
        var hit = this.interaction.hit(bounds, bounds.w() > 0, true);
        this.ring(bounds, metrics.controlRadius(), hit);
        var fill = selected ? theme.selection() : hit.held() ? theme.pressed() : hit.hover() ? theme.hover() : 0;
        this.painter.fill(bounds, metrics.controlRadius(), fill);
        if (visibleGraphic != null) {
            var slot = new Rect(bounds.x() + padding, bounds.y(), iconSize, lineHeight);
            switch (visibleGraphic) {
                case Ui.LeadingGraphic.Glyph(var icon, var color) -> this.painter.icon(slot, icon, color);
                case Ui.LeadingGraphic.Image(var bitmap) -> this.painter.image(slot, bitmap);
            }
        }
        detail = this.painter.fit(detail, Math.min(bounds.w() * 0.35f,
                Math.max(0, bounds.w() - leading - padding)), 12, true);
        var detailWidth = this.painter.measure(detail, 12, true).width();
        var trailing = padding + (detail.isEmpty() ? 0 : detailWidth + metrics.spacing());
        var labelWidth = Math.max(0, bounds.w() - leading - trailing);
        this.painter.label(new Rect(bounds.x() + leading, bounds.y(), labelWidth, lineHeight), 0,
                this.painter.fit(label, labelWidth, 13, selected), 13, selected, theme.text());
        var y = bounds.y() + lineHeight - 4;
        for (var i = 0; i < lines.size(); i++) {
            this.painter.label(new Rect(bounds.x() + leading, y, subtitleWidth, lineHeights[i]), 0,
                    lines.get(i), 12, false, theme.muted());
            y += lineHeights[i];
        }
        if (!detail.isEmpty()) {
            var detailBounds = new Rect(bounds.x() + bounds.w() - detailWidth - padding,
                    bounds.y(), detailWidth, lineHeight);
            this.painter.label(detailBounds, 1, detail, 12, true, theme.muted());
        }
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
        return this.checkbox(label, value, 22);
    }

    boolean checkbox(String label, boolean value, float height) {
        return this.choice(label, value, false, height);
    }

    /// Returns true when the option is selected. The app owns the value shared by a group.
    boolean radio(String label, boolean selected) {
        return this.choice(label, selected, true, 22);
    }

    private boolean choice(String label, boolean value, boolean radio, float height) {
        var theme = this.painter.theme();
        if (this.layout.availableWidth() < 16) {
            this.interaction.skipHit();
            return value;
        }
        label = this.painter.fit(label, Math.max(0, this.layout.availableWidth() - 24), 13, false);
        var m = this.painter.measure(label, 13, false);
        var r = this.layout.place(Math.min(this.layout.availableWidth(), 24 + m.width()), height);
        var hit = this.interaction.hit(r, true, true);
        var on = radio ? hit.clicked() || value : hit.clicked() != value;
        var box = new Rect(r.x(), r.y() + (height - 16) / 2, 16, 16);
        var radius = radio ? 8 : theme.metrics().smallRadius();
        var fill = this.choiceFill(hit, on);
        this.ring(box, radius, hit);
        this.painter.outline(box, radius, fill, on ? fill : theme.border(), 1);
        if (radio) {
            this.painter.fill(box.inset(5), 3, on ? theme.onAccent() : 0);
        } else {
            this.painter.icon(box.inset(2), Icons.CHECK, on ? theme.onAccent() : 0);
        }
        this.painter.label(new Rect(r.x() + 24, r.y(), m.width(), r.h()), 0, label, 13, false, theme.text());
        return on;
    }

    /// Returns the new on/off value.
    boolean toggleSwitch(String label, boolean value) {
        var theme = this.painter.theme();
        if (this.layout.availableWidth() < 36) {
            this.interaction.skipHit();
            return value;
        }
        label = this.painter.fit(label, Math.max(0, this.layout.availableWidth() - 45), 13, false);
        var m = this.painter.measure(label, 13, false);
        var r = this.layout.place(Math.min(this.layout.availableWidth(), 45 + m.width()), 24);
        var hit = this.interaction.hit(r, true, true);
        var on = hit.clicked() != value;
        var track = new Rect(r.x(), r.y() + 2, 36, 20);
        this.ring(track, 10, hit);
        var position = (float) this.animations.animate(new SwitchMotion(hit.id()), on ? 1 : 0, Motion.FEEDBACK);
        var hover = (float) this.animations.fade(new SwitchHover(hit.id()), hit.hover(), Motion.FEEDBACK);
        var press = (float) this.animations.fade(new SwitchPress(hit.id()), hit.held(), Motion.FEEDBACK);
        var offFill = mix(mix(theme.border(), theme.muted(), 0.16f * hover), theme.muted(), 0.25f * press);
        var onFill = mix(mix(theme.accent(), theme.accentHover(), hover), theme.accentPressed(), press);
        var fill = mix(offFill, onFill, position);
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
        var split = (float) (8 + track.w() * (low + high) / 2);
        var enabled = track.w() > 0;
        var lowHit = this.interaction.hit(new Rect(bounds.x(), bounds.y(), split, bounds.h()), enabled, false);
        var highHit = this.interaction.hit(new Rect(bounds.x() + split, bounds.y(),
                bounds.w() - split, bounds.h()), enabled, false);
        if (!enabled) return new Ui.Range(low, high);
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
    void progress(double fraction, int color) {
        var theme = this.painter.theme();
        var r = this.layout.place(this.layout.availableWidth(), 8);
        this.painter.fill(r, 4, theme.border());
        this.painter.fill(new Rect(r.x(), r.y(), (float) (r.w() * fraction(fraction)), r.h()), 4, color);
    }

    /// Stars with one Tab stop. Left, Right, Home and End change the rating; the pointer previews
    /// the stars it would choose.
    int rating(int value, int max) {
        final float star = 20, gap = 4;
        var current = Math.clamp(value, 0, max);
        var theme = this.painter.theme();
        var area = this.layout.place(Math.min(this.layout.availableWidth(), max * star + (max - 1) * gap), star);
        if (area.w() < max * star + (max - 1) * gap) {
            this.interaction.skipHit();
            return current;
        }
        var hit = this.interaction.hit(area, true, false);
        var input = this.interaction.input();
        var next = current;
        if (hit.focused() && input.key != null) {
            next = switch (input.key) {
                case LEFT -> Math.max(Math.min(current, 1), current - 1);
                case RIGHT -> Math.min(max, current + 1);
                case HOME -> 1;
                case END -> max;
                default -> current;
            };
        }
        var shown = current;
        for (var i = 0; i < max; i++) {
            var bounds = new Rect(area.x() + i * (star + gap), area.y(), star, star);
            if (hit.hover() && this.interaction.containsPointer(bounds)) {
                shown = i + 1;
                if (hit.captured() && this.interaction.containsPress(bounds) && input.released) next = i + 1;
            }
        }
        var on = Tone.WARNING.solid(theme);
        for (var i = 0; i < max; i++) {
            this.painter.icon(new Rect(area.x() + i * (star + gap), area.y(), star, star), Icons.STAR,
                    i < shown ? on : theme.border());
        }
        this.ring(area, 4, hit);
        return next;
    }
}
