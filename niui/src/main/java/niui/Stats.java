package niui;

/// The last presented frame: how many frames so far, its draw time, and how many physical pixels it repainted.
public record Stats(long frames, double millis, long repainted) {
    public static final Stats NONE = new Stats(0, 0, 0);
}
