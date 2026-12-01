package dev.juicemod.core;

public final class Easings {
    public static final Easing LINEAR = progress -> Math.clamp(progress, 0, 1);
    public static final Easing EASE_IN = cubicBezier(0.42, 0, 1, 1);
    public static final Easing EASE_OUT = cubicBezier(0, 0, 0.58, 1);
    public static final Easing EASE_IN_OUT = cubicBezier(0.42, 0, 0.58, 1);

    private Easings() {}

    /** The x control points define time. The y control points may overshoot. */
    public static Easing cubicBezier(double x1, double y1, double x2, double y2) {
        if (!(x1 >= 0 && x1 <= 1 && x2 >= 0 && x2 <= 1)
                || !Double.isFinite(y1) || !Double.isFinite(y2)) {
            throw new IllegalArgumentException("Bezier controls must be finite and x must be in [0, 1]");
        }
        return new CubicBezier(x1, y1, x2, y2);
    }

    private record CubicBezier(double x1, double y1, double x2, double y2) implements Easing {
        @Override
        public double apply(double progress) {
            if (progress <= 0 || progress >= 1) {
                return Math.clamp(progress, 0, 1);
            }
            return coordinate(y1, y2, parameter(progress));
        }

        @Override
        public double slope(double progress) {
            if (progress <= 0) {
                return endpointSlope(x1, y1, x2, y2, 0);
            }
            if (progress >= 1) {
                return endpointSlope(1 - x2, 1 - y2, 1 - x1, 1 - y1, 1);
            }
            double t = parameter(progress);
            double dx = derivative(x1, x2, t);
            return dx > 1e-8 ? derivative(y1, y2, t) / dx : Easing.super.slope(progress);
        }

        private double endpointSlope(double firstX, double firstY, double secondX, double secondY, int end) {
            if (firstX > 0) {
                return firstY / firstX;
            }
            if (firstY == 0) {
                if (secondX > 0) {
                    return secondY / secondX;
                }
                if (secondY == 0) {
                    return 1;
                }
            }
            return Easing.super.slope(end);
        }

        private double parameter(double progress) {
            double lower = 0;
            double upper = 1;
            double t = progress;
            double tolerance = 4 * Math.ulp(progress);
            for (int i = 0; i < 36; i++) {
                double error = coordinate(x1, x2, t) - progress;
                if (Math.abs(error) <= tolerance) {
                    break;
                }
                if (error < 0) {
                    lower = t;
                } else {
                    upper = t;
                }
                double derivative = derivative(x1, x2, t);
                double candidate = t - error / derivative;
                t = candidate > lower && candidate < upper ? candidate : (lower + upper) * 0.5;
            }
            return t;
        }

        private static double coordinate(double first, double second, double t) {
            double u = 1 - t;
            return (3 * u * u * t) * first + (3 * u * t * t) * second + t * t * t;
        }

        private static double derivative(double first, double second, double t) {
            double u = 1 - t;
            return 3 * (u * u * first + 2 * u * t * (second - first) + t * t * (1 - second));
        }
    }
}
