package niui.mac;

import static niui.mac.Mac.NULL;
import static niui.mac.Mac.cls;
import static niui.mac.Mac.msg;
import static niui.mac.Mac.send;
import static niui.mac.Mac.sel;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.foreign.MemorySegment;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import niui.App;
import niui.Cmd;
import niui.Input;
import niui.Niui.Appearance;
import niui.Niui.WindowOptions;
import niui.Niui.WindowStyle;
import niui.Stats;
import niui.Theme;
import niui.Ui;
import org.jspecify.annotations.Nullable;

/// A Cocoa window driven by its own event loop: wait for an event, pass it to AppKit, build the
/// interface, and present only what changed. Waiting blocks, so an idle window does no work.
public final class MacWindow {
    private static final long TITLED = 1, CLOSABLE = 2, MINIATURIZABLE = 4, RESIZABLE = 8;
    private static final long FULL_SIZE_CONTENT = 1L << 15;
    private static final long HIDE_TITLE = 1, SIDEBAR_MATERIAL = 7;
    private static final long VIEW_WIDTH_AND_HEIGHT_SIZABLE = 2 | 16;
    private static final int LEFT_DOWN = 1, LEFT_UP = 2, RIGHT_DOWN = 3, MOVED = 5, LEFT_DRAGGED = 6;
    private static final int KEY_DOWN = 10, KEY_UP = 11;
    private static final int ENTERED = 8, EXITED = 9;
    private static final int SCROLL_WHEEL = 22;
    private static final long SHIFT = 1L << 17, CONTROL = 1L << 18, OPTION = 1L << 19, COMMAND = 1L << 20;
    /// How soon to look again at surfaces the compositor still held, to make them purgeable.
    private static final double RELEASE_DELAY = 0.1;
    /// The frame interval when the window is on no screen, or its screen gives no refresh rate.
    private static final long DEFAULT_FRAME_INTERVAL = 1_000_000_000L / 60;
    /// Writes each presented frame to this PNG path. `%d` in it becomes the frame number.
    private static final @Nullable String SNAPSHOT = System.getenv("NIUI_SNAPSHOT");

    private final App app;
    private final MacText text;
    private @Nullable Rasterizer rasterizer;
    private final Ui ui;
    private final Input input = new Input();
    private final MemorySegment nsApp, window, view, distantFuture, workspace;
    private final Presenter presenter;
    private final @Nullable WindowButtons windowButtons;
    private int width, height;
    private double scale;
    private List<Cmd> previous = List.of();
    private long frames;
    private boolean flashing;
    private boolean fullPaint, pendingPresent;
    /// The pointer moved without a button or a drag; the next frame on the refresh shows it.
    private boolean hoverPending;
    private boolean drawing;
    private long nextFrame;
    private Theme theme = Theme.LIGHT;
    private Appearance nativeAppearance = Appearance.SYSTEM;

    /// Runs the macOS event loop on the main thread until the window closes or the user quits.
    /// Call this from the main thread. When running on the JVM, start it with `-XstartOnFirstThread`.
    /// @param options window title and content sizes
    /// @param app application that builds each frame
    public static void run(WindowOptions options, App app) {
        if (!Mac.onMainThread()) {
            throw new IllegalStateException("AppKit needs the main thread: run the JVM with -XstartOnFirstThread");
        }
        var pool = Mac.call(Sym.objc_autoreleasePoolPush);
        try (var text = new MacText()) {
            var nsApp = MacApplication.start();
            var material = options.style() == WindowStyle.MATERIAL;
            var window = Mac.initWindow(msg(cls("NSWindow"), sel("alloc")), options.width(), options.height(),
                    TITLED | CLOSABLE | MINIATURIZABLE | RESIZABLE | (material ? FULL_SIZE_CONTENT : 0));
            if (window.equals(NULL)) throw new IllegalStateException("Could not create the AppKit window");
            send(window, sel("setReleasedWhenClosed:"), false);
            try {
                new MacWindow(options, app, text, nsApp, window, material).show();
            } finally {
                try {
                    send(window, sel("close"));
                } finally {
                    send(window, sel("release"));
                }
            }
        } finally {
            Mac.run(Sym.objc_autoreleasePoolPop, pool);
        }
    }

    private MacWindow(WindowOptions options, App app, MacText text,
            MemorySegment nsApp, MemorySegment window, boolean material) {
        this.app = app;
        this.text = text;
        this.ui = new Ui(text);
        this.input.clipboard = new MacClipboard();
        this.nsApp = nsApp;
        this.window = window;
        this.windowButtons = options.trafficLights() == null ? null : new WindowButtons(window, options.trafficLights());
        this.workspace = msg(cls("NSWorkspace"), sel("sharedWorkspace"));
        if (options.minWidth() > 0 || options.minHeight() > 0) {
            Mac.setContentMinSize(this.window, options.minWidth(), options.minHeight());
        }
        send(this.window, sel("setTitle:"), Mac.nsString(options.title()));
        send(this.window, sel("setAcceptsMouseMovedEvents:"), true);
        send(this.window, sel("center"));
        this.view = material ? materialCanvas(this.window) : msg(this.window, sel("contentView"));
        send(this.view, sel("setWantsLayer:"), true);
        Mac.trackPointer(this.view);
        this.distantFuture = msg(cls("NSDate"), sel("distantFuture"));
        this.presenter = new Presenter(this.view, !material);
    }

    private static MemorySegment materialCanvas(MemorySegment window) {
        send(window, sel("setTitleVisibility:"), HIDE_TITLE);
        send(window, sel("setTitlebarAppearsTransparent:"), true);
        var material = msg(cls("NSVisualEffectView"), sel("new"));
        try {
            send(material, sel("setMaterial:"), SIDEBAR_MATERIAL);
            send(window, sel("setContentView:"), material);
            var canvas = msg(cls("NSView"), sel("new"));
            try {
                send(canvas, sel("setFrame:"), Mac.msgRect(material, sel("bounds")));
                send(canvas, sel("setAutoresizingMask:"), VIEW_WIDTH_AND_HEIGHT_SIZABLE);
                send(material, sel("addSubview:"), canvas);
                return canvas;
            } finally {
                send(canvas, sel("release"));
            }
        } finally {
            send(material, sel("release"));
        }
    }

    private void show() {
        try (this.presenter; var delegate = new WindowDelegate(this.window, this::resizeFrame, this.windowButtons)) {
            send(this.window, sel("makeKeyAndOrderFront:"), NULL);
            send(this.nsApp, sel("activateIgnoringOtherApps:"), true);
            movePointer(this.input, Mac.msgPoint(this.window, sel("mouseLocationOutsideOfEventStream")),
                    Mac.msgRect(this.view, sel("bounds")).height());
            this.loop(delegate);
        }
    }

    private void loop(WindowDelegate delegate) {
        this.frame();
        while (true) {
            var pool = Mac.call(Sym.objc_autoreleasePoolPush);
            try {
                // Wait for the next event; if the compositor still holds a surface, also wake
                // shortly to make it purgeable.
                var releasePending = this.presenter.releaseIdle();
                var frameAt = this.ui.nextWakeNanos();
                if (this.needsFrame()) frameAt = Math.min(frameAt, this.nextFrame);
                // A window that cannot be seen, such as one covered by other windows, draws again
                // when it can.
                if (frameAt != Long.MAX_VALUE && !WindowDelegate.visible(this.window)) frameAt = Long.MAX_VALUE;
                var delay = frameAt == Long.MAX_VALUE ? Double.POSITIVE_INFINITY
                        : Math.max(0, frameAt - System.nanoTime()) / 1e9;
                if (releasePending) delay = Math.min(delay, RELEASE_DELAY);
                var until = Double.isFinite(delay)
                        ? msg(cls("NSDate"), sel("dateWithTimeIntervalSinceNow:"), delay)
                        : this.distantFuture;
                var event = Mac.nextEvent(this.nsApp, until);
                delegate.checkFailure();
                var immediate = !event.equals(NULL) && this.handle(event);
                if (MacApplication.takeQuitRequest()) return;
                if (!immediate && (frameAt == Long.MAX_VALUE || System.nanoTime() - frameAt < 0)) continue;
                delegate.checkFailure();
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

    /// Records widget input and forwards AppKit's pointer and window events. Key and pointer events for
    /// another window, such as the About panel, go to AppKit. Returns whether to draw a frame at
    /// once: pointer moves without a button wait for the next frame on the display's refresh, so
    /// that a fast mouse does not build the interface for each of its events.
    private boolean handle(MemorySegment event) {
        var type = (int) Mac.msgLong(event, sel("type"));
        var immediate = true;
        switch (type) {
            case KEY_DOWN -> {
                if (!Mac.msgBool(this.window, sel("isKeyWindow"))) break;
                var flags = readModifiers(this.input, event);
                this.input.repeat = Mac.msgBool(event, sel("isARepeat"));
                if ((flags & COMMAND) != 0) {
                    // The menu bar takes its shortcuts first, as AppKit would before the content.
                    if (Mac.msgBool(msg(this.nsApp, sel("mainMenu")), sel("performKeyEquivalent:"), event)) return true;
                    var command = Mac.string(msg(event, sel("charactersIgnoringModifiers")));
                    this.input.key = switch (command.toLowerCase(java.util.Locale.ROOT)) {
                        case "a" -> Input.Key.SELECT_ALL;
                        case "c" -> Input.Key.COPY;
                        case "x" -> Input.Key.CUT;
                        case "v" -> Input.Key.PASTE;
                        default -> null;
                    };
                } else if ((flags & CONTROL) == 0) {
                    var code = Mac.msgShort(event, sel("keyCode"));
                    if ((flags & OPTION) == 0) this.input.key = key(code);
                    if (this.input.key == null || this.input.key == Input.Key.SPACE) {
                        this.input.text = Mac.string(msg(event, sel("characters")));
                    }
                }
                return true;
            }
            case KEY_UP -> {
                if (Mac.msgBool(this.window, sel("isKeyWindow"))) return true;
            }
            case LEFT_DOWN, LEFT_UP, RIGHT_DOWN, LEFT_DRAGGED, MOVED, ENTERED, EXITED, SCROLL_WHEEL -> {
                if (!readPointer(this.input, this.window, event, type,
                        Mac.msgRect(this.view, sel("bounds")).height())) break;
                if (type == MOVED || type == ENTERED || type == EXITED) {
                    this.hoverPending = true;
                    immediate = false;
                }
            }
            default -> {}
        }
        send(this.nsApp, sel("sendEvent:"), event);
        return immediate;
    }

    private static Input.@Nullable Key key(int code) {
        return switch (code) {
            case 48 -> Input.Key.TAB;
            case 49 -> Input.Key.SPACE;
            case 36, 76 -> Input.Key.ENTER;
            case 53 -> Input.Key.ESCAPE;
            case 123 -> Input.Key.LEFT;
            case 124 -> Input.Key.RIGHT;
            case 125 -> Input.Key.DOWN;
            case 126 -> Input.Key.UP;
            case 115 -> Input.Key.HOME;
            case 119 -> Input.Key.END;
            case 51 -> Input.Key.BACKSPACE;
            case 117 -> Input.Key.DELETE;
            default -> null;
        };
    }

    private static long readModifiers(Input input, MemorySegment event) {
        var flags = Mac.msgLong(event, sel("modifierFlags"));
        input.shift = (flags & SHIFT) != 0;
        return flags;
    }

    /// Ignore other windows before reading coordinates relative to their content.
    static boolean readPointer(Input input, MemorySegment window, MemorySegment event, int type, double contentHeight) {
        if (!msg(event, sel("window")).equals(window)) return false;
        var flags = readModifiers(input, event);
        movePointer(input, Mac.msgPoint(event, sel("locationInWindow")), contentHeight);
        switch (type) {
            case EXITED -> {
                if (!input.down) movePointer(input, new Mac.Point(-1, contentHeight + 1), contentHeight);
            }
            case LEFT_DOWN -> {
                if ((flags & CONTROL) != 0) input.secondaryPressed = true;
                else {
                    input.down = true;
                    input.pressed = true;
                }
            }
            case RIGHT_DOWN -> input.secondaryPressed = true;
            case LEFT_UP -> {
                input.released = input.down;
                input.down = false;
            }
            case LEFT_DRAGGED -> input.dragged = input.down;
            case SCROLL_WHEEL -> {
                var unit = Mac.msgBool(event, sel("hasPreciseScrollingDeltas")) ? 1 : 16;
                input.scrollY += Mac.msgDouble(event, sel("scrollingDeltaY")) * unit;
            }
            default -> {}
        }
        return true;
    }

    /// Takes a point in window coordinates, with y up from the bottom.
    private static void movePointer(Input input, Mac.Point point, double contentHeight) {
        input.mouseX = (float) point.x();
        input.mouseY = (float) (contentHeight - point.y());
    }

    private boolean needsFrame() {
        return this.pendingPresent || this.hoverPending || this.ui.needsFrame();
    }

    private void frame() {
        if (this.drawing) return;
        this.drawing = true;
        try {
            this.drawFrame();
        } finally {
            this.drawing = false;
        }
    }

    private void resizeFrame() {
        if (this.drawing || !Mac.msgBool(this.window, sel("isVisible"))) return;
        if (Mac.msgBool(this.window, sel("inLiveResize"))) {
            // Cocoa owns the drag; the content must not treat it as a widget gesture.
            this.input.consumeEdges();
            this.input.down = false;
            movePointer(this.input, Mac.msgPoint(this.window, sel("mouseLocationOutsideOfEventStream")),
                    Mac.msgRect(this.view, sel("bounds")).height());
        }
        this.frame();
    }

    private void drawFrame() {
        var nowNanos = System.nanoTime();
        var interval = this.frameInterval();
        if (!this.needsFrame()) {
            this.nextFrame = nowNanos + interval;
        } else {
            var elapsed = nowNanos - this.nextFrame;
            if (elapsed >= 0) this.nextFrame += (elapsed / interval + 1) * interval;
        }
        // This frame reads the pointer where it is now.
        this.hoverPending = false;
        var bounds = Mac.msgRect(this.view, sel("bounds"));
        var scale = Mac.msgDouble(this.window, sel("backingScaleFactor"));
        int pw = (int) Math.round(bounds.width() * scale), ph = (int) Math.round(bounds.height() * scale);
        if (pw <= 0 || ph <= 0) return;
        var resized = pw != this.width || ph != this.height || scale != this.scale;
        if (resized) {
            this.width = pw;
            this.height = ph;
            this.scale = scale;
            this.rasterizer = new Rasterizer(this.text, pw, ph, scale);
            this.presenter.resize(bounds, pw, ph, scale);
            this.fullPaint = true;
        }

        this.ui.reducedMotion(Mac.msgBool(this.workspace, sel("accessibilityDisplayShouldReduceMotion")));
        var appearance = msg(this.nsApp, sel("effectiveAppearance"));
        this.ui.darkAppearance(Mac.string(msg(appearance, sel("name"))).contains("Dark"));
        this.ui.build(this.app, this.input, (float) bounds.width(), (float) bounds.height());
        this.updateAppearance();
        if (this.windowButtons != null) this.windowButtons.place();
        var now = this.ui.commands();
        // Turning paint flashing off repaints everything, to clear the old tints.
        var nextTheme = this.ui.theme();
        var nextFlashing = this.ui.highlightRepaints();
        var full = this.fullPaint || !nextTheme.equals(this.theme) || this.flashing && !nextFlashing;
        var rasterizer = Objects.requireNonNull(this.rasterizer);
        var damage = full ? Region.of(rasterizer.viewport()) : rasterizer.damage(this.previous, now);
        if (damage.isEmpty()) {
            this.pendingPresent = false;
            return;
        }

        var start = System.nanoTime();
        var tint = nextFlashing
                ? 0x30000000 | (Integer.rotateLeft(0x00E0408F, (int) (this.frames % 3) * 8) & 0xFFFFFF)
                : 0;
        this.pendingPresent = !this.presenter.present(damage, (surface, repaint) -> {
            rasterizer.draw(now, surface, repaint, nextTheme.background(), tint);
            this.snapshot(surface);
        });
        if (this.pendingPresent) return;
        this.fullPaint = false;
        this.theme = nextTheme;
        this.flashing = nextFlashing;
        this.previous = List.copyOf(now);
        this.ui.stats(new Stats(++this.frames, (System.nanoTime() - start) / 1e6, damage.area()));
    }

    /// The refresh interval of the screen the window is on, such as 120 Hz on a ProMotion display.
    private long frameInterval() {
        var screen = msg(this.window, sel("screen"));
        var rate = sel("maximumFramesPerSecond");
        // macOS before 12 has no rate.
        var fps = screen.equals(NULL) || !Mac.msgBool(screen, sel("respondsToSelector:"), rate) ? 0
                : Mac.msgLong(screen, rate);
        return fps > 0 ? 1_000_000_000L / fps : DEFAULT_FRAME_INTERVAL;
    }

    private void updateAppearance() {
        var next = this.ui.appearance();
        if (next == this.nativeAppearance) return;
        var name = switch (next) {
            case SYSTEM -> null;
            case LIGHT -> "NSAppearanceNameAqua";
            case DARK -> "NSAppearanceNameDarkAqua";
        };
        var appearance = name == null ? NULL : msg(cls("NSAppearance"), sel("appearanceNamed:"), Mac.nsString(name));
        send(this.window, sel("setAppearance:"), appearance);
        this.nativeAppearance = next;
    }

    private void snapshot(Surface surface) {
        if (SNAPSHOT == null) return;
        try {
            surface.writePng(Path.of(SNAPSHOT.replace("%d", Long.toString(this.frames + 1))));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
