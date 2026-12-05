package dev.juicemod.client.hud;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

/**
 * Pure visual spring reveal for the multiplayer player tab list overlay.
 */
public final class TabListMotion {
    private static final double MIN_OMEGA = 0.001;
    private static final double MAX_OMEGA = 1000.0;
    private static final double MIN_DAMPING = 0.001;
    private static final double MAX_DAMPING = 10.0;

    private final FrameClock clock = new FrameClock();
    private final Spring offsetY = new Spring(0);
    private final Spring scale = new Spring(1);
    private boolean wasVisible;

    public record Pose(float offsetY, float scale) {
        public static final Pose IDENTITY = new Pose(0f, 1f);

        public boolean isIdentity() {
            return Math.abs(offsetY) < 0.02f && Math.abs(scale - 1f) < 0.0005f;
        }
    }

    public void setVisible(boolean nextVisible, JuiceConfig config) {
        if (nextVisible && !wasVisible) {
            if (isActive(config)) {
                double strength = Math.min(2.0, Math.max(0.0, config.intensity()));
                offsetY.snap(-10.0 * strength);
                scale.snap(1.0 - 0.035 * Math.min(1.4, strength));
            } else {
                offsetY.snap(0);
                scale.snap(1);
            }
        } else if (!nextVisible) {
            offsetY.snap(0);
            scale.snap(1);
        }
        wasVisible = nextVisible;
    }

    public void reset() {
        wasVisible = false;
        offsetY.snap(0);
        scale.snap(1);
        clock.reset();
    }

    public Pose advance(JuiceConfig config, long now) {
        double elapsed = clock.step(now);
        if (elapsed > 1.5 || !isActive(config)) {
            offsetY.snap(0);
            scale.snap(1);
            return Pose.IDENTITY;
        }
        double delta = elapsed * Math.max(0.0, config.speed());
        if (delta > 0) {
            double omega = clamp(config.springFrequency() * 1.15, MIN_OMEGA, MAX_OMEGA);
            double damping = clamp(Math.max(0.76, config.dampingRatio()), MIN_DAMPING, MAX_DAMPING);
            offsetY.setTarget(0);
            scale.setTarget(1);
            offsetY.advance(delta, omega, damping);
            scale.advance(delta, omega, damping);
        }
        Pose pose = new Pose((float) offsetY.value(), (float) scale.value());
        return pose.isIdentity() && offsetY.isAtRest() && scale.isAtRest() ? Pose.IDENTITY : pose;
    }

    private static boolean isActive(JuiceConfig config) {
        return config.enabled()
            && config.intensity() > 0
            && !config.extended().reducedMotion()
            && config.extended().tabList();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
