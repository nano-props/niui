package niui;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import niui.icons.Icon;
import niui.icons.Icons;
import org.jspecify.annotations.Nullable;

/// The immediate-mode builder. [App#ui] calls its widget methods. Widgets
/// return their result where they are written: `if (ui.button("OK", ButtonVariant.PRIMARY)) ...`.
///
/// The host builds a frame with [#build] and draws [#commands()].
public final class Ui {
    /// One entry in a description list.
    /// @param label name of the property
    /// @param value display value
    public record Detail(String label, String value) {}

    /// Artwork in the leading slot of a [#navItem] row.
    public sealed interface LeadingGraphic {
        /// An icon drawn in a caller-specified color.
        /// @param icon icon geometry
        /// @param color tint in `0xAARRGGBB`
        record Glyph(Icon icon, int color) implements LeadingGraphic {
            /// Requires icon geometry.
            public Glyph { Objects.requireNonNull(icon); }
        }

        /// A bitmap drawn at its original aspect ratio.
        /// @param bitmap image retained across frames
        record Image(Bitmap bitmap) implements LeadingGraphic {
            /// Requires a bitmap.
            public Image { Objects.requireNonNull(bitmap); }
        }
    }

    /// One event of a timeline.
    /// @param title name of the event
    /// @param description muted text under the name, such as its time, or an empty string to omit it
    /// @param tone color of the dot or icon
    /// @param icon icon in place of the dot, or `null` for a dot
    public record TimelineItem(String title, String description, Tone tone, @Nullable Icon icon) {
        /// Requires a title, a description and a tone.
        public TimelineItem {
            Objects.requireNonNull(title);
            Objects.requireNonNull(description);
            Objects.requireNonNull(tone);
        }

        /// An event with a neutral dot.
        /// @param title name of the event
        /// @param description muted text under the name, or an empty string to omit it
        public TimelineItem(String title, String description) { this(title, description, Tone.NEUTRAL, null); }
    }

    /// Events from a single-line text field.
    /// @param text the resulting application value
    /// @param changed whether the text changed
    /// @param submitted whether the focused field received a non-repeated Enter press
    public record TextEdit(String text, boolean changed, boolean submitted) {}

    /// Positions of the two slider thumbs.
    /// @param low lower fraction
    /// @param high upper fraction
    public record Range(double low, double high) {}

    private record PendingInput(Input event, @Nullable Object layer, Interaction.@Nullable InputTarget target) {}
    private record ContextMenuKey(Object key) {}

    private static final int MAX_PASSES = 4;
    private static final int MAX_PENDING_INPUTS = 32;

    private final Layout layout = new Layout();
    private final Animations animations = new Animations();
    private long requestedWake = Long.MAX_VALUE;
    private boolean reducedMotion;
    private boolean darkAppearance;
    private Niui.Appearance appearance = Niui.Appearance.SYSTEM;
    private boolean pendingBuild;
    private final Interaction interaction = new Interaction();
    private final Input preparationInput = new Input();
    private final ArrayDeque<PendingInput> pendingInputs = new ArrayDeque<>();
    private final Overlays overlays = new Overlays();
    private final HashMap<Object, ScrollState> scrollStates = new HashMap<>();
    private final HashMap<Object, TextFieldState> textFields = new HashMap<>();
    private final HashMap<Object, SelectState> selectors = new HashMap<>();
    private final HashMap<Object, DatePickerState> dates = new HashMap<>();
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
        this.requestedWake = Long.MAX_VALUE;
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
        if (!ready && event.pointerPressed() || !Objects.equals(target.layer(), this.interaction.inputLayer())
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

    private @Nullable PendingInput takePendingInput(Input input) {
        if (!this.pendingInputs.isEmpty() && input.hasEdges()) {
            if (this.pendingInputs.size() == MAX_PENDING_INPUTS) {
                // A stalled build must not accumulate input indefinitely or replay half a gesture.
                this.pendingInputs.clear();
                this.interaction.cancelCapture();
            } else if (input.pointerPressed()) {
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
            changed |= this.layout.end();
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

    /// Updates the native appearance reported by the host.
    /// @param dark whether the host window uses a dark appearance
    public void darkAppearance(boolean dark) { this.darkAppearance = dark; }

    /// {@return whether the host system uses a dark appearance}
    public boolean darkAppearance() { return this.darkAppearance; }

    /// Selects an appearance for the window chrome and native background material.
    /// The theme for custom controls is selected separately with [#theme(Theme)].
    /// @param appearance native appearance preference
    public void appearance(Niui.Appearance appearance) { this.appearance = Objects.requireNonNull(appearance); }

    /// {@return the requested native appearance}
    public Niui.Appearance appearance() { return this.appearance; }

    /// {@return whether pending builds, input or animations require another frame}
    public boolean needsFrame() {
        return this.pendingBuild || !this.pendingInputs.isEmpty() || this.animations.needsFrame();
    }

    /// {@return the next monotonic wake-up time in nanoseconds, or `Long.MAX_VALUE` when idle}
    public long nextWakeNanos() { return Math.min(this.requestedWake, this.animations.nextWake()); }

    /// Requests a frame after the given delay. Call during [App#ui] to check external state.
    /// The earliest request made in this frame wins, including across layout passes.
    /// The next frame can request another wake-up. Reduce Motion does not suppress this request.
    /// @param milliseconds positive delay before the next frame
    public void requestFrameAfter(int milliseconds) {
        if (milliseconds <= 0) throw new IllegalArgumentException("Frame delay must be positive");
        long wake = this.animations.now() + milliseconds * 1_000_000L;
        this.requestedWake = Math.min(this.requestedWake, wake);
    }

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
    public <R extends @Nullable Object> R add(Widget<R> widget) { return this.interaction.group(() -> widget.show(this)); }

    /// Gives a subtree its own widget ID sequence. Sibling keys must be distinct and stable across frames.
    /// @param key stable identity of this subtree
    /// @param body children in the new scope
    public void key(Object key, Runnable body) { this.interaction.key(key, body); }

    void group(Runnable body) { this.interaction.group(body); }

    /// {@return a builder for a horizontal container whose width follows its children by default}
    public Container row() { return this.container(ContainerStyle.row()); }

    /// {@return a builder for a vertical container that takes the available width by default}
    public Container column() { return this.container(ContainerStyle.column()); }

    /// Configures a container starting from a reusable layout and appearance style.
    /// @param style initial layout and appearance
    /// @return the builder for this container
    public Container container(ContainerStyle style) { return new Container(this, Objects.requireNonNull(style)); }

    void placeContainer(ContainerStyle style, float width, float height, float weight, float heightWeight,
            Container.Alignment alignment, Runnable body) {
        this.interaction.group(() -> {
            var key = this.interaction.scopedKey(Container.class);
            if (Float.isNaN(height) && heightWeight == 0) {
                if (style.background() == 0 && style.border() == 0) {
                    this.layout.container(width, weight, style, key, alignment, body);
                } else {
                    this.painter.container(style, () -> this.layout.container(width, weight, style, key, alignment, body));
                }
            } else {
                var bounds = this.layout.place(this.layout.childWidth(width, weight), this.layout.childHeight(height, heightWeight),
                        weight, heightWeight);
                this.painter.outline(bounds, style.radius(), style.background(), style.border(), style.border() == 0 ? 0 : 1);
                this.painter.clip(bounds, () -> this.interaction.clip(bounds,
                        () -> this.layout.containerContent(bounds, style, key, alignment, body)));
            }
        });
    }

    /// Adds a spacer along the current layout axis.
    /// @param size spacer length in logical pixels
    public void space(float size) { this.layout.space(size); }

    /// Shares the remaining space on the main axis of a sized container.
    public void spacer() { this.layout.spacer(); }

    /// Opens a dialog declared with the same key anywhere in this window.
    /// @param key stable dialog identity
    public void openDialog(Object key) {
        if (this.overlays.open(Objects.requireNonNull(key))) this.interaction.markChanged();
    }

    /// Closes a keyed dialog.
    /// @param key stable dialog identity
    public void closeDialog(Object key) {
        if (this.overlays.close(Objects.requireNonNull(key))) this.interaction.markChanged();
    }

    /// Checks the visibility of a keyed dialog.
    /// @param key stable dialog identity
    /// @return whether the dialog is open
    public boolean isDialogOpen(Object key) { return this.overlays.isOpen(Objects.requireNonNull(key)); }

    /// Declares a modal card. Escape or a click outside dismisses the frontmost dialog.
    /// @param key stable dialog identity
    /// @param title dialog heading
    /// @param content controls to display while open
    public void dialog(Object key, String title, Runnable content) {
        this.overlays.dialog(Objects.requireNonNull(key), title, content);
    }

    /// Reads the vertical position of a viewport.
    /// @param key stable viewport identity
    /// @return the offset in logical pixels, or zero for a new viewport
    public float scrollOffset(Object key) {
        var state = this.scrollStates.get(Objects.requireNonNull(key));
        return state == null ? 0 : state.offset();
    }

    /// Sets the vertical position of a keyed viewport, even before it is shown.
    /// @param key stable viewport identity
    /// @param offset distance from the top in logical pixels
    public void scrollTo(Object key, float offset) {
        var state = this.scrollState(key);
        var previous = state.offset();
        state.offset(offset);
        if (previous != state.offset()) this.interaction.markChanged();
    }

    /// Releases the state of a keyed viewport that has been permanently removed.
    /// @param key stable viewport identity
    public void forgetScroll(Object key) {
        if (this.scrollStates.remove(Objects.requireNonNull(key)) != null) this.interaction.markChanged();
    }

    private ScrollState scrollState(Object key) {
        return this.scrollStates.computeIfAbsent(Objects.requireNonNull(key), _ -> new ScrollState());
    }

    /// Shows a scrollable column and retains its position under the given window key.
    /// @param key stable viewport identity
    /// @param height viewport height in logical pixels
    /// @param content controls inside the viewport
    public void scroll(Object key, float height, Runnable content) {
        this.scroll(key, height, ScrollOptions.DEFAULT, content);
    }

    /// Clips and scrolls content using the given scrollbar policy.
    /// @param key stable viewport identity
    /// @param height viewport height in logical pixels
    /// @param options scrollbar visibility and gutter policy
    /// @param content controls inside the viewport
    public void scroll(Object key, float height, ScrollOptions options, Runnable content) {
        ScrollArea.show(this.layout, this.painter, this.interaction, this.animations,
                this.scrollState(key), height, options, content);
    }

    /// Shows only the visible rows of a fixed-height list. The viewport key retains its position.
    /// @param key stable viewport identity
    /// @param height viewport height in logical pixels
    /// @param rowHeight each row's height in logical pixels
    /// @param count total number of rows
    /// @param rowKey function that returns a stable key for each row index
    /// @param row function that describes the row at each visible index
    public void virtualList(Object key, float height, float rowHeight, int count,
            IntFunction<?> rowKey, IntConsumer row) {
        this.virtualList(key, height, rowHeight, count, ScrollOptions.DEFAULT, rowKey, row);
    }

    /// Builds only visible rows using the given scrollbar policy.
    /// @param key stable viewport identity
    /// @param height viewport height in logical pixels
    /// @param rowHeight each row's height in logical pixels
    /// @param count total number of rows
    /// @param options scrollbar visibility and gutter policy
    /// @param rowKey function that returns a stable key for each row index
    /// @param row function that describes the row at each visible index
    public void virtualList(Object key, float height, float rowHeight, int count,
            ScrollOptions options, IntFunction<?> rowKey, IntConsumer row) {
        this.virtualList(this.scrollState(key), height, rowHeight, count, options, rowKey, row);
    }

    void virtualList(ScrollState state, float height, float rowHeight, int count,
            ScrollOptions options, IntFunction<?> rowKey, IntConsumer row) {
        ScrollArea.virtualList(this.layout, this.painter, this.interaction, this.animations,
                state, height, rowHeight, count, options, rowKey, row);
    }

    /// Draws a horizontal rule across the available width.
    public void separator() {
        this.painter.fill(this.layout.place(this.availableWidth(), 1), 0, this.theme().border());
    }

    /// Draws a label between two horizontal rules.
    /// @param label text to center
    public void labeledSeparator(String label) {
        var available = this.availableWidth();
        var gap = this.theme().metrics().spacing();
        var text = this.painter.fit(label, available - 4 * gap, 13, false);
        if (text.isEmpty()) {
            this.separator();
            return;
        }
        var measured = this.painter.measure(text, 13, false);
        var height = Math.max(20, measured.height());
        var bounds = this.layout.place(available, height);
        var rule = (available - measured.width() - 2 * gap) / 2;
        var y = bounds.y() + (height - 1) / 2;
        this.painter.fill(new Layout.Rect(bounds.x(), y, rule, 1), 0, this.theme().border());
        this.painter.fill(new Layout.Rect(bounds.x() + available - rule, y, rule, 1), 0, this.theme().border());
        this.painter.label(bounds, 0.5f, text, 13, false, this.theme().muted());
    }

    private void text(String s, float size, boolean bold, int color, boolean live) {
        s = this.painter.fit(s, this.availableWidth(), size, bold);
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

    /// Draws a bitmap at its natural size, one logical pixel per image pixel.
    /// @param bitmap image retained across frames
    public void image(Bitmap bitmap) {
        var width = Math.min(bitmap.width(), this.availableWidth());
        this.image(bitmap, width, width * (bitmap.height() / (float) bitmap.width()));
    }

    /// Draws a bitmap centered inside a slot, preserving its aspect ratio.
    /// @param bitmap image retained across frames
    /// @param width requested slot width, limited to the available width
    /// @param height slot height in logical pixels
    public void image(Bitmap bitmap, float width, float height) {
        Objects.requireNonNull(bitmap);
        if (!Float.isFinite(width) || !Float.isFinite(height) || width < 0 || height < 0) {
            throw new IllegalArgumentException("Invalid image dimensions");
        }
        this.painter.image(this.layout.place(Math.min(width, this.availableWidth()), height), bitmap);
    }

    /// Draws an icon in a square in the current layout.
    /// @param icon geometry on the icon grid
    /// @param size side length in logical pixels
    /// @param color tint in `0xAARRGGBB`
    public void icon(Icon icon, float size, int color) {
        this.icon(icon, size, color, 0);
    }

    /// Draws a clockwise spinning icon. Shows the icon at rest when Reduce Motion is enabled.
    /// @param icon geometry on the icon grid
    /// @param size side length in logical pixels
    /// @param color tint in `0xAARRGGBB`
    /// @param seconds duration of one full turn
    public void spinningIcon(Icon icon, float size, int color, double seconds) {
        if (!Double.isFinite(seconds) || seconds <= 0) throw new IllegalArgumentException("Invalid spin duration");
        this.icon(icon, size, color, this.animations.phase(seconds));
    }

    private void icon(Icon icon, float size, int color, double turns) {
        if (!Float.isFinite(size) || size <= 0) throw new IllegalArgumentException("Invalid icon size");
        this.painter.icon(this.layout.place(size, size), Objects.requireNonNull(icon), color, turns);
    }

    /// Shows a styled line, fitting it to the available width with an ellipsis when needed.
    /// @param text line to draw
    /// @param size font size in logical pixels
    /// @param bold whether to use bold type
    /// @param color color in `0xAARRGGBB`
    public void label(String text, float size, boolean bold, int color) {
        if (!Float.isFinite(size) || size <= 0) throw new IllegalArgumentException("Invalid font size");
        this.text(text, size, bold, color, false);
    }

    /// Shows a fitted line, centered vertically in a slot of the given height.
    /// @param text line to draw
    /// @param size font size in logical pixels
    /// @param bold whether to use bold type
    /// @param color color in `0xAARRGGBB`
    /// @param height slot height in logical pixels
    public void label(String text, float size, boolean bold, int color, float height) {
        if (!Float.isFinite(size) || size <= 0 || !Float.isFinite(height) || height < 0) {
            throw new IllegalArgumentException("Invalid label dimensions");
        }
        var bounds = this.layout.place(this.availableWidth(), height);
        this.painter.label(bounds, 0, this.painter.fit(text, bounds.w(), size, bold), size, bold, color);
    }

    /// Wraps text to the current width, preserving explicit line breaks.
    /// @param text text to wrap
    /// @param size font size in logical pixels
    /// @param color color in `0xAARRGGBB`
    public void paragraph(String text, float size, int color) {
        if (!Float.isFinite(size) || size <= 0) throw new IllegalArgumentException("Invalid font size");
        var width = this.availableWidth();
        var lineHeight = Math.max(size * 1.45f, this.painter.measure("Hg", size, false).height());
        this.column().width(width).children(() -> {
            for (var line : this.painter.wrap(text, width, size, false)) {
                this.label(line, size, false, color, Math.max(lineHeight, this.painter.measure(line, size, false).height()));
            }
        });
    }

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
        return this.button(label, variant, null, enabled);
    }

    /// Shows a button with a leading icon and a text label.
    /// @param label button text
    /// @param variant visual treatment
    /// @param icon leading icon, or null for a text-only button
    /// @param enabled whether the button accepts input
    /// @return whether the user activated the button
    public boolean button(String label, ButtonVariant variant, @Nullable Icon icon, boolean enabled) {
        return this.controls.button(label, variant, icon, enabled);
    }

    /// Measures the width of a button with the current theme.
    /// @param label button text
    /// @param icon leading icon, or null
    /// @return button width in logical pixels
    public float buttonWidth(String label, @Nullable Icon icon) { return this.controls.buttonWidth(label, icon); }

    /// Disables the button when no clipboard is available.
    /// @param label button text
    /// @param text plain text to copy
    /// @return whether activation successfully copied the text
    public boolean copyButton(String label, String text) {
        var clipboard = this.interaction.input().clipboard;
        return this.button(label, ButtonVariant.OUTLINE, Icons.COPY, clipboard != null) && clipboard.writeText(text);
    }

    /// Writes text to the host clipboard.
    /// @param text plain text to copy
    /// @return whether the host accepted the text
    public boolean copyText(String text) {
        var clipboard = this.interaction.input().clipboard;
        return clipboard != null && clipboard.writeText(text);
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
    public boolean navItem(String label, boolean selected) {
        return this.navItem(label, "", null, "", selected);
    }

    /// A selectable row that grows to fit its wrapped subtitle.
    /// @param label navigation label
    /// @param subtitle secondary text, or an empty string
    /// @param graphic leading artwork, or `null`
    /// @param detail trailing value, or an empty string
    /// @param selected whether the item is active
    /// @return whether the item was activated
    public boolean navItem(String label, String subtitle, @Nullable LeadingGraphic graphic, String detail, boolean selected) {
        return this.controls.navItem(label, subtitle, graphic, detail, selected);
    }

    /// Shows a checkbox beside its label.
    /// @param label display label
    /// @param value current checked state
    /// @return the updated checked state
    public boolean checkbox(String label, boolean value) { return this.controls.checkbox(label, value); }

    /// Shows a checkbox centered in a row of the given height.
    /// @param label display label
    /// @param value current checked state
    /// @param height row height in logical pixels
    /// @return the updated checked state
    public boolean checkbox(String label, boolean value, float height) {
        if (!Float.isFinite(height) || height < 16) throw new IllegalArgumentException("Invalid checkbox height");
        return this.controls.checkbox(label, value, height);
    }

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
    public void progress(double fraction) { this.controls.progress(fraction, this.theme().accent()); }

    /// A read-only bar filled in the color of `tone`, such as for a quota almost used up or a job
    /// that failed. Say what the color means in words as well.
    /// @param fraction completion fraction from 0 to 1
    /// @param tone status indicated by the fill color
    public void progress(double fraction, Tone tone) { this.controls.progress(fraction, tone.solid(this.theme())); }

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
    public void spinner() { this.indicators.ring(this.animations.step(0.9, Indicators.DOTS), true); }

    /// Shows completion as a circular arc.
    /// @param fraction completion fraction from 0 to 1
    public void progressRing(double fraction) { this.indicators.ring((int) (Controls.fraction(fraction) * Indicators.DOTS), false); }

    /// Shows completion as a circular arc in the color of `tone`.
    /// @param fraction completion fraction from 0 to 1
    /// @param tone status indicated by the color
    public void progressRing(double fraction, Tone tone) {
        this.indicators.ring((int) (Controls.fraction(fraction) * Indicators.DOTS), false, tone.solid(this.theme()));
    }

    /// Stars to click, or to set with Left, Right, Home and End. The pointer previews the stars it
    /// would choose.
    /// @param value number of chosen stars, or 0 while not rated
    /// @param max number of stars, at least one
    /// @return the updated number of chosen stars
    public int rating(int value, int max) {
        if (max < 1) throw new IllegalArgumentException("A rating needs at least one star");
        return this.interaction.group(() -> this.interaction.value(value, this.controls.rating(value, max)));
    }

    /// Shows a moving bar for work of unknown duration.
    public void indeterminateProgress() { this.indicators.indeterminateProgress(this.animations.phase(1.2)); }

    /// Animates a progress bar using [Motion#QUICK].
    /// @param key stable animation identity
    /// @param fraction completion fraction from 0 to 1
    public void animatedProgress(Object key, double fraction) {
        this.progress(this.animate(key, Controls.fraction(fraction), Motion.QUICK));
    }

    /// Shows mutually exclusive buttons with one Tab stop. Left, Right, Home and End change the selection.
    /// @param selected current zero-based index
    /// @param labels labels in display order
    /// @return the selected index, or `-1` for an empty group
    public int segmented(int selected, String... labels) {
        var options = List.of(labels);
        return this.interaction.group(options, () ->
                this.interaction.value(selected, this.controls.segmented(selected, options)));
    }

    /// Shows an underlined tab strip with one Tab stop. Left, Right, Home and End change the selection.
    /// The application supplies the tab content.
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
        return this.interaction.group(options, () -> Selections.breadcrumb(this, this.controls, options));
    }

    /// Selects an option by index.
    /// @param key stable selector identity
    /// @param selected current zero-based index, or `-1` for no selection
    /// @param placeholder text shown without a selection
    /// @param options choices in display order
    /// @return the updated index, or `-1` for no selection
    public int select(Object key, int selected, String placeholder, ChoiceList options) {
        return this.choose(key, selected, placeholder, options, false);
    }

    /// Selects an option while the framework retains the popup's search input.
    /// @param key stable selector identity
    /// @param selected current zero-based index, or `-1` for no selection
    /// @param placeholder text shown without a selection
    /// @param options choices in unfiltered display order
    /// @return the updated index in the original list, or `-1` for no selection
    public int comboBox(Object key, int selected, String placeholder, ChoiceList options) {
        return this.choose(key, selected, placeholder, options, true);
    }

    private int choose(Object key, int selected, String placeholder, ChoiceList options, boolean searchable) {
        var state = this.selectors.computeIfAbsent(Objects.requireNonNull(key), _ -> new SelectState(selected));
        state.index(selected);
        this.choose(state, placeholder, options, searchable);
        return state.index();
    }

    boolean choose(SelectState state, String placeholder, ChoiceList options, boolean searchable) {
        return PopupChoices.select(this, this.controls, this.interaction, this.popups, state, placeholder, options, searchable);
    }

    /// Opens an action menu.
    /// @param key stable identity for the menu
    /// @param label trigger text
    /// @param items actions in display order
    /// @return the activated zero-based index, or `-1` if none
    public int menu(Object key, String label, ChoiceList items) {
        return PopupChoices.menu(this, this.controls, this.interaction, this.popups,
                key, label, items);
    }

    /// Opens a context menu over the full width and natural height of its target content.
    /// @param key stable identity for this menu
    /// @param items actions in display order
    /// @param target content that defines the target bounds
    /// @return the activated zero-based index, or `-1` if none
    public int contextMenu(Object key, ChoiceList items, Runnable target) {
        return this.interaction.key(new ContextMenuKey(Objects.requireNonNull(key)), () -> {
            var bounds = this.layout.container(this.availableWidth(), ContainerStyle.column(), target);
            return PopupChoices.contextMenu(this, this.controls, this.interaction, this.popups, bounds, items);
        });
    }

    /// Edits the supplied value, retaining caret and selection under a window key.
    /// @param key stable input identity
    /// @param value current text value
    /// @param placeholder text shown when the value is empty
    /// @return the resulting text and editing events for this build
    public TextEdit textInput(Object key, String value, String placeholder) {
        return this.textInput(key, value, placeholder, null);
    }

    /// Edits a supplied value with an optional leading icon.
    /// @param key stable input identity
    /// @param value current text value
    /// @param placeholder text shown when the value is empty
    /// @param icon leading icon, or `null`
    /// @return the resulting text and editing events for this build
    public TextEdit textInput(Object key, String value, String placeholder, @Nullable Icon icon) {
        var state = this.textFields.computeIfAbsent(Objects.requireNonNull(key), _ -> new TextFieldState(value));
        state.sync(value);
        return this.editText(state, placeholder, icon);
    }

    TextEdit editText(TextFieldState state, String placeholder, @Nullable Icon icon) {
        return this.interaction.key(state, () ->
                TextField.show(this.layout, this.painter, this.interaction, state, placeholder, icon));
    }

    /// A labelled integer stepper with inclusive bounds.
    /// @param value current number
    /// @param minimum lower bound
    /// @param maximum upper bound
    /// @param step positive increment or decrement
    /// @return the adjusted value within the bounds
    public int numberInput(int value, int minimum, int maximum, int step) {
        return this.interaction.value(value, Selections.numberInput(this, this.indicators, value, minimum, maximum, step));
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
    public @Nullable LocalDate calendar(YearMonth month, @Nullable LocalDate selected) {
        return this.interaction.group(() -> Selections.calendar(this, this.controls, month, selected));
    }

    /// Shows an inline calendar that can be opened and closed.
    /// @param key stable date picker identity
    /// @param selected current date, or `null`
    /// @return the updated date, or `null` for no selection
    public @Nullable LocalDate datePicker(Object key, @Nullable LocalDate selected) {
        var state = this.dates.computeIfAbsent(Objects.requireNonNull(key), _ -> new DatePickerState(selected));
        if (!Objects.equals(state.date(), selected)) state.date(selected);
        this.pickDate(state);
        return state.date();
    }

    boolean pickDate(DatePickerState state) { return Selections.datePicker(this, this.indicators, state); }

    /// Steps the time forward or backward across midnight.
    /// @param time current time
    /// @param stepMinutes minutes per step, from 1 through 1439
    /// @return the adjusted time of day
    public LocalTime timeInput(LocalTime time, int stepMinutes) {
        return Selections.timeInput(this, this.indicators, time, stepMinutes);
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
        var next = Selections.disclosureRow(this, label, expanded) != expanded;
        this.group(() -> {
            if (next) this.row().children(() -> {
                this.space(18);
                this.column().gap(4).children(children);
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
        return this.table(columns, rows, selected, rowKey, "No rows");
    }

    /// A compact table that shows `empty` under the header while it has no rows.
    /// @param columns column headings
    /// @param rows cell text grouped by row
    /// @param selected selected zero-based row index, or `-1` for none
    /// @param rowKey maps a zero-based row index to a stable, unique key
    /// @param empty text shown while there are no rows, such as "No results"
    /// @return the updated selected zero-based row index, or `-1` for none
    public int table(String[] columns, List<List<String>> rows, int selected, IntFunction<?> rowKey, String empty) {
        Objects.requireNonNull(empty);
        return this.interaction.group(() -> {
            var next = new int[] {selected};
            this.column().children(() -> next[0] = DataViews.table(this, this.layout, this.painter,
                    this.interaction, columns, rows, selected, rowKey, empty));
            return this.interaction.value(selected, next[0]);
        });
    }

    /// Groups a control with its label and optional feedback.
    /// @param label caption above the control
    /// @param hint feedback below it, or an empty string to omit it
    /// @param invalid whether to show the feedback as an error
    /// @param content control to build
    public void field(String label, String hint, boolean invalid, Runnable content) {
        this.group(() -> this.column().gap(this.theme().metrics().spacing()).children(() -> {
            this.caption(label);
            content.run();
            if (!hint.isEmpty()) {
                if (invalid) this.alert(hint, Tone.DANGER);
                else this.paragraph(hint, 13, this.theme().muted());
            }
        }));
    }

    /// Describes an empty view.
    /// @param title heading
    /// @param description explanation below the heading
    public void empty(String title, String description) {
        this.column().gap(4).children(() -> {
            this.heading(title);
            this.paragraph(description, 13, this.theme().muted());
        });
    }

    /// Displays a sequence of property names and values.
    /// @param details entries in display order
    public void descriptionList(List<Detail> details) { DataViews.details(this, details); }

    /// A figure with a small label over it, such as one of a row at the top of a dashboard. The
    /// application formats the number.
    /// @param label name of the figure
    /// @param value formatted figure
    public void statistic(String label, String value) { this.statistic(label, value, "", "", Tone.NEUTRAL); }

    /// A labeled figure followed by its unit and how it changed. The application chooses the
    /// tone: a rise is good for revenue and bad for errors.
    /// @param label name of the figure
    /// @param value formatted figure
    /// @param unit muted text after the figure, or an empty string to omit it
    /// @param change text after the unit saying how the figure changed, or an empty string to omit it
    /// @param tone color of the change
    public void statistic(String label, String value, String unit, String change, Tone tone) {
        DataViews.statistic(this, this.layout, this.painter, Objects.requireNonNull(label), Objects.requireNonNull(value),
                Objects.requireNonNull(unit), Objects.requireNonNull(change), Objects.requireNonNull(tone));
    }

    /// Events in time order, such as a history or an activity log, joined by a line.
    /// @param items events in display order
    public void timeline(List<TimelineItem> items) { DataViews.timeline(this, this.layout, this.painter, items); }
}
