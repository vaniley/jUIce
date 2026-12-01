package dev.juicemod.core;

/** A normalized time curve with endpoints at 0 and 1. */
@FunctionalInterface
public interface Easing {
    double apply(double progress);

    default double slope(double progress) {
        double from = Math.max(0, progress - 1e-5);
        double to = Math.min(1, progress + 1e-5);
        return (apply(to) - apply(from)) / (to - from);
    }
}
