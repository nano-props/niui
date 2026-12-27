package niui;

/// Plain-text access to the host clipboard.
public interface Clipboard {
    String readText();
    boolean writeText(String text);
}
