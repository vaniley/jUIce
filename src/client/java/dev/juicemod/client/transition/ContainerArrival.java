package dev.juicemod.client.transition;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.Easings;
import dev.juicemod.core.FrameClock;

/**
 * Brief scale-and-lift entrance for container screens (inventory, chests, furnaces, crafting).
 */
public final class ContainerArrival {
    private static final double DURATION_SECONDS = 0.16;

    private final FrameClock clock = new FrameClock();
    private double progress;
    private boolean done;
    private float startScale;
    private float startOffsetY;

    public ContainerArrival(long startTimeNanos, JuiceConfig config) {
        clock.step(startTimeNanos);
        double strength = Math.min(2.0, Math.max(0.0, config.intensity()));
        if (!config.enabled() || strength <= 0 || config.extended().reducedMotion() || !config.extended().containers()) {
            this.progress = 1.0;
            this.done = true;
            this.startScale = 1f;
            this.startOffsetY = 0f;
        } else {
            this.progress = 0.0;
            this.done = false;
            this.startScale = (float) (1.0 - 0.03 * Math.min(1.4, strength));
            this.startOffsetY = (float) (5.0 * strength);
        }
    }

    public void advance(long now, JuiceConfig config) {
        if (done) {
            return;
        }
        if (!config.enabled() || config.intensity() <= 0 || config.extended().reducedMotion() || !config.extended().containers()) {
            finish();
            return;
        }
        double elapsed = clock.step(now);
        if (elapsed > 1.5) {
            finish();
            return;
        }
        double speed = Math.max(0.25, config.speed());
        progress = Math.min(1.0, progress + (elapsed * speed) / DURATION_SECONDS);
        if (progress >= 1.0) {
            done = true;
        }
    }

    public boolean isDone() {
        return done;
    }

    public float scale() {
        if (done) {
            return 1f;
        }
        double eased = Easings.EASE_OUT.apply(progress);
        return (float) (startScale + (1.0 - startScale) * eased);
    }

    public float offsetY() {
        if (done) {
            return 0f;
        }
        double eased = Easings.EASE_OUT.apply(progress);
        return (float) (startOffsetY * (1.0 - eased));
    }

    private void finish() {
        progress = 1.0;
        done = true;
    }
}
