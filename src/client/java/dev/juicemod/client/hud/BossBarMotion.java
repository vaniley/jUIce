package dev.juicemod.client.hud;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Pure visual spring smoothing and impact nudge for HUD boss bars.
 */
public final class BossBarMotion {
    private static final double MIN_OMEGA = 0.001;
    private static final double MAX_OMEGA = 1000.0;
    private static final double MIN_DAMPING = 0.001;
    private static final double MAX_DAMPING = 10.0;

    private final FrameClock clock = new FrameClock();
    private final Map<UUID, BarState> bars = new HashMap<>();

    public record Sample(float progress, float offsetY) {
    }

    private static final class BarState {
        final Spring progress;
        final Spring offsetY;
        float targetProgress;
        boolean seen;

        BarState(float initialProgress, double initialOffsetY) {
            this.progress = new Spring(initialProgress);
            this.offsetY = new Spring(initialOffsetY);
            this.targetProgress = initialProgress;
            this.seen = true;
        }
    }

    public double beginFrame(long now, JuiceConfig config) {
        double elapsed = clock.step(now);
        if (elapsed > 1.5) {
            bars.clear();
            return 0.0;
        }
        for (BarState state : bars.values()) {
            state.seen = false;
        }
        return elapsed * Math.max(0.0, config.speed());
    }

    public Sample sample(UUID id, float rawProgress, double delta, JuiceConfig config) {
        float clampedTarget = (float) clamp(rawProgress, 0.0, 1.0);
        boolean active = isActive(config);
        double strength = Math.min(2.0, Math.max(0.0, config.intensity()));

        BarState state = bars.get(id);
        if (state == null) {
            double entranceOffset = active ? -4.0 * strength : 0.0;
            state = new BarState(clampedTarget, entranceOffset);
            bars.put(id, state);
        }
        state.seen = true;

        if (!active) {
            state.targetProgress = clampedTarget;
            state.progress.snap(clampedTarget);
            state.offsetY.snap(0.0);
            return new Sample(clampedTarget, 0f);
        }

        if (clampedTarget < state.targetProgress - 0.01f) {
            double thump = Math.min(3.5, Math.max(0.0, state.offsetY.value()) + 1.8 * strength);
            state.offsetY.snap(thump);
        }
        state.targetProgress = clampedTarget;
        state.progress.setTarget(clampedTarget);
        state.offsetY.setTarget(0.0);

        if (delta > 0) {
            double baseFreq = config.springFrequency();
            double baseDamp = config.dampingRatio();
            state.progress.advance(
                delta,
                clamp(baseFreq * 0.9, MIN_OMEGA, MAX_OMEGA),
                clamp(Math.max(0.82, baseDamp), MIN_DAMPING, MAX_DAMPING)
            );
            state.offsetY.advance(
                delta,
                clamp(baseFreq * 1.25, MIN_OMEGA, MAX_OMEGA),
                clamp(Math.max(0.55, baseDamp * 0.85), MIN_DAMPING, MAX_DAMPING)
            );
        }

        float visualProgress = (float) clamp(state.progress.value(), 0.0, 1.0);
        float visualOffset = Math.abs(state.offsetY.value()) < 0.02 && state.offsetY.isAtRest()
            ? 0f
            : (float) state.offsetY.value();
        return new Sample(visualProgress, visualOffset);
    }

    public void endFrame() {
        Iterator<BarState> iterator = bars.values().iterator();
        while (iterator.hasNext()) {
            if (!iterator.next().seen) {
                iterator.remove();
            }
        }
    }

    public void reset() {
        bars.clear();
        clock.reset();
    }

    private static boolean isActive(JuiceConfig config) {
        return config.enabled()
            && config.intensity() > 0
            && !config.extended().reducedMotion()
            && config.extended().bossBars();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
