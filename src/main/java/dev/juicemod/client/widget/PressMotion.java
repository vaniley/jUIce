package dev.juicemod.client.widget;

import dev.juicemod.client.config.JuiceConfig.Buttons;
import dev.juicemod.core.Spring;

/** Normalized compression shared by the button's scale, squash, and depth. */
public final class PressMotion {
    private static final double IMPACT = 0.72;
    private static final double MAX_EVENT_AGE = 0.55;

    private final Spring compression = new Spring(0);
    private long started;
    private boolean active;
    private boolean sampled;
    private boolean mouse;

    public void trigger(long now, boolean mouse) {
        this.mouse = mouse;
        started = now;
        sampled = false;
        active = true;
    }

    public void advance(Buttons options, double seconds, double speed, boolean mouseDown, long now) {
        if (active) {
            double elapsed = Math.max(0, now - started) * 1e-9;
            if (!sampled && elapsed > MAX_EVENT_AGE && !(mouse && mouseDown)) {
                reset();
                return;
            }
            double age = elapsed * speed;
            double period = sampled ? Math.min(seconds, age) : age;
            if (!sampled) {
                compression.snap(Math.max(IMPACT, compression.value()));
                sampled = true;
            }
            double hold = options.pressHoldMs() * 0.001;
            double attack = mouse && mouseDown ? period : Math.clamp(hold - (age - period), 0, period);
            compression.setTarget(1);
            compression.advance(attack, options.pressAttack(), 1);
            if (age < hold || mouse && mouseDown) {
                return;
            }
            active = false;
            seconds = period - attack;
        }
        compression.setTarget(0);
        compression.advance(seconds, options.pressRebound(), options.pressDamping());
    }

    public void reset() {
        active = false;
        sampled = false;
        compression.snap(0);
    }

    public boolean isAtRest() {
        return !active && compression.isAtRest();
    }

    public double value() {
        return Math.clamp(compression.value(), -0.5, 1.1);
    }

    public double target() {
        return compression.target();
    }

    public double velocity() {
        return compression.velocity();
    }
}
