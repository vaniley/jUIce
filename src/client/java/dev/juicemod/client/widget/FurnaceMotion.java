package dev.juicemod.client.widget;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

/**
 * Pure visual spring smoothing for furnace fuel flame and smelting progress bars.
 */
public final class FurnaceMotion {
    private static final double MIN_OMEGA = 0.001;
    private static final double MAX_OMEGA = 1000.0;
    private static final double MIN_DAMPING = 0.001;
    private static final double MAX_DAMPING = 10.0;

    private final FrameClock clock = new FrameClock();
    private final Spring litSpring = new Spring(0);
    private final Spring burnSpring = new Spring(0);
    private double scaledDelta;
    private boolean initializedLit;
    private boolean initializedBurn;
    private float previousRawBurn;

    public void beginFrame(long now, JuiceConfig config) {
        double elapsed = clock.step(now);
        if (elapsed > 1.5) {
            litSpring.snap(0);
            burnSpring.snap(0);
            initializedLit = false;
            initializedBurn = false;
            scaledDelta = 0;
            return;
        }
        scaledDelta = elapsed * Math.max(0.0, config.speed());
    }

    public float sampleLit(float rawLit, JuiceConfig config) {
        float target = clamp01(rawLit);
        if (!initializedLit || !isActive(config)) {
            litSpring.snap(target);
            initializedLit = true;
            return target;
        }
        return advanceSpring(litSpring, target, config);
    }

    public float sampleBurn(float rawBurn, JuiceConfig config) {
        float target = clamp01(rawBurn);
        // When an item completes and the arrow resets from near 1 back to 0, snap rather than rewinding backward.
        boolean cycleWrapped = initializedBurn && previousRawBurn > 0.75f && target < 0.08f;
        previousRawBurn = target;
        if (!initializedBurn || cycleWrapped || !isActive(config)) {
            burnSpring.snap(target);
            initializedBurn = true;
            return target;
        }
        return advanceSpring(burnSpring, target, config);
    }

    public void reset() {
        litSpring.snap(0);
        burnSpring.snap(0);
        initializedLit = false;
        initializedBurn = false;
        previousRawBurn = 0f;
        scaledDelta = 0;
        clock.reset();
    }

    private float advanceSpring(Spring spring, float target, JuiceConfig config) {
        spring.setTarget(target);
        if (scaledDelta > 0) {
            double omega = clamp(config.springFrequency() * 0.95, MIN_OMEGA, MAX_OMEGA);
            double damping = clamp(Math.max(0.85, config.dampingRatio()), MIN_DAMPING, MAX_DAMPING);
            spring.advance(scaledDelta, omega, damping);
        }
        return clamp01((float) spring.value());
    }

    private static boolean isActive(JuiceConfig config) {
        return config.enabled()
            && config.intensity() > 0
            && !config.extended().reducedMotion()
            && config.extended().containers();
    }

    private static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
