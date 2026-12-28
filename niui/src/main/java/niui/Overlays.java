package niui;

import java.util.ArrayList;
import java.util.HashSet;
import niui.Layout.Rect;

/// Mounts layers after the base layout and gives input to the frontmost layer.
final class Overlays {
    private record DialogKey(DialogState state) {}
    private record Dialog(Object key, DialogState state, String title, Runnable content) {}

    private final ArrayList<Dialog> dialogs = new ArrayList<>();
    private final HashSet<Object> mounted = new HashSet<>();

    void begin() {
        this.dialogs.clear();
        this.mounted.clear();
        this.mounted.add(null); // Base layer
    }

    void dialog(Interaction input, DialogState state, String title, Runnable content) {
        if (state.isOpen()) {
            this.dialogs.add(new Dialog(input.scopedKey(new DialogKey(state)), state, title, content));
        }
    }

    boolean finish(Ui ui, Layout layout, Painter painter, Interaction input, Popups popups, Animations motion) {
        Object front = null;
        // Dialog content can declare a child. It is mounted after its parent.
        for (var i = 0; i < this.dialogs.size(); i++) {
            var dialog = this.dialogs.get(i);
            if (!dialog.state().isOpen() || !this.mounted.add(dialog.key())) continue;
            front = dialog.key();
            input.inLayer(front, () -> this.paint(ui, layout, painter, input, dialog));
        }
        var popup = popups.finish(front, layout, painter, input, motion);
        if (popup != null) {
            this.mounted.add(popup);
            front = popup;
        }
        return input.end(front, this.mounted);
    }

    private void paint(Ui ui, Layout layout, Painter painter, Interaction input, Dialog dialog) {
        var event = input.input();
        if (event.key == Input.Key.ESCAPE) {
            event.key = null;
            dialog.state().close();
            input.markChanged();
            return;
        }

        painter.fill(new Rect(0, 0, layout.width(), layout.height()), 0, 0x680B1424);
        var width = Math.min(440, Math.max(0, layout.width() - 32));
        var x = (layout.width() - width) / 2;
        var y = Math.min(100, layout.height() / 5);
        var style = painter.theme().card();
        var bounds = painter.container(style, () -> layout.floatingContainer(x, y, width, style, () -> {
            ui.heading(dialog.title());
            dialog.content().run();
        }));
        if (event.pressed && !bounds.contains(event.mouseX, event.mouseY)) {
            dialog.state().close();
            input.markChanged();
        }
    }
}
