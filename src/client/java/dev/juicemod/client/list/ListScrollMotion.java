package dev.juicemod.client.list;

import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

/** Wheel targets accumulate independently while rendering and hit-testing share one position. */
public final class ListScrollMotion {
    private final FrameClock clock = new FrameClock();
    private final Spring amount;
    private final Spring overscroll = new Spring(0);

    public ListScrollMotion(double initial, long now) {
        amount = new Spring(initial);
        clock.step(now);
    }

    public void add(double distance, double maximum) {
        add(distance, maximum, 0);
    }

    public void add(double distance, double maximum, double overscrollLimit) {
        double safeMaximum = Math.max(0, maximum);
        double rawTarget = amount.target() + distance;
        double clamped = Math.clamp(rawTarget, 0, safeMaximum);
        amount.setTarget(clamped);
        double excess = rawTarget - clamped;
        if (overscrollLimit > 0 && excess != 0) {
            double kick = Math.signum(excess) * Math.min(overscrollLimit, Math.abs(excess) * 0.25);
            overscroll.snap(Math.clamp(overscroll.value() + kick, -overscrollLimit, overscrollLimit));
            overscroll.setTarget(0);
        }
    }

    /** A wheel gesture starts with one responsive GUI pixel before continuing its eased travel. */
    public double prime() {
        double target = amount.target();
        double value = amount.value() + Math.clamp(target - amount.value(), -1, 1);
        amount.snap(value);
        amount.setTarget(target);
        return value;
    }

    public double advance(double maximum, long now, double speed, double frequency) {
        double safeMaximum = Math.max(0, maximum);
        double delta = clock.step(now);
        double target = Math.clamp(amount.target(), 0, safeMaximum);
        amount.setTarget(target);
        if (delta > 1 || Math.abs(target - amount.value()) < 0.06 && Math.abs(amount.velocity()) < 1) {
            amount.snap(target);
        }
        double value = amount.advance(delta * speed, frequency, 1);
        if (value < 0 || value > safeMaximum) {
            value = Math.clamp(value, 0, safeMaximum);
            amount.snap(value);
            amount.setTarget(target);
        }
        if (delta > 1) {
            overscroll.snap(0);
        } else if (!overscroll.isAtRest()) {
            overscroll.advance(delta * speed, 28, 0.72);
            if (Math.abs(overscroll.value()) < 0.05 && Math.abs(overscroll.velocity()) < 1) {
                overscroll.snap(0);
            }
        }
        return value;
    }

    public float overscrollOffset() {
        return (float) overscroll.value();
    }

    public double target(double maximum) {
        return Math.clamp(amount.target(), 0, Math.max(0, maximum));
    }

    public boolean isAtRest() { return amount.isAtRest() && overscroll.isAtRest(); }
}
