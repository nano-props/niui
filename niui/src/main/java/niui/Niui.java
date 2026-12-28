package niui;

import java.util.Objects;
import niui.mac.MacWindow;

/// Opens an application window on macOS.
public final class Niui {
    private Niui() {}

    /// Initial and minimum content sizes are in logical pixels.
    public record WindowOptions(String title, int width, int height, int minWidth, int minHeight) {
        public WindowOptions {
            Objects.requireNonNull(title);
            if (width <= 0 || height <= 0 || minWidth < 0 || minHeight < 0 || minWidth > width || minHeight > height) {
                throw new IllegalArgumentException("Invalid window content size");
            }
        }
    }

    public static void run(WindowOptions options, App app) {
        if (!System.getProperty("os.name").equals("Mac OS X") || !System.getProperty("os.arch").equals("aarch64")) {
            throw new UnsupportedOperationException("niui requires macOS on Apple silicon");
        }
        MacWindow.run(Objects.requireNonNull(options), Objects.requireNonNull(app));
    }
}
