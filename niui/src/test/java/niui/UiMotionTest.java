package niui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class UiMotionTest extends UiTestSupport {
    @Test
    void animationUsesFrameTime() {
        var target = new double[] {0};
        var samples = new double[2];
        App app = ui -> {
            samples[0] = ui.animate("progress", target[0], new Motion(1, Motion.Easing.EASE_OUT));
            samples[1] = ui.spring("position", target[0], Spring.DEFAULT);
        };
        this.ui.buildAt(app, this.input, 200, 240, 0);
        assertFalse(this.ui.needsFrame(), "A stationary animation should wait for input");
        target[0] = 1;
        this.ui.buildAt(app, this.input, 200, 240, 100_000_000);
        assertTrue(this.ui.needsFrame(), "Changing the target should request animation frames");
        this.ui.buildAt(app, this.input, 200, 240, 600_000_000);
        assertEquals(0.75, samples[0], "The eased halfway point should be three quarters");
        assertTrue(samples[1] > 0.95 && samples[1] <= 1, "The critically damped spring should settle without overshoot");
        this.ui.buildAt(app, this.input, 200, 240, 1_200_000_000);
        assertTrue(samples[0] == 1 && samples[1] == 1 && !this.ui.needsFrame(),
                "Settled animations should stop requesting frames");
        this.ui.reducedMotion(true);
        target[0] = 0;
        this.ui.buildAt(app, this.input, 200, 240, 1_300_000_000);
        assertTrue(samples[0] == 0 && samples[1] == 0 && !this.ui.needsFrame(),
                "Reduced motion should apply the target at once");
    }

    @Test
    void motionDurationScalesWithDistanceAndRetargetsContinuously() {
        var target = new double[] {0};
        var value = new double[1];
        var motion = new Motion(1, Motion.Easing.LINEAR);
        App app = ui -> value[0] = ui.animate("position", target[0], motion);

        this.ui.buildAt(app, this.input, 200, 240, 0);
        target[0] = 0.25;
        this.ui.buildAt(app, this.input, 200, 240, 100_000_000);
        this.ui.buildAt(app, this.input, 200, 240, 225_000_000);
        assertEquals(0.125, value[0]);
        this.ui.buildAt(app, this.input, 200, 240, 350_000_000);
        assertEquals(0.25, value[0]);
        assertFalse(this.ui.needsFrame());

        target[0] = 1;
        this.ui.buildAt(app, this.input, 200, 240, 400_000_000);
        this.ui.buildAt(app, this.input, 200, 240, 525_000_000);
        assertEquals(0.375, value[0]);
        target[0] = 0.25;
        this.ui.buildAt(app, this.input, 200, 240, 525_000_000);
        assertEquals(0.375, value[0]);
        this.ui.buildAt(app, this.input, 200, 240, 650_000_000);
        assertEquals(0.25, value[0]);
        assertFalse(this.ui.needsFrame());
    }

    @Test
    void toastSleepsBetweenEntryAnimationAndExpiry() {
        var first = new boolean[] {true};
        App app = ui -> {
            if (first[0]) {
                ui.toast("Changes saved", Tone.SUCCESS);
                first[0] = false;
            }
        };
        assertTrue(this.ui.buildAt(app, this.input, 300, 240, 0));
        assertTrue(this.ui.needsFrame());
        assertTrue(this.ui.buildAt(app, this.input, 300, 240, 200_000_000));
        assertFalse(this.ui.needsFrame());
        assertEquals(2_800_000_000L, this.ui.nextWakeNanos());
        assertTrue(this.ui.commands().stream().anyMatch(c -> c instanceof Cmd.Text t && t.text().equals("Changes saved")));
        assertTrue(this.ui.buildAt(app, this.input, 300, 240, 2_800_000_000L));
        assertTrue(this.ui.needsFrame());
        assertTrue(this.ui.buildAt(app, this.input, 300, 240, 3_000_000_000L));
        assertFalse(this.ui.needsFrame());
        assertEquals(Long.MAX_VALUE, this.ui.nextWakeNanos());
        assertTrue(this.ui.commands().isEmpty());
    }

    @Test
    void cubicBezierSolvesTimeCoordinateAndAllowsOvershoot() {
        var diagonal = new Motion.CubicBezier(0.25, 0.25, 0.8, 0.8);
        assertEquals(0.4, diagonal.sample(0.4), 1e-6);
        var curve = new Motion.CubicBezier(0.2, 1.6, 0.4, 1.6);
        assertEquals(0, curve.sample(0));
        assertTrue(curve.sample(0.7) > 1);
        assertEquals(1, curve.sample(1));
    }
}
