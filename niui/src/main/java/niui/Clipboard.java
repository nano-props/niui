package niui;

import org.jspecify.annotations.Nullable;

/// Plain-text access to the host clipboard.
public interface Clipboard {
    /// {@return plain text from the clipboard, or `null` if unavailable}
    @Nullable String readText();
    /// Replaces the clipboard contents.
    /// @param text plain text to copy
    /// @return whether the host accepted the text
    boolean writeText(String text);
}
