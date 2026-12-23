package niui.mac;

import static niui.mac.Mac.NULL;
import static niui.mac.Mac.cls;
import static niui.mac.Mac.msg;
import static niui.mac.Mac.send;
import static niui.mac.Mac.sel;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.file.Path;
import java.util.List;
import niui.App;
import niui.Cmd;
import niui.Input;
import niui.Stats;
import niui.Ui;

/// A Cocoa window driven by its own event loop: wait for an event, pass it to AppKit, build the
/// interface, and present only what changed. Waiting blocks, so an idle window does no work.
public final class MacWindow {
    private static final long TITLED = 1, CLOSABLE = 2, MINIATURIZABLE = 4, RESIZABLE = 8;
    private static final int LEFT_DOWN = 1, LEFT_UP = 2, MOVED = 5, LEFT_DRAGGED = 6, KEY_DOWN = 10, KEY_UP = 11;
    private static final long COMMAND = 1L << 20;
    private static final int KEY_Q = 12;
    private static final int MAX_PASSES = 4;
    /// How far text may draw outside its measured box, in logical pixels: accents, emoji and antialiasing.
    private static final float TEXT_OVERHANG = 1;
    /// How soon to look again at surfaces the compositor still held, to make them purgeable.
    private static final double RELEASE_DELAY = 0.1;
    /// Writes each presented frame to this PNG path. `%d` in it becomes the frame number.
    private static final String SNAPSHOT = System.getenv("NIUI_SNAPSHOT");

    private final App app;
    private final MacText text = new MacText();
    private final Ui ui = new Ui(this.text);
    private final Input input = new Input();
    private final MemorySegment nsApp, window, view, distantFuture;
    private final Presenter presenter;
    private int width, height;
    private double scale;
    private List<Cmd> previous = List.of();
    private long frames;
    private boolean flashing;

    public static void run(String title, int width, int height, App app) {
        if (!Mac.onMainThread()) {
            throw new IllegalStateException("AppKit needs the main thread: run the JVM with -XstartOnFirstThread");
        }
        new MacWindow(title, width, height, app).loop();
    }

    private MacWindow(String title, int width, int height, App app) {
        this.app = app;
        this.nsApp = msg(cls("NSApplication"), sel("sharedApplication"));
        send(this.nsApp, sel("setActivationPolicy:"), 0L);
        send(this.nsApp, sel("finishLaunching"));
        this.window = Mac.initWindow(msg(cls("NSWindow"), sel("alloc")), width, height,
                TITLED | CLOSABLE | MINIATURIZABLE | RESIZABLE);
        try (var a = Arena.ofConfined()) {
            send(this.window, sel("setTitle:"), msg(cls("NSString"), sel("stringWithUTF8String:"), a.allocateFrom(title)));
        }
        send(this.window, sel("setReleasedWhenClosed:"), false);
        send(this.window, sel("setAcceptsMouseMovedEvents:"), true);
        send(this.window, sel("center"));
        this.view = msg(this.window, sel("contentView"));
        send(this.view, sel("setWantsLayer:"), true);
        this.presenter = new Presenter(this.view);
        send(this.window, sel("makeKeyAndOrderFront:"), NULL);
        send(this.nsApp, sel("activateIgnoringOtherApps:"), true);
        this.distantFuture = msg(cls("NSDate"), sel("distantFuture"));
        this.pointer(Mac.msgPoint(this.window, sel("mouseLocationOutsideOfEventStream")));
    }

    private void loop() {
        this.frame();
        while (true) {
            var pool = Mac.call(Sym.objc_autoreleasePoolPush);
            try {
                // Wait for the next event; if the compositor still holds a surface, also wake
                // shortly to make it purgeable.
                var until = this.presenter.releaseIdle()
                        ? msg(cls("NSDate"), sel("dateWithTimeIntervalSinceNow:"), RELEASE_DELAY)
                        : this.distantFuture;
                var event = Mac.nextEvent(this.nsApp, until);
                if (event.equals(NULL)) continue;
                if (this.handle(event)) return;
                if (Mac.msgBool(this.window, sel("isVisible"))) {
                    this.frame();
                } else if (!Mac.msgBool(this.window, sel("isMiniaturized")) && !Mac.msgBool(this.nsApp, sel("isHidden"))) {
                    // Not on screen, not in the Dock and the app not hidden: the window was closed.
                    return;
                }
            } finally {
                Mac.run(Sym.objc_autoreleasePoolPop, pool);
            }
        }
    }

    /// Records pointer input and passes the event on to AppKit. Returns true to quit.
    private boolean handle(MemorySegment event) {
        switch ((int) Mac.msgLong(event, sel("type"))) {
            case KEY_DOWN -> {
                var flags = Mac.msgLong(event, sel("modifierFlags"));
                // Keys are not passed on: no view takes them yet, so AppKit would beep.
                return (flags & COMMAND) != 0 && Mac.msgShort(event, sel("keyCode")) == KEY_Q;
            }
            case KEY_UP -> {
                return false;
            }
            case LEFT_DOWN -> {
                this.pointer(Mac.msgPoint(event, sel("locationInWindow")));
                this.input.down = true;
                this.input.pressed = true;
            }
            case LEFT_UP -> {
                this.pointer(Mac.msgPoint(event, sel("locationInWindow")));
                this.input.down = false;
                this.input.released = true;
            }
            case MOVED, LEFT_DRAGGED -> this.pointer(Mac.msgPoint(event, sel("locationInWindow")));
            default -> {}
        }
        send(this.nsApp, sel("sendEvent:"), event);
        return false;
    }

    /// Takes a point in window coordinates, with y up from the bottom.
    private void pointer(Mac.Point point) {
        var contentHeight = Mac.msgRect(this.view, sel("bounds")).height();
        this.input.mouseX = (float) point.x();
        this.input.mouseY = (float) (contentHeight - point.y());
    }

    private void frame() {
        var bounds = Mac.msgRect(this.view, sel("bounds"));
        var scale = Mac.msgDouble(this.window, sel("backingScaleFactor"));
        int pw = (int) Math.round(bounds.width() * scale), ph = (int) Math.round(bounds.height() * scale);
        if (pw <= 0 || ph <= 0) return;
        var resized = pw != this.width || ph != this.height || scale != this.scale;
        if (resized) {
            this.width = pw;
            this.height = ph;
            this.scale = scale;
            this.presenter.resize(bounds, pw, ph, scale);
        }

        // Build until stable: a click changes state that widgets above it have already shown.
        for (var pass = 0; pass < MAX_PASSES; pass++) {
            this.ui.begin(this.input, (float) bounds.width(), (float) bounds.height());
            this.app.ui(this.ui);
            var changed = this.ui.end();
            this.input.consumeEdges();
            if (!changed) break;
        }
        var now = this.ui.commands();
        // Turning paint flashing off repaints everything, to clear the old tints.
        var full = resized || this.flashing && !this.ui.paintFlashing;
        this.flashing = this.ui.paintFlashing;
        var damage = full ? Region.of(new Surface.Clip(0, 0, this.width, this.height)) : this.damage(this.previous, now);
        if (damage.isEmpty()) return;

        var start = System.nanoTime();
        this.presenter.present(damage, (surface, repaint) -> {
            this.draw(now, surface, repaint);
            this.snapshot(surface);
        });
        this.previous = List.copyOf(now);
        this.ui.stats(new Stats(++this.frames, (System.nanoTime() - start) / 1e6, damage.area()));
    }

    private void draw(List<Cmd> cmds, Surface surface, Region region) {
        for (var clip : region.rects()) {
            surface.fill(clip, Ui.BG);
            for (var cmd : cmds) {
                if (clip.intersect(this.clip(cmd)).isEmpty()) continue;
                switch (cmd) {
                    case Cmd.Box(var x, var y, var w, var h, var radius, var fill, var border, var borderWidth) ->
                            surface.roundRect(x, y, w, h, radius, fill, border, borderWidth, clip);
                    case Cmd.Text(var x, _, _, _, var s, var size, var bold, var color, var baseline, _) ->
                            surface.text(this.text.line(s, size, bold), x, baseline, color, clip);
                }
            }
            if (this.ui.paintFlashing) {
                var hue = Integer.rotateLeft(0x00E0408F, (int) (this.frames % 3) * 8) & 0xFFFFFF;
                surface.tint(clip, 0x30000000 | hue);
            }
        }
    }

    private void snapshot(Surface surface) {
        if (SNAPSHOT == null) return;
        try {
            surface.writePng(Path.of(SNAPSHOT.replace("%d", Long.toString(this.frames + 1))));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// What changed since the last frame: where each changed command was and is now.
    private Region damage(List<Cmd> before, List<Cmd> now) {
        var region = new Region();
        if (before.size() != now.size()) {
            region.add(new Surface.Clip(0, 0, this.width, this.height));
            return region;
        }
        for (var i = 0; i < now.size(); i++) {
            Cmd a = before.get(i), b = now.get(i);
            if (same(a, b)) continue;
            region.add(this.clip(a));
            region.add(this.clip(b));
        }
        if (region.isEmpty()) return region;
        for (var i = 0; i < now.size(); i++) {
            if (now.get(i) instanceof Cmd.Text t && t.live()) {
                region.add(this.clip(before.get(i)));
                region.add(this.clip(t));
            }
        }
        return region;
    }

    /// Two commands are the same if they are equal, or if both are live texts.
    private static boolean same(Cmd a, Cmd b) {
        return a instanceof Cmd.Text ta && ta.live() && b instanceof Cmd.Text tb && tb.live() || a.equals(b);
    }

    /// Where `c` may draw, in physical pixels: its box, plus the overhang for text, plus a pixel
    /// for antialiasing.
    private Surface.Clip clip(Cmd c) {
        var pad = c instanceof Cmd.Text ? TEXT_OVERHANG : 0;
        return new Surface.Clip(
                Math.max(0, (int) Math.floor((c.x() - pad) * this.scale) - 1),
                Math.max(0, (int) Math.floor((c.y() - pad) * this.scale) - 1),
                Math.min(this.width, (int) Math.ceil((c.x() + c.w() + pad) * this.scale) + 1),
                Math.min(this.height, (int) Math.ceil((c.y() + c.h() + pad) * this.scale) + 1));
    }
}
