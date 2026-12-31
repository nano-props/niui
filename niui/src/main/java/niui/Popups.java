package niui;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import niui.Layout.Rect;
import org.jspecify.annotations.Nullable;

/// One anchored popup at a time, painted above the normal layout.
final class Popups {
    private record Fade(Object key) {}
    private record Choice(Object key, ChoiceList options, int index) {}
    private record MenuLabels(ChoiceList options, float widest) {}

    static final int INSET = 6;
    private record Panel(Rect anchor, float wantedWidth, float wantedHeight, float minContentHeight,
            Consumer<Rect> content) {}

    private final ScrollState scroll = new ScrollState();
    private @Nullable Object active, closing, owner;
    private boolean initialFocus;
    private @Nullable Panel panel;
    private @Nullable Rect pointerAnchor;
    private @Nullable Rect panelBounds;
    private @Nullable MenuLabels menuLabels;
    private @Nullable Choice choice, pendingChoice;
    private List<Cmd> lastPaint = List.of();

    void begin() {
        this.panel = null;
        this.choice = this.pendingChoice;
        this.pendingChoice = null;
    }

    boolean open(Object key) { return key.equals(this.active); }

    void open(Object key, Interaction input) {
        this.active = key;
        this.closing = null;
        this.lastPaint = List.of();
        this.owner = input.layer();
        this.initialFocus = true;
        this.pointerAnchor = null;
        this.panelBounds = null;
        this.menuLabels = null;
        this.scroll.offset(0);
    }

    void openContext(Object key, Interaction input, Input press) {
        this.open(key, input);
        this.pointerAnchor = new Rect(press.mouseX, press.mouseY, 0, 0);
        press.secondaryPressed = false;
    }

    @Nullable Input contextPress(Rect target, Interaction input) {
        var popupCoversOwner = this.active != null && this.active.equals(input.inputLayer())
                && Objects.equals(this.owner, input.layer());
        return input.contextPress(target, popupCoversOwner ? this.panelBounds : null);
    }

    int take(Object key, ChoiceList options, Interaction input) {
        if (this.choice == null || !this.choice.key().equals(key)) return -1;
        var index = this.choice.options() == options ? this.choice.index() : -1;
        this.choice = null;
        if (index >= 0) input.markChanged();
        return index;
    }

    void choose(ChoiceList options, int index, Interaction input) {
        this.pendingChoice = new Choice(Objects.requireNonNull(this.active), options, index);
        this.close(input);
    }

    ScrollState scroll() { return this.scroll; }

    float menuLabelWidth(ChoiceList options, Controls controls) {
        if (this.menuLabels == null || this.menuLabels.options() != options) {
            this.menuLabels = new MenuLabels(options, controls.widestMenuLabel(options));
        }
        return this.menuLabels.widest();
    }

    boolean takeInitialFocus(Interaction input) {
        if (!this.initialFocus || input.blocked()) return false;
        this.initialFocus = false;
        return true;
    }

    void declare(Object key, Rect anchor, float width, float height, float minContentHeight, Consumer<Rect> content) {
        if (key.equals(this.active) && anchor.w() > 0 && anchor.h() > 0) {
            this.panel = new Panel(this.pointerAnchor == null ? anchor : this.pointerAnchor,
                    width, height, minContentHeight, content);
        }
    }

    @Nullable Object finish(@Nullable Object front, Layout layout, Painter painter, Interaction input, Animations motion) {
        if (!Objects.equals(this.owner, front)) {
            if (this.active != null) this.close(input);
            this.closing = null;
            this.lastPaint = List.of();
            return null;
        }
        var active = this.active;
        var panel = this.panel;
        if (active != null) {
            if (panel == null) {
                this.close(input);
            } else {
                var bounds = this.place(layout, panel);
                this.panelBounds = bounds;
                input.inLayer(active, () -> {
                    var event = input.input();
                    if (bounds.w() < 48 || bounds.h() < 2 * INSET + panel.minContentHeight()
                            || event.key == Input.Key.ESCAPE
                            || event.pointerPressed() && !bounds.contains(event.mouseX, event.mouseY)) {
                        this.close(input);
                    } else {
                        this.paint(active, panel, bounds, layout, painter, input, motion);
                    }
                });
            }
        }
        if (this.closing != null) {
            var opacity = motion.fade(new Fade(this.closing), false, Motion.FEEDBACK);
            if (opacity > 0 && !this.lastPaint.isEmpty()) painter.paint(this.lastPaint, opacity);
            else {
                this.closing = null;
                this.lastPaint = List.of();
            }
        }
        return this.active;
    }

    private void close(Interaction input) {
        this.closing = this.active;
        this.active = null;
        this.panelBounds = null;
        this.pointerAnchor = null;
        this.menuLabels = null;
        input.markChanged();
    }

    private void paint(Object active, Panel panel, Rect bounds, Layout layout, Painter painter, Interaction input, Animations motion) {
        var opacity = motion.fade(new Fade(active), true, Motion.FEEDBACK);
        var commands = painter.capture(() -> {
            var theme = painter.theme();
            painter.outline(bounds, 8, theme.surface(), theme.border(), 1);
            var inner = bounds.inset(INSET);
            painter.clip(inner, () -> input.clip(inner, () -> layout.overlay(inner, 4,
                    () -> panel.content().accept(inner))));
        });
        if (this.closing == null) {
            this.lastPaint = commands;
            painter.paint(commands, opacity);
        }
    }

    private Rect place(Layout layout, Panel panel) {
        var anchor = panel.anchor();
        var width = Math.clamp(panel.wantedWidth(), 0, Math.max(0, layout.width() - 16));
        var below = layout.height() - anchor.y() - anchor.h() - 12;
        var above = anchor.y() - 12;
        var placeBelow = below >= panel.wantedHeight() || below >= above;
        var height = Math.clamp(panel.wantedHeight(), 0, Math.max(0, placeBelow ? below : above));
        var x = Math.clamp(anchor.x(), 8, Math.max(8, layout.width() - 8 - width));
        var y = placeBelow ? anchor.y() + anchor.h() + 4 : anchor.y() - height - 4;
        return new Rect(x, y, width, height);
    }
}
