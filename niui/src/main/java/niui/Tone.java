package niui;

/// Semantic color for feedback and status.
public enum Tone {
    /// General status.
    NEUTRAL,
    /// Informational message.
    INFO,
    /// Successful completion.
    SUCCESS,
    /// A condition needing attention.
    WARNING,
    /// An error or destructive action.
    DANGER;

    int foreground(Theme theme) {
        var dark = (theme.background() >> 16 & 255) < 128;
        return switch (this) {
            case NEUTRAL -> theme.text();
            case INFO -> dark ? 0xFF9AB6FF : 0xFF244AAE;
            case SUCCESS -> dark ? 0xFF8EDDB0 : 0xFF206945;
            case WARNING -> dark ? 0xFFF4CB83 : 0xFF845213;
            case DANGER -> dark ? 0xFFFFA8AB : 0xFFA32432;
        };
    }

    int background(Theme theme) {
        var dark = (theme.background() >> 16 & 255) < 128;
        return switch (this) {
            case NEUTRAL -> theme.hover();
            case INFO -> theme.selection();
            case SUCCESS -> dark ? 0xFF213D34 : 0xFFE2F4E9;
            case WARNING -> dark ? 0xFF493A28 : 0xFFFFF0D3;
            case DANGER -> dark ? 0xFF4C3038 : 0xFFFFE7E8;
        };
    }
}
