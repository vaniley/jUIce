package dev.juicemod.client.hud;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

/**
 * Pure visual spring state for chat message entrance and scroll interpolation.
 */
public final class ChatMotion {
    private static final double MIN_OMEGA = 0.001;
    private static final double MAX_OMEGA = 1000.0;
    private static final double MIN_DAMPING = 0.001;
    private static final double MAX_DAMPING = 10.0;

    private final FrameClock clock = new FrameClock();
    private final Spring offsetY = new Spring(0);
    private float currentOffsetY;

    public void onMessageAdded(int lineHeight, int scrollbarPos, JuiceConfig config) {
        if (!isActive(config) || scrollbarPos > 0) {
            return;
        }
        double step = Math.max(4, lineHeight) * Math.min(1.8, config.intensity());
        double next = Math.min(Math.max(12, lineHeight * 3.5), Math.max(0.0, offsetY.value()) + step);
        offsetY.snap(next);
    }

    public void onScroll(int previousScrollbarPos, int currentScrollbarPos, int lineHeight, JuiceConfig config) {
        if (!isActive(config) || previousScrollbarPos == currentScrollbarPos) {
            return;
        }
        double deltaLines = previousScrollbarPos - currentScrollbarPos;
        double step = deltaLines * Math.max(4, lineHeight) * Math.min(1.5, config.intensity());
        double limit = Math.max(16, lineHeight * 4.5);
        double next = clamp(offsetY.value() + step, -limit, limit);
        offsetY.snap(next);
    }

    public void reset() {
        offsetY.snap(0);
        currentOffsetY = 0f;
        clock.reset();
    }

    public float advance(JuiceConfig config, long now) {
        double elapsed = clock.step(now);
        if (elapsed > 1.5 || !isActive(config)) {
            offsetY.snap(0);
            currentOffsetY = 0f;
            return 0f;
        }
        double delta = elapsed * Math.max(0.0, config.speed());
        if (delta > 0) {
            double omega = clamp(config.springFrequency() * 1.15, MIN_OMEGA, MAX_OMEGA);
            double damping = clamp(Math.max(0.80, config.dampingRatio()), MIN_DAMPING, MAX_DAMPING);
            offsetY.setTarget(0);
            offsetY.advance(delta, omega, damping);
        }
        currentOffsetY = Math.abs(offsetY.value()) < 0.02 && offsetY.isAtRest() ? 0f : (float) offsetY.value();
        return currentOffsetY;
    }

    public float offsetY() {
        return currentOffsetY;
    }

    private static boolean isActive(JuiceConfig config) {
        return config.enabled()
            && config.intensity() > 0
            && !config.extended().reducedMotion()
            && config.extended().chat();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
