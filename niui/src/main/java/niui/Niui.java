package niui;

import java.util.Objects;
import niui.mac.MacWindow;
import org.jspecify.annotations.Nullable;

/// Opens an application window on macOS.
public final class Niui {
    private Niui() {}

    /// Appearance of the native window and its material.
    public enum Appearance {
        /// Follow the system setting.
        SYSTEM,
        /// Use the light system appearance.
        LIGHT,
        /// Use the dark system appearance.
        DARK
    }

    /// Controls how the content is framed by the native window.
    public enum WindowStyle {
        /// A standard title bar above the content.
        TITLED,
        /// Full-size content under the traffic lights, with a native material behind translucent pixels.
        MATERIAL
    }

    /// Position of the native window buttons in a material window, in logical pixels.
    /// @param left distance from the window's left edge to the close button
    /// @param centerY vertical center of the buttons measured from the window's top edge
    public record TrafficLights(int left, int centerY) {
        /// Requires a nonnegative left inset and a positive vertical center.
        public TrafficLights {
            if (left < 0 || centerY <= 0) throw new IllegalArgumentException("Invalid window button position");
        }
    }

    /// Initial and minimum content sizes are in logical pixels.
    /// @param title window title
    /// @param width initial width
    /// @param height initial height
    /// @param minWidth minimum width
    /// @param minHeight minimum height
    /// @param style window framing and backdrop
    /// @param trafficLights optional position for native buttons in a material window
    public record WindowOptions(String title, int width, int height, int minWidth, int minHeight, WindowStyle style,
                                @Nullable TrafficLights trafficLights) {
        /// Uses the system's default window button placement.
        /// @param title window title
        /// @param width initial content width
        /// @param height initial content height
        /// @param minWidth minimum content width
        /// @param minHeight minimum content height
        /// @param style window framing and backdrop
        public WindowOptions(String title, int width, int height, int minWidth, int minHeight, WindowStyle style) {
            this(title, width, height, minWidth, minHeight, style, null);
        }

        /// Requires positive initial sizes and nonnegative minimum sizes within those bounds.
        public WindowOptions {
            Objects.requireNonNull(title);
            Objects.requireNonNull(style);
            if (width <= 0 || height <= 0 || minWidth < 0 || minHeight < 0 || minWidth > width || minHeight > height) {
                throw new IllegalArgumentException("Invalid window content size");
            }
            if (trafficLights != null && style != WindowStyle.MATERIAL) {
                throw new IllegalArgumentException("Custom window buttons require the material window style");
            }
        }
    }

    /// Runs the macOS event loop on the main thread until the window closes or the user quits with
    /// the Quit menu item, Command-Q or the Dock.
    /// Call this from the main thread. When running on the JVM, start it with `-XstartOnFirstThread`.
    /// @param options window title and content sizes
    /// @param app application that builds each frame
    /// @throws UnsupportedOperationException if the host is not an Apple silicon Mac
    /// @throws IllegalStateException if called off the main thread or window creation fails
    public static void run(WindowOptions options, App app) {
        if (!System.getProperty("os.name").equals("Mac OS X") || !System.getProperty("os.arch").equals("aarch64")) {
            throw new UnsupportedOperationException("niui requires macOS on Apple silicon");
        }
        MacWindow.run(Objects.requireNonNull(options), Objects.requireNonNull(app));
    }
}
