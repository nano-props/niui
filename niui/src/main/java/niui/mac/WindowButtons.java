package niui.mac;

import static niui.mac.Mac.NULL;
import static niui.mac.Mac.msg;
import static niui.mac.Mac.msgRect;
import static niui.mac.Mac.sel;
import static niui.mac.Mac.send;

import java.lang.foreign.MemorySegment;
import niui.Niui.TrafficLights;
import org.jspecify.annotations.Nullable;

/// Positions the AppKit controls inside a custom title bar, preserving their system spacing.
final class WindowButtons {
    private static final long FULL_SCREEN = 1L << 14;
    private record NativePlacement(double barHeight, double topInset, Mac.Rect[] buttons) {}

    private final MemorySegment window;
    private final TrafficLights position;
    private @Nullable NativePlacement nativePlacement;
    private boolean suspendedForFullScreen;

    WindowButtons(MemorySegment window, TrafficLights position) {
        this.window = window;
        this.position = position;
    }

    void place() {
        if (this.suspendedForFullScreen || (Mac.msgLong(this.window, sel("styleMask")) & FULL_SCREEN) != 0) return;
        var buttons = this.buttons();
        if (buttons == null) return;
        var bar = titlebar(buttons[0]);
        if (bar.equals(NULL)) return;
        var frame = msgRect(bar, sel("frame"));
        var height = msgRect(this.window, sel("frame")).height();
        if (this.nativePlacement == null) {
            this.nativePlacement = new NativePlacement(frame.height(), height - frame.y() - frame.height(), frames(buttons));
        }

        var barHeight = 2.0 * this.position.centerY();
        var desired = new Mac.Rect(frame.x(), height - barHeight, frame.width(), barHeight);
        if (!desired.equals(frame)) send(bar, sel("setFrame:"), desired);
        // The AppKit container may lay out the buttons again when its frame changes.
        var original = this.nativePlacement.buttons();
        var desiredLeft = this.position.left();
        for (var i = 0; i < buttons.length; i++) {
            var button = msgRect(buttons[i], sel("frame"));
            var x = desiredLeft + original[i].x() - original[0].x();
            var y = Math.round(this.position.centerY() - button.height() / 2);
            if (x != button.x() || y != button.y()) send(buttons[i], sel("setFrameOrigin:"), new Mac.Point(x, y));
        }
    }

    void willEnterFullScreen() {
        this.suspendedForFullScreen = true;
        var original = this.nativePlacement;
        this.nativePlacement = null;
        if (original == null) return;
        var buttons = this.buttons();
        if (buttons == null) return;
        var bar = titlebar(buttons[0]);
        if (!bar.equals(NULL)) {
            var frame = msgRect(bar, sel("frame"));
            var height = msgRect(this.window, sel("frame")).height();
            send(bar, sel("setFrame:"), new Mac.Rect(frame.x(), height - original.topInset() - original.barHeight(),
                    frame.width(), original.barHeight()));
        }
        for (var i = 0; i < buttons.length; i++) {
            var button = original.buttons()[i];
            send(buttons[i], sel("setFrameOrigin:"), new Mac.Point(button.x(), button.y()));
        }
    }

    void fullScreenTransitionEnded() {
        this.suspendedForFullScreen = false;
        this.place();
    }

    private MemorySegment @Nullable [] buttons() {
        var selector = sel("standardWindowButton:");
        var buttons = new MemorySegment[3];
        for (var i = 0; i < buttons.length; i++) {
            buttons[i] = Mac.msg(this.window, selector, (long) i);
            if (buttons[i].equals(NULL)) return null;
        }
        return buttons;
    }

    private static Mac.Rect[] frames(MemorySegment[] buttons) {
        var selector = sel("frame");
        return new Mac.Rect[] {msgRect(buttons[0], selector), msgRect(buttons[1], selector), msgRect(buttons[2], selector)};
    }

    private static MemorySegment titlebar(MemorySegment button) {
        for (var view = msg(button, sel("superview")); !view.equals(NULL); view = msg(view, sel("superview"))) {
            if (Mac.string(msg(view, sel("className"))).endsWith("TitlebarContainerView")) return view;
        }
        return NULL;
    }
}
