package niui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import niui.Layout.Rect;
import org.jspecify.annotations.Nullable;

/// Tracks widget identity, pointer capture and keyboard focus between build passes.
final class Interaction {
    record Response(boolean hover, boolean held, boolean clicked, boolean focused, boolean captured,
            boolean showFocus, Object id) {}

    private record Scope(@Nullable Scope parent, Object key) {}
    private record Id(@Nullable Scope scope, int index) {}
    record InputTarget(@Nullable Object layer, @Nullable Id focus, @Nullable Id capture) {}

    private record Group(int index, @Nullable Object identity) {}
    private record FocusTarget(Id id, boolean enabled) {}
    private record ValueChange(@Nullable Object previous, @Nullable Object next) {}

    private List<FocusTarget> focusOrder = new ArrayList<>();
    private List<FocusTarget> nextFocusOrder = new ArrayList<>();
    private final Set<Scope> usedScopes = new HashSet<>();
    private Map<Id, ValueChange> valueChanges = new HashMap<>();
    private Map<Id, ValueChange> nextValueChanges = new HashMap<>();
    private final Input idleInput = new Input();
    private Input input = this.idleInput;
    private @Nullable Scope scope;
    private int nextId;
    private @Nullable Id active, focus, focusBeforePress;
    private float pressX, pressY;
    private final Map<@Nullable Object, Id> coveredFocus = new HashMap<>();
    private @Nullable Object inputLayer, layer;
    private Rect clip = new Rect(0, 0, 0, 0);
    private boolean changed, keyboardFocus, activationClaimed;
    private boolean focusNext;

    void beginFrame() {
        this.valueChanges.clear();
    }

    void begin(Input input, Rect viewport) {
        this.input = input;
        this.scope = null;
        this.nextId = 0;
        this.changed = false;
        this.clip = viewport;
        this.layer = null;
        this.activationClaimed = false;
        this.focusNext = false;
        this.usedScopes.clear();
        this.nextFocusOrder.clear();
        this.nextValueChanges.clear();
        if (input.pressed) {
            this.pressX = input.mouseX;
            this.pressY = input.mouseY;
            this.focusBeforePress = this.focus;
            this.active = null;
            this.focus = null;
            this.keyboardFocus = false;
        }
        if (input.key == Input.Key.TAB) this.moveFocus(input.shift);
        if (input.key != null) this.keyboardFocus = true;
    }

    private void moveFocus(boolean backwards) {
        var index = focusIndex(this.focusOrder, this.focus);
        var size = this.focusOrder.size();
        var step = backwards ? -1 : 1;
        if (index < 0 && backwards) index = 0;
        for (var i = 0; i < size; i++) {
            index = Math.floorMod(index + step, size);
            var target = this.focusOrder.get(index);
            if (target.enabled()) {
                this.focus = target.id();
                return;
            }
        }
    }

    private static int focusIndex(List<FocusTarget> order, @Nullable Id id) {
        if (id == null) return -1;
        for (var i = 0; i < order.size(); i++) {
            if (order.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    /// Ends a build pass. Returns true if a widget changed state, so the interface must be built again.
    boolean end(@Nullable Object nextLayer, Set<@Nullable Object> mountedLayers) {
        if (!this.input.down || this.active != null && !this.nextFocusOrder.contains(new FocusTarget(this.active, true))) {
            this.active = null;
        }
        // Keep a disabled control as the starting position for the next Tab.
        if (focusIndex(this.nextFocusOrder, this.focus) < 0) this.focus = null;
        var reuse = this.focusOrder;
        this.focusOrder = this.nextFocusOrder;
        this.nextFocusOrder = reuse;
        if (!Objects.equals(this.inputLayer, nextLayer)) {
            if (this.focus != null && mountedLayers.contains(this.inputLayer)) {
                this.coveredFocus.put(this.inputLayer, this.focus);
            }
            this.inputLayer = nextLayer;
            this.focus = this.coveredFocus.remove(nextLayer);
            this.focusOrder.clear();
            this.active = null;
            this.changed = true;
        }
        this.coveredFocus.keySet().retainAll(mountedLayers);
        var reuseChanges = this.valueChanges;
        this.valueChanges = this.nextValueChanges;
        this.nextValueChanges = reuseChanges;
        return this.changed;
    }

    Object scopedKey(Object key) { return new Scope(this.scope, Objects.requireNonNull(key)); }

    Input input() { return this.blocked() ? this.idleInput : this.input; }

    void markChanged() { this.changed = true; }

    int value(int previous, int next) {
        if (previous != next) this.valueChanged(previous, next);
        return next;
    }

    double value(double previous, double next) {
        if (Double.compare(previous, next) != 0) this.valueChanged(previous, next);
        return next;
    }

    <T extends @Nullable Object> T value(T previous, T next) {
        if (!Objects.equals(previous, next)) this.valueChanged(previous, next);
        return next;
    }

    private void valueChanged(@Nullable Object previous, @Nullable Object next) {
        var id = new Id(this.scope, this.nextId);
        var change = new ValueChange(previous, next);
        this.nextValueChanges.put(id, change);
        // A caller may leave its value unchanged. Ask again only if the correction changes.
        if (!change.equals(this.valueChanges.get(id))) this.markChanged();
    }

    @Nullable Object layer() { return this.layer; }

    @Nullable Object inputLayer() { return this.inputLayer; }

    InputTarget inputTarget(Input event) {
        var keyboard = event.key != null || !event.text.isEmpty();
        var captured = event.released || event.dragged;
        return new InputTarget(this.inputLayer, keyboard ? this.focus : null, captured ? this.active : null);
    }

    void cancelCapture() { this.active = null; }

    <T> @Nullable T focusedKey(Class<T> type) {
        if (this.blocked()) return null;
        for (var scope = this.focus == null ? null : this.focus.scope(); scope != null; scope = scope.parent()) {
            if (type.isInstance(scope.key())) return type.cast(scope.key());
        }
        return null;
    }

    void focusNext() { this.focusNext = true; }

    boolean blocked() { return !Objects.equals(this.layer, this.inputLayer); }

    void inLayer(Object key, Runnable body) {
        var previous = this.layer;
        this.layer = key;
        try {
            this.key(key, body);
        } finally {
            this.layer = previous;
        }
    }

    Rect visibleBounds(Rect bounds) { return this.clip.intersect(bounds); }

    void clip(Rect bounds, Runnable body) {
        var previous = this.clip;
        this.clip = previous.intersect(bounds);
        try {
            body.run();
        } finally {
            this.clip = previous;
        }
    }

    boolean containsPointer(Rect bounds) {
        if (this.blocked()) return false;
        return this.visibleBounds(bounds).contains(this.input.mouseX, this.input.mouseY);
    }

    /// Allows a context target behind a popup to handle a secondary press outside that popup.
    @Nullable Input contextPress(Rect target, @Nullable Rect coveringPopup) {
        if (!this.input.secondaryPressed) return null;
        var x = this.input.mouseX;
        var y = this.input.mouseY;
        if (this.blocked() && (coveringPopup == null || coveringPopup.contains(x, y))) return null;
        return this.visibleBounds(target).contains(x, y) ? this.input : null;
    }

    boolean containsPress(Rect bounds) { return bounds.contains(this.pressX, this.pressY); }

    /// Gives a subtree its own widget ID sequence. Sibling keys must be distinct and stable across frames.
    void key(Object key, Runnable body) {
        this.key(key, () -> {
            body.run();
            return null;
        });
    }

    <R extends @Nullable Object> R key(Object key, Supplier<R> body) {
        var parent = this.scope;
        var parentId = this.nextId;
        var child = new Scope(parent, Objects.requireNonNull(key));
        assert this.usedScopes.add(child) : "Duplicate widget scope: " + key;
        this.scope = child;
        this.nextId = 0;
        try {
            return body.get();
        } finally {
            this.scope = parent;
            this.nextId = parentId;
        }
    }

    void group(Runnable body) {
        this.key(new Group(this.nextId++, null), body);
    }

    <R extends @Nullable Object> R group(Supplier<R> body) {
        return this.group(null, body);
    }

    <R extends @Nullable Object> R group(@Nullable Object identity, Supplier<R> body) {
        return this.key(new Group(this.nextId++, identity), body);
    }

    Response hit(Rect r, boolean enabled, boolean activate) {
        return this.hit(r, r, enabled, activate, true);
    }

    /// Reserves a control's identity when the layout has no room for it.
    void skipHit() {
        this.hit(new Rect(0, 0, 0, 0), false, false);
    }

    Response scrollbarHit(Rect viewport, Rect thumb, boolean draggable) {
        return this.hit(viewport, draggable ? thumb : new Rect(0, 0, 0, 0), true, false, false);
    }

    private Response hit(Rect focusBounds, Rect pointerBounds, boolean enabled, boolean activate, boolean focusOnPress) {
        var id = new Id(this.scope, this.nextId++);
        var target = this.visibleBounds(pointerBounds);
        var focusTarget = this.visibleBounds(focusBounds);
        var visible = focusTarget.w() > 0 && focusTarget.h() > 0;
        if (!this.blocked()) this.nextFocusOrder.add(new FocusTarget(id, enabled && visible));
        if (!enabled || this.blocked()) return new Response(false, false, false, false, false, false, id);
        if (this.focusNext && visible) {
            this.focus = id;
            this.focusNext = false;
        }
        var hover = visible && target.contains(this.input.mouseX, this.input.mouseY);
        if (hover && this.input.pressed) {
            this.active = id;
            this.focus = focusOnPress ? id : this.focusBeforePress;
        }
        var captured = id.equals(this.active);
        var focused = visible && id.equals(this.focus);
        var keyboardClick = focused && !this.input.repeat
                && (this.input.key == Input.Key.SPACE || this.input.key == Input.Key.ENTER);
        var clicked = activate && !this.activationClaimed
                && (hover && this.input.released && captured || keyboardClick);
        this.activationClaimed |= clicked;
        this.changed |= clicked;
        return new Response(hover, hover && captured && this.input.down, clicked, focused, captured,
                focused && this.keyboardFocus, id);
    }
}
