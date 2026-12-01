package dev.juicemod.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TweenTest {
    @Test
    void samplesTheSamePathAcrossFrameRates() {
        Tween oneStep = runningTween();
        oneStep.advance(0.4);
        for (int steps : new int[] {1, 12, 24, 58, 96}) {
            Tween sampled = runningTween();
            for (int i = 0; i < steps; i++) {
                sampled.advance(0.4 / steps);
            }
            assertEquals(oneStep.value(), sampled.value(), 1e-12);
            assertEquals(oneStep.velocity(), sampled.velocity(), 1e-12);
        }
    }

    @Test
    void interruptingKeepsTheCurrentPositionAndTangent() {
        Tween tween = runningTween();
        tween.advance(0.3);
        double position = tween.value();
        double velocity = tween.velocity();
        tween.retarget(-4, 0.2, Easings.EASE_OUT);
        assertEquals(position, tween.value());
        assertEquals(velocity, tween.velocity(), 1e-12);
        double dt = 1e-7;
        assertEquals(velocity, (tween.advance(dt) - position) / dt, 0.001);
        assertEquals(-4, tween.advance(0.2));
        assertTrue(tween.isAtRest());
        assertEquals(0, tween.velocity());
    }

    @Test
    void finishesExactlyAfterAStallAndSupportsImmediateUpdates() {
        Tween tween = runningTween();
        assertFalse(tween.isAtRest());
        assertEquals(0, tween.advance(0));
        assertEquals(2, tween.advance(Double.MAX_VALUE));
        assertTrue(tween.isAtRest());
        tween.retarget(1, 0, Easings.LINEAR);
        assertEquals(1, tween.advance(1e-10));
        assertTrue(tween.isAtRest());
    }

    @Test
    void preservesVelocityWhenInterruptingIntoAVerticalTangent() {
        Tween tween = runningTween();
        tween.advance(0.3);
        double position = tween.value();
        double velocity = tween.velocity();
        tween.retarget(-4, 0.2, Easings.cubicBezier(0, 0.5, 0, 1));
        assertEquals(velocity, tween.velocity(), 1e-12);
        double dt = 1e-12;
        assertEquals(velocity, (tween.advance(dt) - position) / dt, 0.02);
    }

    @Test
    void rejectsInvalidTimeAndTarget() {
        Tween tween = runningTween();
        assertThrows(IllegalArgumentException.class, () -> tween.advance(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> tween.retarget(1, -0.5, Easings.LINEAR));
        assertThrows(IllegalArgumentException.class, () -> tween.retarget(Double.NaN, 0.5, Easings.LINEAR));
        assertThrows(IllegalArgumentException.class,
                () -> tween.retarget(1, Double.POSITIVE_INFINITY, Easings.LINEAR));
        assertEquals(2, tween.target());
    }

    private static Tween runningTween() {
        Tween tween = new Tween(0);
        tween.retarget(2, 0.8, Easings.EASE_IN_OUT);
        return tween;
    }
}
