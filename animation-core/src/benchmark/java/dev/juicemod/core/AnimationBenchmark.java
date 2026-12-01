package dev.juicemod.core;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.IntToDoubleFunction;

/** Lightweight timing harness for comparing core operations on the same machine and JVM. */
public final class AnimationBenchmark {
    private static final int ITERATIONS = 750_000;
    private static final int WARMUP_ROUNDS = 5;
    private static final int SAMPLE_ROUNDS = 9;
    private static final double STEP = 1d / 144;
    private static volatile double checksum;

    private AnimationBenchmark() {}

    public static void main(String[] args) {
        System.out.printf("Java %s, %d timed operations per round%n", Runtime.version(), ITERATIONS);
        measure("critical spring", iterations -> spring(iterations, 1));
        measure("elastic spring", iterations -> spring(iterations, 0.75));
        measure("overdamped spring", iterations -> spring(iterations, 1.6));
        measure("settled spring", AnimationBenchmark::settledSpring);
        measure("Bezier tween", AnimationBenchmark::tween);
        System.out.printf(Locale.ROOT, "Checksum %.6f%n", checksum);
    }

    private static void measure(String name, IntToDoubleFunction operation) {
        for (int round = 0; round < WARMUP_ROUNDS; round++) {
            checksum = operation.applyAsDouble(ITERATIONS);
        }
        long[] samples = new long[SAMPLE_ROUNDS];
        for (int round = 0; round < SAMPLE_ROUNDS; round++) {
            long start = System.nanoTime();
            checksum = operation.applyAsDouble(ITERATIONS);
            samples[round] = System.nanoTime() - start;
        }
        Arrays.sort(samples);
        System.out.printf(Locale.ROOT, "%-18s median %8.2f ns/op, range %8.2f–%8.2f%n", name,
                samples[SAMPLE_ROUNDS / 2] / (double) ITERATIONS,
                samples[0] / (double) ITERATIONS,
                samples[SAMPLE_ROUNDS - 1] / (double) ITERATIONS);
    }

    private static double spring(int iterations, double damping) {
        Spring spring = new Spring(0);
        double sum = 0;
        for (int i = 0; i < iterations; i++) {
            if ((i & 15) == 0) {
                spring.setTarget((i & 16) == 0 ? 1 : 0);
            }
            sum += spring.advance(STEP, 24, damping);
        }
        return sum;
    }

    private static double settledSpring(int iterations) {
        Spring spring = new Spring(1);
        double sum = 0;
        for (int i = 0; i < iterations; i++) {
            sum += spring.advance(STEP, 24, 1);
        }
        return sum;
    }

    private static double tween(int iterations) {
        Tween tween = new Tween(0);
        double sum = 0;
        for (int i = 0; i < iterations; i++) {
            if ((i & 15) == 0) {
                tween.retarget((i & 16) == 0 ? 1 : 0, 0.19, Easings.EASE_IN_OUT);
            }
            sum += tween.advance(STEP);
        }
        return sum;
    }
}
