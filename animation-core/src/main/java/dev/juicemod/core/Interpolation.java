package dev.juicemod.core;

public final class Interpolation {
    private Interpolation() {}

    public static double lerp(double from, double to, double progress) {
        return from * (1 - progress) + to * progress;
    }

    public static double damp(double value, double target, double rate, double seconds) {
        if (!Double.isFinite(value) || !Double.isFinite(target)
                || !Double.isFinite(rate) || rate < 0 || !Double.isFinite(seconds) || seconds < 0) {
            throw new IllegalArgumentException("Damping requires finite values and nonnegative rate and time");
        }
        return lerp(value, target, -Math.expm1(-rate * seconds));
    }

    public static Point lerp(Point from, Point to, double progress) {
        return new Point(lerp(from.x, to.x, progress), lerp(from.y, to.y, progress));
    }

    public static Transform lerp(Transform from, Transform to, double progress) {
        return new Transform(
                lerp(from.x, to.x, progress),
                lerp(from.y, to.y, progress),
                lerp(from.scaleX, to.scaleX, progress),
                lerp(from.scaleY, to.scaleY, progress),
                lerp(from.rotationDegrees, to.rotationDegrees, progress),
                lerp(from.opacity, to.opacity, progress)
        );
    }

    /** Interpolates straight ARGB channels in sRGB space. */
    public static int lerpArgb(int from, int to, double progress) {
        double t = Math.clamp(progress, 0, 1);
        return argb(
                lerp(channel(from, 24), channel(to, 24), t),
                lerp(channel(from, 16), channel(to, 16), t),
                lerp(channel(from, 8), channel(to, 8), t),
                lerp(channel(from, 0), channel(to, 0), t)
        );
    }

    static int channel(int argb, int shift) {
        return (argb >>> shift) & 0xFF;
    }

    static int argb(double alpha, double red, double green, double blue) {
        return byteValue(alpha) << 24 | byteValue(red) << 16 | byteValue(green) << 8 | byteValue(blue);
    }

    private static int byteValue(double channel) {
        return (int) Math.round(Math.clamp(channel, 0, 255));
    }

    public record Point(double x, double y) {}

    public record Transform(double x, double y, double scaleX, double scaleY, double rotationDegrees, double opacity) {}
}
