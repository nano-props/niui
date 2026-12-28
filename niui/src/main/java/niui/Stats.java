package niui;

/// Rendering statistics for the last presented frame.
/// @param frames total frames presented
/// @param millis draw time in milliseconds
/// @param repainted physical pixels repainted in this frame
public record Stats(long frames, double millis, long repainted) {
    public static final Stats NONE = new Stats(0, 0, 0);
}
