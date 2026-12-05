package dev.juicemod.client.widget;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

/**
 * Pure visual spring slide-in for the recipe book drawer when opened.
 */
public final class RecipeBookMotion {
    private static final double MIN_OMEGA = 0.001;
    private static final double MAX_OMEGA = 1000.0;
    private static final double MIN_DAMPING = 0.001;
    private static final double MAX_DAMPING = 10.0;

    private final FrameClock clock = new FrameClock();
    private final Spring offsetX = new Spring(0);
    private boolean wasVisible;

    public void setVisible(boolean nextVisible, JuiceConfig config) {
        if (nextVisible && !wasVisible && isActive(config)) {
            double strength = Math.min(1.6, Math.max(0.0, config.intensity()));
            offsetX.snap(-14.0 * strength);
        } else if (!nextVisible || !isActive(config)) {
            offsetX.snap(0);
        }
        wasVisible = nextVisible;
    }

    public float advance(JuiceConfig config, long now) {
        double elapsed = clock.step(now);
        if (elapsed > 1.5 || !isActive(config)) {
            offsetX.snap(0);
            return 0f;
        }
        double delta = elapsed * Math.max(0.0, config.speed());
        if (delta > 0) {
            double omega = clamp(config.springFrequency() * 1.15, MIN_OMEGA, MAX_OMEGA);
            double damping = clamp(Math.max(0.76, config.dampingRatio()), MIN_DAMPING, MAX_DAMPING);
            offsetX.setTarget(0);
            offsetX.advance(delta, omega, damping);
        }
        return Math.abs(offsetX.value()) < 0.02 && offsetX.isAtRest() ? 0f : (float) offsetX.value();
    }

    public void reset() {
        wasVisible = false;
        offsetX.snap(0);
        clock.reset();
    }

    private static boolean isActive(JuiceConfig config) {
        return config.enabled()
            && config.intensity() > 0
            && !config.extended().reducedMotion()
            && config.extended().containers();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
