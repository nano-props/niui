package niui;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import niui.Layout.Rect;
import org.jspecify.annotations.Nullable;

/// Mounts layers after the base layout and gives input to the frontmost layer.
final class Overlays {
    private record DialogKey(Object id) {}
    private record Dialog(DialogKey key, String title, Runnable content) {}

    private final HashMap<DialogKey, Dialog> dialogs = new HashMap<>();
    private final HashSet<@Nullable Object> mounted = new HashSet<>();
    private final HashMap<Object, Float> heights = new HashMap<>();
    private final LinkedHashSet<DialogKey> open = new LinkedHashSet<>();
    private final HashSet<DialogKey> shown = new HashSet<>();

    void begin() {
        this.dialogs.clear();
        this.mounted.clear();
        this.mounted.add(null); // Base layer
    }

    boolean open(Object id) { return this.open.add(new DialogKey(id)); }

    boolean close(Object id) { return this.open.remove(new DialogKey(id)); }

    boolean isOpen(Object id) { return this.open.contains(new DialogKey(id)); }

    void dialog(Object id, String title, Runnable content) {
        var key = new DialogKey(id);
        this.dialogs.putIfAbsent(key, new Dialog(key, title, content));
    }

    boolean finish(Ui ui, Layout layout, Painter painter, Interaction input, Popups popups, Animations motion) {
        Object front = null;
        // A child becomes eligible only after its parent declares it. Siblings follow opening order.
        for (var dialog = this.nextDialog(); dialog != null; dialog = this.nextDialog()) {
            this.mounted.add(dialog.key());
            front = dialog.key();
            var current = dialog;
            input.inLayer(front, () -> this.paint(ui, layout, painter, input, current));
        }
        this.open.removeIf(key -> this.shown.contains(key) && !this.mounted.contains(key));
        this.shown.clear();
        for (var layer : this.mounted) if (layer instanceof DialogKey key) this.shown.add(key);
        this.heights.keySet().retainAll(this.mounted);
        var popup = popups.finish(front, layout, painter, input, motion);
        if (popup != null) {
            this.mounted.add(popup);
            front = popup;
        }
        return input.end(front, this.mounted);
    }

    private @Nullable Dialog nextDialog() {
        for (var key : this.open) {
            var dialog = this.dialogs.get(key);
            if (dialog != null && !this.mounted.contains(key)) return dialog;
        }
        return null;
    }

    private void paint(Ui ui, Layout layout, Painter painter, Interaction input, Dialog dialog) {
        var event = input.input();
        if (event.key == Input.Key.ESCAPE) {
            event.key = null;
            this.open.remove(dialog.key());
            input.markChanged();
            return;
        }

        painter.fill(new Rect(0, 0, layout.width(), layout.height()), 0, 0x680B1424);
        var width = Math.min(440, Math.max(0, layout.width() - 32));
        var x = (layout.width() - width) / 2;
        var measured = this.heights.getOrDefault(dialog.key(), 0f);
        var y = Math.max(0, (layout.height() - measured) / 2);
        var style = painter.theme().card();
        var bounds = painter.container(style, () -> layout.floatingContainer(x, y, width, style, () -> {
            ui.heading(dialog.title());
            dialog.content().run();
        }));
        // Reuse the normal settling pass so paint, hit testing, and popup anchors share the final bounds.
        if (bounds.h() != measured) {
            this.heights.put(dialog.key(), bounds.h());
            input.markChanged();
        }
        if (event.pressed && !bounds.contains(event.mouseX, event.mouseY)) {
            this.open.remove(dialog.key());
            input.markChanged();
        }
    }
}
