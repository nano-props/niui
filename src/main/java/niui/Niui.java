package niui;

import niui.mac.MacWindow;

/// Entry point: opens a window and runs `app` until the window closes.
public final class Niui {
    private Niui() {}

    public static void run(String title, int width, int height, App app) {
        MacWindow.run(title, width, height, app);
    }
}
