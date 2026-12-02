package dev.juicemod.client.tooltip;

import dev.juicemod.core.Easings;
import java.lang.ref.WeakReference;

/** Tracks the visible deferred tooltip without retaining the screen or any tooltip contents. */
public final class TooltipMotion {
    private WeakReference<Object> owner = new WeakReference<>(null);
    private long started;
    private long previousFrame;
    private long resized;
    private int width;
    private int height;
    private double resizeAmount;
    private boolean visible;
    private float scale = 1;
    private double opacity = 1;

    public void sample(Object screen, int width, int height, long now, double speed, double strength,
                       boolean reducedMotion) {
        sample(screen, width, height, now, speed, strength, reducedMotion, 0.014, 0.22);
    }

    public void sample(Object screen, int width, int height, long now, double speed, double strength,
                       boolean reducedMotion, double scaleDip, double fadeAmount) {
        Object previous = owner.get();
        if (previous != screen) {
            owner = new WeakReference<>(screen);
        }
        if (!visible || previous != screen || now - previousFrame > 1_000_000_000L) {
            visible = true;
            started = now;
            resizeAmount = 0;
        } else if (width != this.width || height != this.height) {
            long change = Math.abs((long) width - this.width) + Math.abs((long) height - this.height);
            resizeAmount = Math.max(resizeAt(now, speed), Math.min(0.010, change * 0.00015));
            resized = now;
        }
        previousFrame = now;
        this.width = width;
        this.height = height;
        double remaining = 1 - Easings.EASE_OUT.apply((now - started) * 1e-9 * speed / 0.125);
        opacity = Math.max(0.2, 1 - fadeAmount * remaining * strength);
        scale = reducedMotion ? 1 : (float) Math.max(0.5, 1 - (scaleDip * remaining + resizeAt(now, speed)) * strength);
    }

    public void hide() {
        visible = false;
    }

    public float scale() { return scale; }
    public double opacity() { return opacity; }

    private double resizeAt(long now, double speed) {
        if (resizeAmount == 0) {
            return 0;
        }
        return resizeAmount * (1 - Easings.EASE_OUT.apply((now - resized) * 1e-9 * speed / 0.15));
    }
}
