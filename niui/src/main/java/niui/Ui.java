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
    /// One entry in a description list.
    /// @param label name of the property
    /// @param value display value
    public record Detail(String label, String value) {}

    /// Events from a single-line text field.
    /// @param changed whether the text changed
    /// @param submitted whether the focused field received a non-repeated Enter press
    public record TextEdit(boolean changed, boolean submitted) {}

    /// Positions of the two slider thumbs.
    /// @param low lower fraction
    /// @param high upper fraction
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

    /// Creates a builder to reuse across frames.
    /// @param fonts host text measurement and caret mapping service
    public Ui(Fonts fonts) {
        this.painter = new Painter(fonts);
        this.controls = new Controls(this.layout, this.interaction, this.painter, this.animations);
        this.indicators = new Indicators(this.layout, this.painter);
    }

    /// Builds a frame, repeating layout when widget state changes.
    /// @param app application describing the interface
    /// @param input events and held state for this frame
    /// @param width content width in logical pixels
    /// @param height content height in logical pixels
    /// @return whether the frame stabilized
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
    /// @param reduced whether the host requests reduced motion
    public void reducedMotion(boolean reduced) { this.reducedMotion = reduced; }

    /// {@return whether pending builds, input or animations require another frame}
    public boolean needsFrame() {
        return this.pendingBuild || !this.pendingInputs.isEmpty() || this.animations.needsFrame();
    }

    /// {@return the next monotonic wake-up time in nanoseconds, or `Long.MAX_VALUE` when idle}
    public long nextWakeNanos() { return this.animations.nextWake(); }

    /// Transitions a value within the current widget key scope.
    /// @param key stable animation identity within this scope
    /// @param target desired value
    /// @param motion duration and easing curve
    /// @return the interpolated value for this frame
    public double animate(Object key, double target, Motion motion) {
        return this.animations.animate(this.interaction.scopedKey(key), target, Objects.requireNonNull(motion));
    }

    /// Moves a value toward a target, preserving its velocity when the target changes.
    /// @param key stable animation identity within this scope
    /// @param target desired value
    /// @param spring frequency and damping
    /// @return the interpolated value for this frame
    public double spring(Object key, double target, Spring spring) {
        return this.animations.spring(this.interaction.scopedKey(key), target, Objects.requireNonNull(spring));
    }

    /// The builder reuses this list on each layout pass. Copy it with `List.copyOf(ui.commands())`
    /// to keep a snapshot across frames.
    /// @return drawing commands for the current frame in paint order
    public List<Cmd> commands() { return this.painter.commands(); }

    /// Updates the statistics available to widgets.
    /// @param stats measurements supplied by the host
    public void stats(Stats stats) { this.stats = stats; }

    /// {@return the last host measurements, initially [Stats#NONE]}
    public Stats stats() { return this.stats; }

    /// {@return whether the host should tint repainted regions}
    public boolean highlightRepaints() { return this.highlightRepaints; }

    /// Tints redrawn areas for inspection.
    /// @param enabled whether to show the diagnostic tint
    public void highlightRepaints(boolean enabled) { this.highlightRepaints = enabled; }

    /// {@return the current widget palette}
    public Theme theme() { return this.painter.theme(); }

    /// Changes the palette for subsequent drawing.
    /// @param theme colors to use
    public void theme(Theme theme) { this.painter.theme(theme); }

    /// {@return the content width in logical pixels}
    public float width() { return this.layout.width(); }

    /// {@return the content height in logical pixels}
    public float height() { return this.layout.height(); }

    /// {@return the width available in the current layout in logical pixels}
    public float availableWidth() { return this.layout.availableWidth(); }

    /// Builds a reusable component in the current layout.
    /// @param <R> component result type
    /// @param widget component to build
    /// @return the result of [Widget#show]
    public <R> R add(Widget<R> widget) { return this.interaction.group(() -> widget.show(this)); }

    /// Gives a subtree its own widget ID sequence. Sibling keys must be distinct and stable across frames.
    /// @param key stable identity of this subtree
    /// @param body children in the new scope
    public void key(Object key, Runnable body) { this.interaction.key(key, body); }

    void group(Runnable body) { this.interaction.group(body); }

    /// A card of the given width. Top-level cards are centered horizontally and stack vertically.
    /// @param width requested card width in logical pixels
    /// @param body card contents
    public void card(float width, Runnable body) {
        this.painter.card(() -> this.layout.card(width, body));
    }

    /// Places children side by side.
    /// @param gap horizontal spacing in logical pixels
    /// @param body children in display order
    public void row(float gap, Runnable body) { this.layout.row(gap, body); }

    /// Stacks children in a column that reserves the given width in its parent.
    /// @param width reserved width in logical pixels
    /// @param gap vertical spacing in logical pixels
    /// @param body children in display order
    public void column(float width, float gap, Runnable body) { this.layout.column(width, gap, body); }

    /// Adds a spacer along the current layout axis.
    /// @param size spacer length in logical pixels
    public void space(float size) { this.layout.space(size); }

    /// Declares a modal card above the current layer. Escape or a click outside dismisses the frontmost dialog.
    /// @param state visibility retained across frames
    /// @param title dialog heading
    /// @param content controls to build while open
    public void dialog(DialogState state, String title, Runnable content) {
        this.overlays.dialog(this.interaction, state, title, content);
    }

    /// Shows a scrollable column of the given height.
    /// @param state scroll position retained across frames
    /// @param height viewport height in logical pixels
    /// @param content scrollable contents
    public void scroll(ScrollState state, float height, Runnable content) {
        ScrollArea.show(this.layout, this.painter, this.interaction, state, height, content);
    }

    /// Shows only the visible rows of a fixed-height list. Keys identify rows across builds.
    /// @param state scroll position retained across frames
    /// @param height viewport height in logical pixels
    /// @param rowHeight fixed row height in logical pixels
    /// @param count total row count
    /// @param rowKey maps a zero-based row index to a stable, unique key
    /// @param row builds a visible row by zero-based index
    public void virtualList(ScrollState state, float height, float rowHeight, int count,
            IntFunction<?> rowKey, IntConsumer row) {
        ScrollArea.virtualList(this.layout, this.painter, this.interaction, state, height, rowHeight, count, rowKey, row);
    }

    /// Draws a horizontal rule across the available width.
    public void separator() {
        this.painter.fill(this.layout.place(this.availableWidth(), 1), 0, this.theme().border());
    }

    /// Draws a label between two horizontal rules.
    /// @param label text to center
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

    /// Shows a large, bold title.
    /// @param s text to display
    public void title(String s) { this.text(s, 32, true, this.theme().text(), false); }

    /// Shows a bold section heading.
    /// @param s text to display
    public void heading(String s) { this.text(s, 22, true, this.theme().text(), false); }

    /// Shows a compact bold label.
    /// @param s text to display
    public void caption(String s) { this.text(s, 13, true, this.theme().text(), false); }

    /// Shows a line of secondary text.
    /// @param s text to display
    public void text(String s) { this.text(s, 13, false, this.theme().muted(), false); }

    /// Text whose content follows the next repaint, such as frame statistics.
    /// Moving it or changing its style requests a repaint.
    /// @param s text to display
    public void liveText(String s) { this.text(s, 12, false, this.theme().muted(), true); }

    /// Shows an enabled button.
    /// @param label button text
    /// @param variant visual treatment
    /// @return whether the user activated the button
    public boolean button(String label, ButtonVariant variant) {
        return this.button(label, variant, true);
    }

    /// Shows a button with explicit availability.
    /// @param label button text
    /// @param variant visual treatment
    /// @param enabled whether the button accepts input
    /// @return whether the user activated the button
    public boolean button(String label, ButtonVariant variant, boolean enabled) {
        return this.controls.button(label, variant, enabled);
    }

    /// Disables the button when no clipboard is available.
    /// @param label button text
    /// @param text plain text to copy
    /// @return whether activation successfully copied the text
    public boolean copyButton(String label, String text) {
        var clipboard = this.interaction.input().clipboard;
        return this.button(label, ButtonVariant.OUTLINE, clipboard != null) && clipboard.writeText(text);
    }

    /// Toggles the selection on each activation.
    /// @param label display label
    /// @param selected current selection state
    /// @return the updated selection state
    public boolean toggleButton(String label, boolean selected) {
        return this.controls.option(label, selected, 0, 0.5f) != selected;
    }

    /// Shows a full-width navigation option.
    /// @param label display label
    /// @param selected current selection state
    /// @return whether the user activated this item
    public boolean navItem(String label, boolean selected) { return this.controls.navItem(label, selected); }

    /// Shows a checkbox beside its label.
    /// @param label display label
    /// @param value current checked state
    /// @return the updated checked state
    public boolean checkbox(String label, boolean value) { return this.controls.checkbox(label, value); }

    /// Shows one option in an application-managed group.
    /// @param label display label
    /// @param selected current selection state
    /// @return whether this option was already selected or just activated
    public boolean radio(String label, boolean selected) { return this.controls.radio(label, selected); }

    /// Shows an on/off switch.
    /// @param label display label
    /// @param value current switch state
    /// @return the updated switch state
    public boolean toggleSwitch(String label, boolean value) { return this.controls.toggleSwitch(label, value); }

    /// A draggable value between 0 and 1. Arrow keys adjust it by one percentage point.
    /// @param value current fraction
    /// @return the adjusted fraction
    public double slider(double value) {
        return this.interaction.value(value, this.controls.slider(value));
    }

    /// A two-thumb slider whose values remain ordered between 0 and 1.
    /// @param range current thumb positions
    /// @return the adjusted range
    public Range rangeSlider(Range range) {
        return this.interaction.group(() ->
                this.interaction.value(range, this.controls.rangeSlider(range)));
    }

    /// A read-only bar as wide as its column, filled to `fraction`.
    /// @param fraction completion fraction from 0 to 1
    public void progress(double fraction) { this.controls.progress(fraction); }

    /// A read-only label with a tinted background.
    /// @param text badge label
    /// @param tone status indicated by the color
    public void badge(String text, Tone tone) { this.indicators.badge(text, tone); }

    /// Shows a brief status notification. Call it in response to an action.
    /// @param message notification text
    /// @param tone status indicated by the color
    public void toast(String message, Tone tone) { this.toasts.show(message, tone, this.animations); }

    /// Shows a message in the current layout.
    /// @param message alert text
    /// @param tone severity indicated by the color
    public void alert(String message, Tone tone) { this.indicators.alert(message, tone); }

    /// Displays a keyboard shortcut as a keycap.
    /// @param shortcut shortcut label
    public void kbd(String shortcut) { this.indicators.key(shortcut); }

    /// Shows a rotating indicator for work of unknown duration.
    public void spinner() { this.indicators.ring(this.animations.phase(0.9), true); }

    /// Shows completion as a circular arc.
    /// @param fraction completion fraction from 0 to 1
    public void progressRing(double fraction) { this.indicators.ring(Controls.fraction(fraction), false); }

    /// Shows a moving bar for work of unknown duration.
    public void indeterminateProgress() { this.indicators.indeterminateProgress(this.animations.phase(1.2)); }

    /// Animates a progress bar using [Motion#QUICK].
    /// @param key stable animation identity
    /// @param fraction completion fraction from 0 to 1
    public void animatedProgress(Object key, double fraction) {
        this.progress(this.animate(key, Controls.fraction(fraction), Motion.QUICK));
    }

    /// Shows mutually exclusive buttons.
    /// @param selected current zero-based index
    /// @param labels labels in display order
    /// @return the selected index, or `-1` for an empty group
    public int segmented(int selected, String... labels) {
        var options = List.of(labels);
        return this.interaction.group(options, () ->
                this.interaction.value(selected, Selections.options(this, this.controls, selected, options)));
    }

    /// Shows an underlined tab strip. The application supplies the tab content.
    /// @param selected current zero-based index
    /// @param labels labels in display order
    /// @return the selected index, or `-1` for an empty group
    public int tabs(int selected, String... labels) {
        var options = List.of(labels);
        return this.interaction.group(options, () -> this.interaction.value(selected, this.controls.tabs(selected, options)));
    }

    /// Displays page numbers starting at one.
    /// @param selected current zero-based page index
    /// @param pages total page count
    /// @return the updated zero-based page index, or zero for at most one page
    public int pagination(int selected, int pages) {
        return this.interaction.group(() ->
                this.interaction.value(selected, Selections.pagination(this, this.controls, selected, pages)));
    }

    /// Shows a path with clickable ancestors.
    /// @param path labels from the root to the current location
    /// @return the activated ancestor index starting at zero, or `-1` if none
    public int breadcrumb(String... path) {
        var options = List.of(path);
        return this.interaction.group(options, () -> Selections.breadcrumb(this, options));
    }

    /// Opens an anchored list of choices.
    /// @param state selection retained across frames
    /// @param placeholder text shown without a selection
    /// @param options choices in original order
    /// @return whether the selected index changed
    public boolean select(SelectState state, String placeholder, ChoiceList options) {
        return PopupChoices.select(this, this.controls, this.interaction, this.animations, this.popups,
                state, placeholder, options, false);
    }

    /// Opens an anchored list with a text filter.
    /// @param state selection retained across frames
    /// @param placeholder text shown without a selection
    /// @param options choices in original order
    /// @return whether the selected index changed
    public boolean comboBox(SelectState state, String placeholder, ChoiceList options) {
        return PopupChoices.select(this, this.controls, this.interaction, this.animations, this.popups,
                state, placeholder, options, true);
    }

    /// Opens an action menu.
    /// @param key stable identity for the menu
    /// @param label trigger text
    /// @param items actions in display order
    /// @return the activated zero-based index, or `-1` if none
    public int menu(Object key, String label, ChoiceList items) {
        return PopupChoices.menu(this, this.controls, this.interaction, this.animations, this.popups,
                key, label, items);
    }

    /// A single-line input. Focus and pointer capture follow its editing state.
    /// @param state text and caret retained across frames
    /// @param placeholder text shown when empty
    /// @return change and submission events for this field
    public TextEdit textInput(TextFieldState state, String placeholder) {
        return this.interaction.key(state, () ->
                TextField.show(this.layout, this.painter, this.interaction, state, placeholder));
    }

    /// A labelled integer stepper with inclusive bounds.
    /// @param value current number
    /// @param minimum lower bound
    /// @param maximum upper bound
    /// @param step positive increment or decrement
    /// @return the adjusted value within the bounds
    public int numberInput(int value, int minimum, int maximum, int step) {
        return this.interaction.value(value, Selections.numberInput(this, value, minimum, maximum, step));
    }

    /// Shows a heading that toggles a group.
    /// @param title heading text
    /// @param open current expansion state
    /// @param contents controls to build while expanded
    /// @return the updated expansion state
    public boolean collapsible(String title, boolean open, Runnable contents) {
        return Selections.disclosure(this, title, open, contents);
    }

    /// Allows at most one section to be open.
    /// @param selected open section index, or `-1` for none
    /// @param titles section labels
    /// @param content builds the open section by zero-based index
    /// @return the updated section index, or `-1` when all sections are closed
    public int accordion(int selected, String[] titles, IntConsumer content) {
        var options = List.of(titles);
        return this.interaction.group(options, () ->
                this.interaction.value(selected, Selections.accordion(this, selected, options, content)));
    }

    /// Selects a cell date in the given month. The app owns the month and selected date.
    /// @param month month to display
    /// @param selected current date selection, or `null`
    /// @return the chosen date, or the previous selection if unchanged
    public LocalDate calendar(YearMonth month, LocalDate selected) {
        return this.interaction.group(() -> Selections.calendar(this, this.controls, month, selected));
    }

    /// Shows an inline calendar that can be opened and closed.
    /// @param state selection and displayed month retained across frames
    /// @return whether the selected date changed
    public boolean datePicker(DatePickerState state) { return Selections.datePicker(this, state); }

    /// Steps the time forward or backward across midnight.
    /// @param time current time
    /// @param stepMinutes minutes per step, from 1 through 1439
    /// @return the adjusted time of day
    public LocalTime timeInput(LocalTime time, int stepMinutes) {
        return Selections.timeInput(this, time, stepMinutes);
    }

    /// Shows a selectable list. Keys identify rows across builds. The app owns the selected index.
    /// @param selected selected zero-based row index, or `-1` for none
    /// @param rows row labels in display order
    /// @param rowKey maps a zero-based row index to a stable, unique key
    /// @return the updated selected zero-based row index, or `-1` for none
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
    /// @param label row label
    /// @param expanded current expansion state
    /// @param children child rows to build when expanded
    /// @return the updated expansion state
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
    /// @param columns column headings
    /// @param rows cell text grouped by row
    /// @param selected selected zero-based row index, or `-1` for none
    /// @param rowKey maps a zero-based row index to a stable, unique key
    /// @return the updated selected zero-based row index, or `-1` for none
    public int table(String[] columns, List<List<String>> rows, int selected, IntFunction<?> rowKey) {
        return this.interaction.group(() -> {
            var next = new int[] {selected};
            this.column(this.availableWidth(), 0, () ->
                    next[0] = DataViews.table(this, this.layout, this.painter, this.interaction, columns, rows, selected, rowKey));
            return this.interaction.value(selected, next[0]);
        });
    }

    /// Groups a control with its label and optional feedback.
    /// @param label caption above the control
    /// @param hint feedback below it, or an empty string to omit it
    /// @param invalid whether to show the feedback as an error
    /// @param content control to build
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

    /// Describes an empty view.
    /// @param title heading
    /// @param description explanation below the heading
    public void empty(String title, String description) {
        this.heading(title);
        this.text(description);
    }

    /// Displays a sequence of property names and values.
    /// @param details entries in display order
    public void descriptionList(List<Detail> details) { DataViews.details(this, details); }
}
