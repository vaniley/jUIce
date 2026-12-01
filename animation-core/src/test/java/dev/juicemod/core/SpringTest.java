package dev.juicemod.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class SpringTest {
    @Test
    void followsCriticalClosedForm() {
        Spring spring = movingSpring();
        double omega = 18;
        double t = 0.075;
        assertEquals(1 - (1 + omega * t) * Math.exp(-omega * t), spring.advance(t, omega, 1), 1e-12);
        assertEquals(omega * omega * t * Math.exp(-omega * t), spring.velocity(), 1e-12);
    }

    @Test
    void approachesTheCriticalSolutionFromBothSides() {
        double expected = movingSpring().advance(0.1, 21, 1);
        assertEquals(expected, movingSpring().advance(0.1, 21, Math.nextDown(1d)), 1e-12);
        assertEquals(expected, movingSpring().advance(0.1, 21, Math.nextUp(1d)), 1e-12);
    }

    @Test
    void canOvershootOnlyWhenConfiguredForAnElasticResponseFromRest() {
        assertTrue(movingSpring().advance(0.2, 20, 0.45) > 1);
        for (double damping : new double[] {1, 1.1, 3, 10}) {
            Spring spring = movingSpring();
            double previous = 0;
            for (int step = 0; step < 300; step++) {
                double current = spring.advance(0.01, 20, damping);
                assertTrue(previous <= current && current <= 1);
                previous = current;
            }
        }
    }

    @Test
    void framePartitionDoesNotChangeTheSolution() {
        for (double damping : new double[] {0.72, 1, 1.65}) {
            Spring reference = movingSpring();
            reference.advance(0.2, 20, damping);
            for (int steps : new int[] {3, 6, 12, 29, 48, 96}) {
                Spring sampled = movingSpring();
                for (int i = 0; i < steps; i++) {
                    sampled.advance(0.2 / steps, 20, damping);
                }
                assertEquals(reference.value(), sampled.value(), 1e-12);
                assertEquals(reference.velocity(), sampled.velocity(), 1e-12);
            }
        }
    }

    @Test
    void retargetingPreservesPositionAndSpeed() {
        Spring spring = movingSpring();
        spring.advance(0.04, 25, 0.75);
        double position = spring.value();
        double velocity = spring.velocity();
        spring.setTarget(-1);
        assertEquals(-1, spring.target());
        assertEquals(position, spring.value());
        assertEquals(velocity, spring.velocity());
        double dt = 1e-7;
        assertEquals(velocity, (spring.advance(dt, 25, 0.75) - position) / dt, 0.001);
        spring.advance(10, 25, 0.75);
        assertEquals(-1, spring.value());
        assertTrue(spring.isAtRest());
    }

    @Test
    void handlesTinyAndExtremelyLargeSteps() {
        for (double damping : new double[] {0.001, 0.75, 1, 1.1, 10}) {
            Spring spring = movingSpring();
            assertEquals(0, spring.advance(Double.MIN_VALUE, 1000, damping));
            double tiny = spring.advance(1e-8, 1000, damping);
            assertTrue(tiny > 0 && tiny < 1e-8);
            assertEquals(1, spring.advance(Double.MAX_VALUE, 1000, damping));
            assertEquals(0, spring.velocity());
            assertTrue(spring.isAtRest());
        }
    }

    @Test
    void restsAtTheExactTargetAndCanRestart() {
        Spring spring = movingSpring();
        assertFalse(spring.isAtRest());
        for (int i = 0; i < 250 && !spring.isAtRest(); i++) {
            spring.advance(1d / 240, 35, 0.75);
        }
        assertTrue(spring.isAtRest());
        assertEquals(1, spring.value());
        spring.setTarget(2);
        assertFalse(spring.isAtRest());
        spring.snap(3);
        assertEquals(3, spring.advance(0.5, 35, 0.75));
        assertEquals(3, spring.target());
        assertTrue(spring.isAtRest());
    }

    @Test
    void rejectsInvalidInputWithoutMutatingState() {
        Spring spring = movingSpring();
        assertThrows(IllegalArgumentException.class, () -> new Spring(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> spring.snap(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> spring.advance(-0.2, 20, 1));
        assertThrows(IllegalArgumentException.class, () -> spring.advance(Double.POSITIVE_INFINITY, 20, 1));
        assertThrows(IllegalArgumentException.class, () -> spring.advance(0.1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> spring.advance(0.1, 20, Double.NaN));
        assertEquals(0, spring.value());
        assertEquals(1, spring.target());
        assertEquals(0, spring.velocity());
    }

    private static Spring movingSpring() {
        Spring spring = new Spring(0);
        spring.setTarget(1);
        return spring;
    }
}
