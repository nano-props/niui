package niui;

/// Measures text for layout. The platform implements it.
public interface Fonts {
    record Metrics(float width, float ascent, float descent) {
        public float height() { return this.ascent + this.descent; }
    }

    Metrics measure(String text, float size, boolean bold);
}
