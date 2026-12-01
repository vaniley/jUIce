package dev.juicemod.core;

/** Analytic solution of a damped harmonic oscillator with a stationary target per step. */
public final class Spring {
    private static final double POSITION_EPSILON = 1e-5;
    private static final double VELOCITY_EPSILON = 1e-4;
    private static final double MIN_PARAMETER = 0.001;

    private double value;
    private double target;
    private double velocity;

    public Spring(double initial) {
        snap(initial);
    }

    public double value() {
        return value;
    }

    public double target() {
        return target;
    }

    public double velocity() {
        return velocity;
    }

    public boolean isAtRest() {
        return value == target && velocity == 0;
    }

    public void snap(double value) {
        setTarget(value);
        this.value = value;
        velocity = 0;
    }

    public void setTarget(double target) {
        if (!Double.isFinite(target) || Math.abs(target) > 1e100) {
            throw new IllegalArgumentException("Spring target must be finite and within ±1e100");
        }
        this.target = target;
    }

    /**
     * Advances by elapsed seconds. Omega is the natural angular frequency in rad/s.
     * The damping ratio is 1 for critical damping and below 1 for an elastic response.
     */
    public double advance(double seconds, double omega, double dampingRatio) {
        if (seconds < 0 || !Double.isFinite(seconds)) {
            throw new IllegalArgumentException("Elapsed seconds must be finite and nonnegative");
        }
        if (!(omega >= MIN_PARAMETER && omega <= 1000)
                || !(dampingRatio >= MIN_PARAMETER && dampingRatio <= 10)) {
            throw new IllegalArgumentException("Omega must be in [0.001, 1000] and damping in [0.001, 10]");
        }
        if (seconds == 0 || isAtRest()) {
            return value;
        }

        double displacement = value - target;
        double decay = omega * dampingRatio;
        double cosineTerm;
        double sineTerm;
        if (dampingRatio < 1) {
            double frequency = omega * Math.sqrt((1 - dampingRatio) * (1 + dampingRatio));
            double envelope = Math.exp(-decay * seconds);
            if (envelope == 0) {
                snap(target);
                return value;
            }
            double phase = frequency * seconds;
            cosineTerm = envelope * Math.cos(phase);
            sineTerm = envelope * (Math.sin(phase) / frequency);
        } else if (dampingRatio > 1) {
            double spread = Math.sqrt((dampingRatio - 1) * (dampingRatio + 1));
            double rootGap = 2 * omega * spread;
            double slowExponential = Math.exp(-omega * seconds / (dampingRatio + spread));
            if (slowExponential == 0) {
                snap(target);
                return value;
            }
            double rootDifference = rootGap * seconds;
            cosineTerm = slowExponential * (1 + Math.exp(-rootDifference)) / 2;
            // expm1 keeps the two real roots stable near critical damping.
            sineTerm = slowExponential * (-Math.expm1(-rootDifference) / rootGap);
        } else {
            cosineTerm = Math.exp(-decay * seconds);
            sineTerm = cosineTerm * seconds;
        }

        double nextDisplacement = displacement * cosineTerm + (velocity + decay * displacement) * sineTerm;
        velocity = velocity * cosineTerm - (decay * velocity + omega * omega * displacement) * sineTerm;
        // Bound both the visible error and the energy that could still move the spring.
        if (Math.abs(velocity) <= VELOCITY_EPSILON
                && Math.abs(nextDisplacement) + Math.abs(velocity) / omega <= POSITION_EPSILON) {
            snap(target);
        } else {
            value = target + nextDisplacement;
        }
        return value;
    }
}
