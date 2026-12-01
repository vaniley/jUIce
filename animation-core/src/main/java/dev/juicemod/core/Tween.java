package dev.juicemod.core;

import java.util.Objects;

/** A finite-duration scalar animation with position- and velocity-continuous retargeting. */
public final class Tween {
    private double value;
    private double start;
    private double target;
    private double duration;
    private double elapsed;
    private double startTangent;
    private boolean interrupted;
    private Easing easing = Easings.LINEAR;

    public Tween(double initial) {
        snap(initial);
    }

    public double value() {
        return value;
    }

    public double target() {
        return target;
    }

    public boolean isAtRest() {
        return elapsed >= duration;
    }

    public double velocity() {
        if (isAtRest()) {
            return 0;
        }
        double progress = elapsed / duration;
        if (interrupted && progress == 0) {
            return startTangent / duration;
        }
        double slope = requireFinite(easing.slope(progress), "Easing slope");
        double correction = 0;
        if (interrupted) {
            double remaining = 1 - progress;
            double fade = progress * (2 - progress);
            slope = slope * fade + easing.apply(progress) * 2 * remaining;
            correction = startTangent * remaining * (1 - 3 * progress);
        }
        return requireFinite(((target - start) * slope + correction) / duration, "Tween velocity");
    }

    public void snap(double value) {
        this.value = requireCoordinate(value);
        start = value;
        target = value;
        duration = 0;
        elapsed = 0;
        startTangent = 0;
        interrupted = false;
    }

    /** Starts a new segment. A running segment carries its instantaneous velocity forward. */
    public void retarget(double target, double seconds, Easing easing) {
        requireCoordinate(target);
        Objects.requireNonNull(easing, "easing");
        if (seconds != 0 && !(seconds >= 1e-6 && seconds <= 3600)) {
            throw new IllegalArgumentException("Tween duration must be zero or in [1e-6, 3600] seconds");
        }
        if (seconds == 0 || (target == value && isAtRest())) {
            snap(target);
            return;
        }

        boolean moving = !isAtRest();
        double tangent = moving ? requireFinite(velocity() * seconds, "Tween tangent") : 0;
        start = value;
        this.target = target;
        this.easing = easing;
        duration = seconds;
        elapsed = 0;
        startTangent = tangent;
        interrupted = moving;
    }

    public double advance(double seconds) {
        if (seconds < 0 || !Double.isFinite(seconds)) {
            throw new IllegalArgumentException("Elapsed seconds must be finite and nonnegative");
        }
        if (seconds == 0 || isAtRest()) {
            return value;
        }
        double nextElapsed = Math.min(elapsed + seconds, duration);
        if (nextElapsed == duration) {
            snap(target);
            return value;
        }
        double progress = nextElapsed / duration;
        double eased = easing.apply(progress);
        double correction = 0;
        if (interrupted) {
            // Fade in the new curve's influence so even a vertical tangent preserves current speed.
            eased *= progress * (2 - progress);
            double remaining = 1 - progress;
            correction = startTangent * progress * remaining * remaining;
        }
        value = requireFinite(
                Interpolation.lerp(start, target, eased) + correction,
                "Tween result"
        );
        elapsed = nextElapsed;
        return value;
    }

    private static double requireCoordinate(double value) {
        if (!Double.isFinite(value) || Math.abs(value) > 1e100) {
            throw new IllegalArgumentException("Tween coordinate must be finite and within ±1e100");
        }
        return value;
    }

    private static double requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        return value;
    }
}
