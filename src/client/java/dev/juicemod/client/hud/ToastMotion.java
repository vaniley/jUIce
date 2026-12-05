package dev.juicemod.client.hud;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

/**
 * Pure visual spring interpolation for toast entrance/exit and vertical slot gliding.
 */
public final class ToastMotion {
    private static final double MIN_OMEGA = 0.001;
    private static final double MAX_OMEGA = 1000.0;
    private static final double MIN_DAMPING = 0.001;
    private static final double MAX_DAMPING = 10.0;

    private final FrameClock clock = new FrameClock();
    private final Spring visibleSpring = new Spring(0);
    private final Spring slotY = new Spring(0);
    private double lastScaledDelta;
    private boolean initializedVisible;
    private boolean initializedSlot;

    public void reset() {
        visibleSpring.snap(0);
        slotY.snap(0);
        lastScaledDelta = 0;
        initializedVisible = false;
        initializedSlot = false;
        clock.reset();
    }

    public float advanceVisiblePortion(float vanillaPortion, boolean showing, JuiceConfig config, long now) {
        double elapsed = clock.step(now);
        float clampedTarget = Math.max(0f, Math.min(1f, vanillaPortion));
        if (!initializedVisible || elapsed > 1.5 || !isActive(config)) {
            visibleSpring.snap(clampedTarget);
            lastScaledDelta = 0;
            initializedVisible = true;
            return clampedTarget;
        }
        double delta = elapsed * Math.max(0.0, config.speed());
        lastScaledDelta = delta;
        visibleSpring.setTarget(clampedTarget);
        if (delta > 0) {
            double omega = clamp(config.springFrequency() * 1.4, MIN_OMEGA, MAX_OMEGA);
            double damping = showing
                ? clamp(Math.min(0.74, Math.max(0.55, config.dampingRatio() * 0.85)), MIN_DAMPING, MAX_DAMPING)
                : clamp(Math.max(0.92, config.dampingRatio()), MIN_DAMPING, MAX_DAMPING);
            visibleSpring.advance(delta, omega, damping);
        }
        double value = visibleSpring.value();
        if (!showing) {
            value = Math.max(0.0, value);
        }
        return (float) clamp(value, 0.0, 1.08);
    }

    public float advanceSlotY(float vanillaY, JuiceConfig config) {
        if (!initializedSlot || !isActive(config)) {
            slotY.snap(vanillaY);
            initializedSlot = true;
            return vanillaY;
        }
        slotY.setTarget(vanillaY);
        if (lastScaledDelta > 0) {
            double omega = clamp(config.springFrequency(), MIN_OMEGA, MAX_OMEGA);
            double damping = clamp(Math.max(0.82, config.dampingRatio()), MIN_DAMPING, MAX_DAMPING);
            slotY.advance(lastScaledDelta, omega, damping);
        }
        return (float) slotY.value();
    }

    private static boolean isActive(JuiceConfig config) {
        return config.enabled()
            && config.intensity() > 0
            && !config.extended().reducedMotion()
            && config.extended().toasts();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
