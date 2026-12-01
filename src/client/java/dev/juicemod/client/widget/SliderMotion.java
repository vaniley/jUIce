package dev.juicemod.client.widget;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

public final class SliderMotion {
    private final FrameClock clock = new FrameClock();
    private final Spring position;
    private final Spring hover = new Spring(0);
    private final Spring stretch = new Spring(0);
    private float visualOffset;

    public SliderMotion(int x) {
        position = new Spring(x);
    }

    public void advance(JuiceConfig config, int x, boolean endpoint, boolean dragging, boolean highlighted,
                        long now) {
        double elapsed = clock.step(now);
        double delta = elapsed * config.speed();
        double frequency = config.springFrequency();
        JuiceConfig.Sliders sliders = config.sliders();
        if (elapsed > 1.5) {
            hover.snap(0);
            stretch.snap(0);
            position.snap(x);
            delta = 1.5 * config.speed();
        }
        boolean reduceMotion = config.extended().reducedMotion();
        if (reduceMotion || !sliders.settle() || dragging || endpoint || Math.abs(position.value() - x) > 2) {
            position.snap(x);
        } else {
            step(position, x, delta, frequency * 1.5, 1);
        }
        visualOffset = (float) (position.value() - x);
        step(hover, highlighted || dragging ? 1 : 0, delta, frequency, 1);
        if (reduceMotion) {
            stretch.snap(0);
        } else {
            step(stretch, dragging ? sliders.dragStretch() * config.intensity() : 0, delta,
                    frequency * 1.4, config.dampingRatio());
        }
    }

    public float offset() { return visualOffset; }
    public float stretch() { return (float) stretch.value(); }
    public double highlight() { return hover.value(); }
    public double velocity() { return position.velocity(); }

    private static void step(Spring spring, double target, double delta, double frequency, double damping) {
        spring.setTarget(target);
        if (!spring.isAtRest()) {
            spring.advance(delta, frequency, damping);
        }
    }
}
