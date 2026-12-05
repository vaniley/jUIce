package dev.juicemod.client.transition;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;

/**
 * Inertial pan velocity and smooth wheel scroll dispersion for advancement tabs.
 */
public final class AdvancementsMotion {
    private static final double DRAG_FRICTION = 10.5;
    private static final double WHEEL_RATE = 18.0;
    private static final double RELEASE_STALE_SECONDS = 0.09;

    private final FrameClock dragClock = new FrameClock();
    private final FrameClock stepClock = new FrameClock();
    private double dragVelX;
    private double dragVelY;
    private long lastDragTimeNanos;
    private double inertiaVelX;
    private double inertiaVelY;
    private double pendingScrollX;
    private double pendingScrollY;

    public record ScrollStep(double dx, double dy) {
        public static final ScrollStep ZERO = new ScrollStep(0, 0);

        public boolean isZero() {
            return dx == 0.0 && dy == 0.0;
        }
    }

    public void onDrag(double dx, double dy, JuiceConfig config, long now) {
        if (!isActive(config)) {
            clearInertia();
            return;
        }
        double elapsed = dragClock.step(now);
        lastDragTimeNanos = now;
        inertiaVelX = 0;
        inertiaVelY = 0;
        pendingScrollX = 0;
        pendingScrollY = 0;
        if (elapsed <= 0 || elapsed > 0.25) {
            dragVelX = 0;
            dragVelY = 0;
            return;
        }
        double safeDt = Math.max(0.004, elapsed);
        double instVx = clamp(dx / safeDt, -1600, 1600);
        double instVy = clamp(dy / safeDt, -1600, 1600);
        dragVelX = dragVelX * 0.45 + instVx * 0.55;
        dragVelY = dragVelY * 0.45 + instVy * 0.55;
    }

    public void onRelease(JuiceConfig config, long now) {
        if (!isActive(config)) {
            clearInertia();
            return;
        }
        double age = (now - lastDragTimeNanos) / 1_000_000_000.0;
        if (lastDragTimeNanos == 0 || age > RELEASE_STALE_SECONDS) {
            dragVelX = 0;
            dragVelY = 0;
            return;
        }
        double factor = Math.min(1.3, Math.max(0.0, config.intensity()));
        inertiaVelX = dragVelX * factor;
        inertiaVelY = dragVelY * factor;
        dragVelX = 0;
        dragVelY = 0;
    }

    public boolean queueWheelScroll(double dx, double dy, JuiceConfig config) {
        if (!isActive(config)) {
            return false;
        }
        inertiaVelX = 0;
        inertiaVelY = 0;
        pendingScrollX += dx;
        pendingScrollY += dy;
        return true;
    }

    public ScrollStep advance(JuiceConfig config, long now) {
        double elapsed = stepClock.step(now);
        if (elapsed > 1.5 || !isActive(config)) {
            clearInertia();
            return ScrollStep.ZERO;
        }
        double dt = elapsed * Math.max(0.25, config.speed());
        if (dt <= 0) {
            return ScrollStep.ZERO;
        }

        double outX = 0;
        double outY = 0;

        if (Math.abs(inertiaVelX) > 1.5 || Math.abs(inertiaVelY) > 1.5) {
            double decay = Math.exp(-DRAG_FRICTION * dt);
            outX += inertiaVelX * (1.0 - decay) / DRAG_FRICTION;
            outY += inertiaVelY * (1.0 - decay) / DRAG_FRICTION;
            inertiaVelX *= decay;
            inertiaVelY *= decay;
        } else {
            inertiaVelX = 0;
            inertiaVelY = 0;
        }

        if (Math.abs(pendingScrollX) > 0.05 || Math.abs(pendingScrollY) > 0.05) {
            double factor = 1.0 - Math.exp(-WHEEL_RATE * dt);
            double sx = pendingScrollX * factor;
            double sy = pendingScrollY * factor;
            pendingScrollX -= sx;
            pendingScrollY -= sy;
            outX += sx;
            outY += sy;
        } else if (pendingScrollX != 0 || pendingScrollY != 0) {
            outX += pendingScrollX;
            outY += pendingScrollY;
            pendingScrollX = 0;
            pendingScrollY = 0;
        }

        return (outX == 0 && outY == 0) ? ScrollStep.ZERO : new ScrollStep(outX, outY);
    }

    public void clearInertia() {
        dragVelX = 0;
        dragVelY = 0;
        inertiaVelX = 0;
        inertiaVelY = 0;
        pendingScrollX = 0;
        pendingScrollY = 0;
        dragClock.reset();
        stepClock.reset();
    }

    private static boolean isActive(JuiceConfig config) {
        return config.enabled()
            && config.intensity() > 0
            && !config.extended().reducedMotion()
            && config.extended().advancements();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
