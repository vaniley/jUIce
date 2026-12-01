package dev.juicemod.core;

/** Monotonic, injectable clock for renderers with independent lifecycles. */
public final class FrameClock {
    private boolean started;
    private long previous;

    public double step(long nowNanos) {
        if (!started) {
            started = true;
            previous = nowNanos;
            return 0;
        }
        long elapsed = nowNanos - previous;
        if (elapsed <= 0) {
            return 0;
        }
        previous = nowNanos;
        return elapsed * 1e-9;
    }

    /** Discards time spent outside an active lifecycle, such as a hidden screen. */
    public void reset() {
        started = false;
    }
}
