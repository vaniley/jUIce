package dev.juicemod.client.list;

import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

/** Wheel targets accumulate independently while rendering and hit-testing share one position. */
public final class ListScrollMotion {
    private final FrameClock clock = new FrameClock();
    private final Spring amount;

    public ListScrollMotion(double initial, long now) {
        amount = new Spring(initial);
        clock.step(now);
    }

    public void add(double distance, double maximum) {
        amount.setTarget(Math.clamp(amount.target() + distance, 0, maximum));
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
        double delta = clock.step(now);
        double target = Math.clamp(amount.target(), 0, maximum);
        amount.setTarget(target);
        if (delta > 1 || Math.abs(target - amount.value()) < 0.06 && Math.abs(amount.velocity()) < 1) {
            amount.snap(target);
        }
        double value = amount.advance(delta * speed, frequency, 1);
        if (value < 0 || value > maximum) {
            value = Math.clamp(value, 0, maximum);
            amount.snap(value);
            amount.setTarget(target);
        }
        return value;
    }

    public boolean isAtRest() { return amount.isAtRest(); }
}
