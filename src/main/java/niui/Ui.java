package niui;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/// The immediate-mode builder. [App#ui] calls its widget methods. Widgets lay out as they go and
/// return their result where they are written: `if (ui.button("OK", ButtonVariant.PRIMARY)) ...`.
///
/// The host builds a frame with [#build] and draws [#commands()].
public final class Ui {
    public record Detail(String label, String value) {}

    public record TextEdit(boolean changed, boolean submitted) {}

    public record Range(double low, double high) {}

    private record PendingInput(Input event, Object layer, Interaction.InputTarget target) {}

    private static final int MAX_PASSES = 4;
    private static final int MAX_PENDING_INPUTS = 32;

    private final Layout layout = new Layout();
    private final Animations animations = new Animations();
    private boolean reducedMotion;
    private boolean pendingBuild;
    private final Interaction interaction = new Interaction();
    private final Input preparationInput = new Input();
    private final ArrayDeque<PendingInput> pendingInputs = new ArrayDeque<>();
    private final Overlays overlays = new Overlays();
    private final Popups popups = new Popups();
    private final Toasts toasts = new Toasts();
    private final Painter painter;
    private final Controls controls;
    private final Indicators indicators;
    private Stats stats = Stats.NONE;
    private boolean highlightRepaints;

    public Ui(Fonts fonts) {
        this.painter = new Painter(fonts);
        this.controls = new Controls(this.layout, this.interaction, this.painter, this.animations);
        this.indicators = new Indicators(this.layout, this.painter);
    }

    /// Builds a frame, rebuilding if a widget changed state. Returns whether it stabilized.
    public boolean build(App app, Input input, float width, float height) {
        return this.buildAt(app, input, width, height, System.nanoTime());
    }

    boolean buildAt(App app, Input input, float width, float height, long time) {
        this.animations.frame(time, this.reducedMotion);
        this.interaction.beginFrame();
        try {
            this.pendingBuild = !this.buildFrame(app, input, width, height);
            return !this.pendingBuild;
        } finally {
            this.animations.endFrame();
        }
    }

    private boolean buildFrame(App app, Input input, float width, float height) {
        var pending = this.takePendingInput(input);
        var event = pending == null ? input : pending.event();
        if (!event.hasEdges()) return this.buildPasses(app, input, width, height);

        var target = this.interaction.inputTarget(event);
        var retrying = pending != null && pending.target() != null;
        this.preparationInput.prepareFrom(event);
        var ready = this.buildPasses(app, this.preparationInput, width, height);
        // A new press has no captured target to verify on a later frame.
        if (!ready && event.pressed || !Objects.equals(target.layer(), this.interaction.inputLayer())
                || (retrying || !ready) && !target.equals(this.interaction.inputTarget(event))) {
            if (event.pressed || event.released) this.interaction.cancelCapture();
            event.consumeEdges();
            return ready && event.samePointer(input);
        }
        if (!ready) {
            this.pendingInputs.addFirst(new PendingInput(pending == null ? event.snapshot() : event,
                    target.layer(), target));
            input.consumeEdges();
            return false;
        }

        var settled = this.buildPasses(app, event, width, height);
        // A waiting pointer event keeps its original coordinates. Refresh hover at the live pointer.
        return settled && event.samePointer(input);
    }

    private PendingInput takePendingInput(Input input) {
        if (!this.pendingInputs.isEmpty() && input.hasEdges()) {
            if (this.pendingInputs.size() == MAX_PENDING_INPUTS) {
                // A stalled build must not accumulate input indefinitely or replay half a gesture.
                this.pendingInputs.clear();
                this.interaction.cancelCapture();
            } else if (input.pressed) {
                this.interaction.cancelCapture();
            } else {
                this.pendingInputs.addLast(new PendingInput(input.snapshot(), this.interaction.inputLayer(), null));
            }
            input.consumeEdges();
        }
        while (!this.pendingInputs.isEmpty()) {
            var next = this.pendingInputs.removeFirst();
            if (Objects.equals(next.layer(), this.interaction.inputLayer())
                    && (next.target() == null || next.target().equals(this.interaction.inputTarget(next.event())))) {
                return next;
            }
        }
        return null;
    }

    private boolean buildPasses(App app, Input input, float width, float height) {
        for (var pass = 0; pass < MAX_PASSES; pass++) {
            this.beginPass(input, width, height);
            this.overlays.begin();
            this.popups.begin();
            app.ui(this);
            var changed = this.overlays.finish(this, this.layout, this.painter, this.interaction,
                    this.popups, this.animations);
            this.toasts.paint(this.painter, this.layout, this.animations);
            input.consumeEdges();
            if (!changed) return true;
        }
        return false;
    }

    private void beginPass(Input input, float width, float height) {
        this.animations.begin();
        this.layout.begin(width, height);
        this.painter.begin();
        this.interaction.begin(input, new Layout.Rect(0, 0, width, height));
    }

    /// Uses the host's motion preference for the next frame.
    public void reducedMotion(boolean reduced) { this.reducedMotion = reduced; }

    /// Whether the host should schedule another frame for pending builds, input or animations.
    public boolean needsFrame() {
        return this.pendingBuild || !this.pendingInputs.isEmpty() || this.animations.needsFrame();
    }

    /// Monotonic time for a pending UI wake-up, or Long.MAX_VALUE when idle.
    public long nextWakeNanos() { return this.animations.nextWake(); }

    /// Transitions a value within the current widget key scope.
    public double animate(Object key, double target, Motion motion) {
        return this.animations.animate(this.interaction.scopedKey(key), target, Objects.requireNonNull(motion));
    }

    /// Moves a value toward a target, preserving its velocity when the target changes.
    public double spring(Object key, double target, Spring spring) {
        return this.animations.spring(this.interaction.scopedKey(key), target, Objects.requireNonNull(spring));
    }

    public List<Cmd> commands() { return this.painter.commands(); }

    public void stats(Stats stats) { this.stats = stats; }

    public Stats stats() { return this.stats; }

    public boolean highlightRepaints() { return this.highlightRepaints; }

    /// Tints redrawn areas for inspection.
    public void highlightRepaints(boolean enabled) { this.highlightRepaints = enabled; }

    public Theme theme() { return this.painter.theme(); }

    public void theme(Theme theme) { this.painter.theme(theme); }

    public float width() { return this.layout.width(); }

    public float height() { return this.layout.height(); }

    public float availableWidth() { return this.layout.availableWidth(); }

    /// Shows a component built from the public UI operations and returns its result.
    public <R> R add(Widget<R> widget) { return this.interaction.group(() -> widget.show(this)); }

    /// Gives a subtree its own widget ID sequence. Sibling keys must be distinct and stable across frames.
    public void key(Object key, Runnable body) { this.interaction.key(key, body); }

    void group(Runnable body) { this.interaction.group(body); }

    /// A card of the given width. Top-level cards are centered horizontally and stack vertically.
    public void card(float width, Runnable body) {
        this.painter.card(() -> this.layout.card(width, body));
    }

    /// Places children side by side.
    public void row(float gap, Runnable body) { this.layout.row(gap, body); }

    /// Stacks children in a column that reserves the given width in its parent.
    public void column(float width, float gap, Runnable body) { this.layout.column(width, gap, body); }

    /// Adds a spacer along the current layout axis.
    public void space(float size) { this.layout.space(size); }

    /// Declares a modal card above the current layer. Escape or a click outside dismisses the frontmost dialog.
    public void dialog(DialogState state, String title, Runnable content) {
        this.overlays.dialog(this.interaction, state, title, content);
    }

    /// Shows a scrollable column of the given height.
    public void scroll(ScrollState state, float height, Runnable content) {
        ScrollArea.show(this.layout, this.painter, this.interaction, state, height, content);
    }

    /// Shows only the visible rows of a fixed-height list. Keys identify rows across builds.
    public void virtualList(ScrollState state, float height, float rowHeight, int count,
            IntFunction<?> rowKey, IntConsumer row) {
        ScrollArea.virtualList(this.layout, this.painter, this.interaction, state, height, rowHeight, count, rowKey, row);
    }

    public void separator() {
        this.painter.fill(this.layout.place(this.availableWidth(), 1), 0, this.theme().border());
    }

    public void labeledSeparator(String label) {
        var width = Math.max(0, this.availableWidth() - this.painter.measure(label, 13, false).width() - 20) / 2;
        this.row(10, () -> {
            this.separatorLine(width);
            this.text(label);
            this.separatorLine(width);
        });
    }

    private void separatorLine(float width) {
        var bounds = this.layout.place(width, 16);
        this.painter.fill(new Layout.Rect(bounds.x(), bounds.y() + 8, bounds.w(), 1), 0, this.theme().border());
    }

    private void text(String s, float size, boolean bold, int color, boolean live) {
        var metrics = this.painter.measure(s, size, bold);
        var bounds = this.layout.place(metrics.width(), metrics.height());
        this.painter.text(bounds, s, size, bold, color, metrics.ascent(), live);
    }

    public void title(String s) { this.text(s, 32, true, this.theme().text(), false); }

    public void heading(String s) { this.text(s, 22, true, this.theme().text(), false); }

    public void caption(String s) { this.text(s, 13, true, this.theme().text(), false); }

    public void text(String s) { this.text(s, 13, false, this.theme().muted(), false); }

    /// Text whose content follows the next repaint, such as frame statistics.
    /// Moving it or changing its style requests a repaint.
    public void liveText(String s) { this.text(s, 12, false, this.theme().muted(), true); }

    public boolean button(String label, ButtonVariant variant) {
        return this.button(label, variant, true);
    }

    public boolean button(String label, ButtonVariant variant, boolean enabled) {
        return this.controls.button(label, variant, enabled);
    }

    /// Copies text when the button is activated. Returns true if the host accepted it.
    public boolean copyButton(String label, String text) {
        var clipboard = this.interaction.input().clipboard;
        return this.button(label, ButtonVariant.OUTLINE, clipboard != null) && clipboard.writeText(text);
    }

    public boolean toggleButton(String label, boolean selected) {
        return this.controls.option(label, selected, 0, 0.5f) != selected;
    }

    /// A full-width option for navigation. Returns true when activated.
    public boolean navItem(String label, boolean selected) { return this.controls.navItem(label, selected); }

    /// Returns the new value.
    public boolean checkbox(String label, boolean value) { return this.controls.checkbox(label, value); }

    /// Returns true when the option is selected. The app owns the value shared by a group.
    public boolean radio(String label, boolean selected) { return this.controls.radio(label, selected); }

    /// Returns the new on/off value.
    public boolean toggleSwitch(String label, boolean value) { return this.controls.toggleSwitch(label, value); }

    /// A draggable value between 0 and 1. Arrow keys adjust it by one percentage point.
    public double slider(double value) {
        return this.interaction.value(value, this.controls.slider(value));
    }

    /// A two-thumb slider whose values remain ordered between 0 and 1.
    public Range rangeSlider(Range range) {
        return this.interaction.group(() ->
                this.interaction.value(range, this.controls.rangeSlider(range)));
    }

    /// A read-only bar as wide as its column, filled to `fraction`.
    public void progress(double fraction) { this.controls.progress(fraction); }

    /// A read-only label with a tinted background.
    public void badge(String text, Tone tone) { this.indicators.badge(text, tone); }

    /// Shows a brief status notification. Call it in response to an action.
    public void toast(String message, Tone tone) { this.toasts.show(message, tone, this.animations); }

    public void alert(String message, Tone tone) { this.indicators.alert(message, tone); }

    public void kbd(String shortcut) { this.indicators.key(shortcut); }

    public void spinner() { this.indicators.ring(this.animations.phase(0.9), true); }

    public void progressRing(double fraction) { this.indicators.ring(Controls.fraction(fraction), false); }

    public void indeterminateProgress() { this.indicators.indeterminateProgress(this.animations.phase(1.2)); }

    public void animatedProgress(Object key, double fraction) {
        this.progress(this.animate(key, Controls.fraction(fraction), Motion.QUICK));
    }

    /// An exclusive group of buttons. Returns the selected zero-based index.
    public int segmented(int selected, String... labels) {
        var options = List.of(labels);
        return this.interaction.group(options, () ->
                this.interaction.value(selected, Selections.options(this, this.controls, selected, options)));
    }

    /// An underlined tab strip. The app supplies the content for the returned tab.
    public int tabs(int selected, String... labels) {
        var options = List.of(labels);
        return this.interaction.group(options, () -> this.interaction.value(selected, this.controls.tabs(selected, options)));
    }

    public int pagination(int selected, int pages) {
        return this.interaction.group(() ->
                this.interaction.value(selected, Selections.pagination(this, this.controls, selected, pages)));
    }

    public int breadcrumb(String... path) {
        var options = List.of(path);
        return this.interaction.group(options, () -> Selections.breadcrumb(this, options));
    }

    /// Opens an anchored list of options. Returns true when the selection changes.
    public boolean select(SelectState state, String placeholder, ChoiceList options) {
        return PopupChoices.select(this, this.controls, this.interaction, this.animations, this.popups,
                state, placeholder, options, false);
    }

    /// Opens an anchored list with a text filter. Returns true when the selection changes.
    public boolean comboBox(SelectState state, String placeholder, ChoiceList options) {
        return PopupChoices.select(this, this.controls, this.interaction, this.animations, this.popups,
                state, placeholder, options, true);
    }

    /// Opens a menu of actions. Returns the activated index, or -1.
    public int menu(Object key, String label, ChoiceList items) {
        return PopupChoices.menu(this, this.controls, this.interaction, this.animations, this.popups,
                key, label, items);
    }

    /// A single-line input. Focus and pointer capture follow its editing state.
    public TextEdit textInput(TextFieldState state, String placeholder) {
        return this.interaction.key(state, () ->
                TextField.show(this.layout, this.painter, this.interaction, state, placeholder));
    }

    /// A labelled integer stepper with inclusive bounds.
    public int numberInput(int value, int minimum, int maximum, int step) {
        return this.interaction.value(value, Selections.numberInput(this, value, minimum, maximum, step));
    }

    /// Shows or hides a group and returns its new expanded state.
    public boolean collapsible(String title, boolean open, Runnable contents) {
        return Selections.disclosure(this, title, open, contents);
    }

    /// Returns the selected section. Use -1 to close every section.
    public int accordion(int selected, String[] titles, IntConsumer content) {
        var options = List.of(titles);
        return this.interaction.group(options, () ->
                this.interaction.value(selected, Selections.accordion(this, selected, options, content)));
    }

    /// Selects a cell date in the given month. The app owns the month and selected date.
    public LocalDate calendar(YearMonth month, LocalDate selected) {
        return this.interaction.group(() -> Selections.calendar(this, this.controls, month, selected));
    }

    public boolean datePicker(DatePickerState state) { return Selections.datePicker(this, state); }

    public LocalTime timeInput(LocalTime time, int stepMinutes) {
        return Selections.timeInput(this, time, stepMinutes);
    }

    /// Shows a selectable list. Keys identify rows across builds. The app owns the selected index.
    public int list(int selected, List<String> rows, IntFunction<?> rowKey) {
        return this.interaction.group(() -> {
            var next = selected >= 0 && selected < rows.size() ? selected : -1;
            for (var i = 0; i < rows.size(); i++) {
                var index = i;
                if (this.interaction.key(rowKey.apply(i), () -> this.navItem(rows.get(index), index == selected))) {
                    next = index;
                }
            }
            return this.interaction.value(selected, next);
        });
    }

    /// Shows an expandable tree row and indents its children.
    public boolean treeItem(String label, boolean expanded, Runnable children) {
        var next = this.navItem((expanded ? "▾  " : "▸  ") + label, expanded) != expanded;
        this.group(() -> {
            if (next) this.row(0, () -> {
                this.space(18);
                this.column(this.availableWidth(), 4, children);
            });
        });
        return next;
    }

    /// A compact table with selectable keyed rows and equal-width columns.
    public int table(String[] columns, List<List<String>> rows, int selected, IntFunction<?> rowKey) {
        return this.interaction.group(() -> {
            var next = new int[] {selected};
            this.column(this.availableWidth(), 0, () ->
                    next[0] = DataViews.table(this, this.layout, this.painter, this.interaction, columns, rows, selected, rowKey));
            return this.interaction.value(selected, next[0]);
        });
    }

    public void field(String label, String hint, boolean invalid, Runnable content) {
        this.group(() -> {
            this.caption(label);
            content.run();
            if (!hint.isEmpty()) {
                if (invalid) this.alert(hint, Tone.DANGER);
                else this.text(hint);
            }
        });
    }

    public void empty(String title, String description) {
        this.heading(title);
        this.text(description);
    }

    public void descriptionList(List<Detail> details) { DataViews.details(this, details); }
}
