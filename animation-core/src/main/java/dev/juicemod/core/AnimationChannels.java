package dev.juicemod.core;

/** Independent, lazily allocated channels for one effect or UI element. */
public final class AnimationChannels {
    public enum Channel {
        SCALE(1),
        TRANSLATION_X(0),
        TRANSLATION_Y(0),
        ROTATION(0),
        OPACITY(1),
        BRIGHTNESS(1),
        HIGHLIGHT(0),
        SHINE(0),
        PROGRESS(0);

        private final double neutral;

        Channel(double neutral) {
            this.neutral = neutral;
        }
    }

    private static final Channel[] CHANNELS = Channel.values();
    private Spring[] springs;
    private ColorSpring color;

    public Spring spring(Channel channel) {
        if (springs == null) {
            springs = new Spring[CHANNELS.length];
        }
        int ordinal = channel.ordinal();
        Spring spring = springs[ordinal];
        if (spring == null) {
            spring = springs[ordinal] = new Spring(channel.neutral);
        }
        return spring;
    }

    public double value(Channel channel) {
        Spring spring = springs == null ? null : springs[channel.ordinal()];
        return spring == null ? channel.neutral : spring.value();
    }

    public ColorSpring color() {
        if (color == null) {
            color = new ColorSpring();
        }
        return color;
    }

    public int colorValue() {
        return color == null ? 0xFFFFFFFF : color.value();
    }

    public boolean isAtRest() {
        if (springs != null) {
            for (Spring spring : springs) {
                if (spring != null && !spring.isAtRest()) {
                    return false;
                }
            }
        }
        return color == null || color.isAtRest();
    }

    /** Returns every channel to its neutral value while retaining instantiated handles. */
    public void reset() {
        if (springs != null) {
            for (int i = 0; i < springs.length; i++) {
                Spring spring = springs[i];
                if (spring != null) {
                    spring.snap(CHANNELS[i].neutral);
                }
            }
        }
        if (color != null) {
            color.snap(0xFFFFFFFF);
        }
    }

    public static final class ColorSpring {
        private final Spring alpha = new Spring(255);
        private final Spring red = new Spring(255);
        private final Spring green = new Spring(255);
        private final Spring blue = new Spring(255);

        private ColorSpring() {}

        public int value() {
            return Interpolation.argb(alpha.value(), red.value(), green.value(), blue.value());
        }

        public void setTarget(int argb) {
            alpha.setTarget(Interpolation.channel(argb, 24));
            red.setTarget(Interpolation.channel(argb, 16));
            green.setTarget(Interpolation.channel(argb, 8));
            blue.setTarget(Interpolation.channel(argb, 0));
        }

        public int advance(double seconds, double omega, double dampingRatio) {
            alpha.advance(seconds, omega, dampingRatio);
            red.advance(seconds, omega, dampingRatio);
            green.advance(seconds, omega, dampingRatio);
            blue.advance(seconds, omega, dampingRatio);
            return value();
        }

        public boolean isAtRest() {
            return alpha.isAtRest() && red.isAtRest() && green.isAtRest() && blue.isAtRest();
        }

        public void snap(int argb) {
            alpha.snap(Interpolation.channel(argb, 24));
            red.snap(Interpolation.channel(argb, 16));
            green.snap(Interpolation.channel(argb, 8));
            blue.snap(Interpolation.channel(argb, 0));
        }
    }
}
