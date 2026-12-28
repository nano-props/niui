package niui;

import java.util.Objects;

/// Timing for a transition across one unit. A duration of zero applies its target immediately.
/// @param seconds finite, nonnegative duration in seconds
/// @param easing curve mapping elapsed time to progress
public record Motion(double seconds, Curve easing) {
    public static final Motion QUICK = new Motion(0.16, Easing.EASE_OUT);
    static final Motion FEEDBACK = new Motion(0.12, Easing.EASE_OUT);

    /// Validates the duration and requires a curve.
    public Motion {
        if (!Double.isFinite(seconds) || seconds < 0) throw new IllegalArgumentException("Invalid duration");
        Objects.requireNonNull(easing);
    }

    /// Maps normalized time to the fraction of a transition completed.
    public sealed interface Curve permits Easing, CubicBezier {
        /// Evaluates the curve.
        /// @param progress elapsed fraction, clamped to the unit interval
        /// @return the interpolated fraction, which may overshoot
        double sample(double progress);
    }

    /// Built-in timing curves.
    public enum Easing implements Curve {
        /// Constant speed.
        LINEAR,
        /// Quadratic acceleration.
        EASE_IN,
        /// Quadratic deceleration.
        EASE_OUT,
        /// Quadratic acceleration followed by deceleration.
        EASE_IN_OUT;

        public double sample(double progress) {
            var t = Math.clamp(progress, 0, 1);
            var remaining = 1 - t;
            return switch (this) {
                case LINEAR -> t;
                case EASE_IN -> t * t;
                case EASE_OUT -> 1 - remaining * remaining;
                case EASE_IN_OUT -> t < 0.5 ? 2 * t * t : 1 - 2 * remaining * remaining;
            };
        }
    }

    /// A cubic Bézier in time/value coordinates. The value may overshoot.
    /// @param x1 first control point time
    /// @param y1 first control point value
    /// @param x2 second control point time
    /// @param y2 second control point value
    public record CubicBezier(double x1, double y1, double x2, double y2) implements Curve {
        /// Requires finite coordinates and clamps both time coordinates to the unit interval.
        public CubicBezier {
            if (!Double.isFinite(x1) || !Double.isFinite(x2) || !Double.isFinite(y1) || !Double.isFinite(y2)) {
                throw new IllegalArgumentException("Invalid curve control point");
            }
            x1 = Math.clamp(x1, 0, 1);
            x2 = Math.clamp(x2, 0, 1);
        }

        @Override
        public double sample(double progress) {
            var t = Math.clamp(progress, 0, 1);
            if (t == 0 || t == 1) return t;
            var s = t;
            for (var i = 0; i < 8; i++) {
                var error = coordinate(this.x1, this.x2, s) - t;
                if (Math.abs(error) < 1e-7) return coordinate(this.y1, this.y2, s);
                var r = 1 - s;
                var slope = 3 * r * r * this.x1 + 6 * r * s * (this.x2 - this.x1) + 3 * s * s * (1 - this.x2);
                if (slope < 1e-7) break;
                s -= error / slope;
                if (s < 0 || s > 1) break;
            }
            double low = 0, high = 1;
            for (var i = 0; i < 26; i++) {
                s = (low + high) / 2;
                if (coordinate(this.x1, this.x2, s) < t) low = s;
                else high = s;
            }
            return coordinate(this.y1, this.y2, (low + high) / 2);
        }

        private static double coordinate(double a, double b, double t) {
            var r = 1 - t;
            return 3 * r * t * (r * a + t * b) + t * t * t;
        }
    }
}
