package niui;

/// A damped spring with its natural frequency in radians per second.
/// @param frequency positive natural angular frequency
/// @param damping positive damping ratio, with 1 giving critical damping
public record Spring(double frequency, double damping) {
    public static final Spring DEFAULT = new Spring(25, 1);

    /// Requires both parameters to be positive and finite.
    public Spring {
        if (!Double.isFinite(frequency) || frequency <= 0 || !Double.isFinite(damping) || damping <= 0) {
            throw new IllegalArgumentException("Spring frequency and damping must be positive and finite");
        }
    }

    record Sample(double value, double velocity) {}

    Sample sample(double from, double velocity, double target, double time) {
        if (time <= 0) return new Sample(from, velocity);
        var displacement = from - target;
        var omega = this.frequency;
        var decayRate = omega * this.damping;
        double position, speed;
        if (Math.abs(this.damping - 1) < 0.001) {
            var linear = velocity + omega * displacement;
            var decay = Math.exp(-omega * time);
            position = (displacement + linear * time) * decay;
            speed = (velocity - omega * linear * time) * decay;
        } else if (this.damping < 1) {
            var oscillation = omega * Math.sqrt(1 - this.damping * this.damping);
            var coefficient = (velocity + decayRate * displacement) / oscillation;
            var cos = Math.cos(oscillation * time);
            var sin = Math.sin(oscillation * time);
            var decay = Math.exp(-decayRate * time);
            var wave = displacement * cos + coefficient * sin;
            position = decay * wave;
            speed = decay * (oscillation * (-displacement * sin + coefficient * cos) - decayRate * wave);
        } else {
            var root = Math.sqrt(this.damping * this.damping - 1);
            var slow = -omega / (this.damping + root);
            var fast = -omega * (this.damping + root);
            var slowWeight = (velocity - fast * displacement) / (slow - fast);
            var a = slowWeight * Math.exp(slow * time);
            var b = (displacement - slowWeight) * Math.exp(fast * time);
            position = a + b;
            speed = slow * a + fast * b;
        }
        var value = target + position;
        return Double.isFinite(value) && Double.isFinite(speed)
                ? new Sample(value, speed) : new Sample(target, 0);
    }
}
