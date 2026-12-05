package dev.juicemod.client.widget;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

/**
 * Shared spring hover/selection/press visual state for tabs, recipe tiles, and advancement nodes.
 */
public final class TabHoverMotion {
    private static final double MIN_OMEGA = 0.001;
    private static final double MAX_OMEGA = 1000.0;
    private static final double MIN_DAMPING = 0.001;
    private static final double MAX_DAMPING = 10.0;

    private final FrameClock clock = new FrameClock();
    private final Spring scale = new Spring(1);
    private final Spring liftY = new Spring(0);
    private boolean initialized;

    public record Pose(float scale, float offsetY) {
        public static final Pose IDENTITY = new Pose(1f, 0f);

        public boolean isIdentity() {
            return Math.abs(scale - 1f) < 0.0005f && Math.abs(offsetY) < 0.02f;
        }
    }

    public void pulse(double scaleDelta, double liftDelta, JuiceConfig config, boolean featureEnabled) {
        if (!isActive(config, featureEnabled)) {
            return;
        }
        double strength = Math.min(1.6, Math.max(0.0, config.intensity()));
        scale.snap(Math.max(0.85, 1.0 + scaleDelta * strength));
        liftY.snap(liftY.value() + liftDelta * strength);
        initialized = true;
    }

    public Pose advance(boolean hovered, boolean selected, double hoverScaleBonus, double selectedLiftY,
                        boolean featureEnabled, JuiceConfig config, long now) {
        double elapsed = clock.step(now);
        if (!initialized || elapsed > 1.5 || !isActive(config, featureEnabled)) {
            scale.snap(1);
            liftY.snap(0);
            initialized = true;
            return Pose.IDENTITY;
        }
        double strength = Math.min(1.6, Math.max(0.0, config.intensity()));
        double targetScale = 1.0 + (hovered ? hoverScaleBonus * strength : 0.0) + (selected ? hoverScaleBonus * 0.45 * strength : 0.0);
        double targetLift = (selected ? selectedLiftY * strength : 0.0) + (hovered && !selected ? selectedLiftY * 0.4 * strength : 0.0);

        scale.setTarget(targetScale);
        liftY.setTarget(targetLift);
        double delta = elapsed * Math.max(0.0, config.speed());
        if (delta > 0) {
            double omega = clamp(config.springFrequency() * 1.2, MIN_OMEGA, MAX_OMEGA);
            double damping = clamp(Math.max(0.68, config.dampingRatio() * 0.92), MIN_DAMPING, MAX_DAMPING);
            scale.advance(delta, omega, damping);
            liftY.advance(delta, omega, damping);
        }

        Pose pose = new Pose((float) scale.value(), (float) liftY.value());
        return pose.isIdentity() && scale.isAtRest() && liftY.isAtRest() ? Pose.IDENTITY : pose;
    }

    public void reset() {
        scale.snap(1);
        liftY.snap(0);
        initialized = false;
        clock.reset();
    }

    private static boolean isActive(JuiceConfig config, boolean featureEnabled) {
        return config.enabled()
            && config.intensity() > 0
            && !config.extended().reducedMotion()
            && featureEnabled;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
