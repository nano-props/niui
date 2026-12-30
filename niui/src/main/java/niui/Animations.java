package niui;

import java.util.HashMap;
import java.util.Map;

/// Samples all animations in a frame against the same monotonic clock.
final class Animations {
    private record Transition(double from, double target, long start, Motion motion, long seen) {
        double fraction(long now) {
            var distance = Math.abs(this.target - this.from);
            if (distance == 0 || this.motion.seconds() == 0) return 1;
            return Math.clamp((now - this.start) / 1e9 / this.motion.seconds() / distance, 0, 1);
        }

        double value(long now) {
            var t = this.motion.easing().sample(this.fraction(now));
            return this.from * (1 - t) + this.target * t;
        }
    }

    private record SpringTrack(double from, double velocity, double target, long start, Spring spring, long seen) {
        Spring.Sample at(long now) {
            return this.spring.sample(this.from, this.velocity, this.target, (now - this.start) / 1e9);
        }
    }

    private final Map<Object, Transition> transitions = new HashMap<>();
    private final Map<Object, SpringTrack> springs = new HashMap<>();
    private long now, pass, wake = Long.MAX_VALUE;
    private boolean needsFrame, reduced;

    void frame(long now, boolean reduced) {
        this.now = now;
        this.reduced = reduced;
    }

    void begin() {
        this.pass++;
        this.needsFrame = false;
        this.wake = Long.MAX_VALUE;
    }

    void endFrame() {
        this.transitions.values().removeIf(transition -> transition.seen() != this.pass);
        this.springs.values().removeIf(transition -> transition.seen() != this.pass);
    }

    double animate(Object key, double target, Motion motion) {
        if (!Double.isFinite(target)) throw new IllegalArgumentException("Invalid animation target");
        var current = this.transitions.get(key);
        if (current == null || this.reduced || motion.seconds() == 0) {
            this.transitions.put(key, new Transition(target, target, this.now, motion, this.pass));
            return target;
        }
        if (current.target() != target) {
            var from = current.from() == current.target() ? current.target() : current.value(this.now);
            current = new Transition(from, target, this.now, motion, this.pass);
        } else {
            current = new Transition(current.from(), target, current.start(), current.motion(), this.pass);
        }
        this.transitions.put(key, current);
        if (current.from() == target || current.fraction(this.now) >= 1) return target;
        this.needsFrame = true;
        return current.value(this.now);
    }

    /// Drops the entry when the effect is off and has reached its endpoint.
    double fade(Object key, boolean on, Motion motion) {
        if (!this.transitions.containsKey(key)) {
            if (!on) return 0;
            this.animate(key, 0, motion);
        }
        var value = this.animate(key, on ? 1 : 0, motion);
        if (!on && value == 0) this.transitions.remove(key);
        return value;
    }

    double spring(Object key, double target, Spring spring) {
        if (!Double.isFinite(target)) throw new IllegalArgumentException("Invalid spring target");
        var current = this.springs.get(key);
        if (current == null || this.reduced) {
            this.springs.put(key, new SpringTrack(target, 0, target, this.now, spring, this.pass));
            return target;
        }
        var value = current.at(this.now);
        if (current.target() != target || !current.spring().equals(spring)) {
            current = new SpringTrack(value.value(), value.velocity(), target, this.now, spring, this.pass);
        } else {
            current = new SpringTrack(current.from(), current.velocity(), target, current.start(), spring, this.pass);
        }
        if (Math.abs(value.value() - target) < 0.0001 && Math.abs(value.velocity()) < 0.001) {
            this.springs.put(key, new SpringTrack(target, 0, target, this.now, spring, this.pass));
            return target;
        }
        this.springs.put(key, current);
        this.needsFrame = true;
        return value.value();
    }

    double phase(double seconds) {
        if (this.reduced) return 0;
        this.needsFrame = true;
        return ((this.now / 1e9 % seconds) + seconds) % seconds / seconds;
    }

    /// The step of a cycle of `seconds` split into `steps`. Asks for a frame when the next step
    /// starts, not on every refresh.
    int step(double seconds, int steps) {
        if (this.reduced) return 0;
        var cycle = Math.round(seconds * 1e9);
        var position = Math.floorMod(this.now, cycle);
        var step = position * steps / cycle;
        this.wakeAt(this.now - position + Math.ceilDiv((step + 1) * cycle, steps));
        return (int) step;
    }

    boolean needsFrame() { return this.needsFrame; }

    long now() { return this.now; }

    void wakeAt(long time) { this.wake = Math.min(this.wake, time); }

    long nextWake() { return this.wake; }
}
