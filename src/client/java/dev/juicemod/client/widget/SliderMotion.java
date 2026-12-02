package dev.juicemod.client.widget;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

public final class SliderMotion {
    private final FrameClock clock = new FrameClock();
    private final Spring position;
    private final Spring hover = new Spring(0);
    private final Spring stretch = new Spring(0);
    private final Spring trackScale = new Spring(1);
    private final Spring trackHover = new Spring(0);
    private final Spring impactSquash = new Spring(0);
    private final Spring trackBump = new Spring(0);
    private float visualOffset;

    public SliderMotion(int x) {
        position = new Spring(x);
    }

    public void impact(double force) {
        impactSquash.snap(Math.min(1.5, Math.abs(force)));
        impactSquash.setTarget(0);
        trackBump.snap(Math.clamp(force, -1.5, 1.5));
        trackBump.setTarget(0);
    }

    public void advance(JuiceConfig config, int x, boolean endpoint, boolean dragging, boolean handleHighlighted,
                        boolean trackHighlighted, long now) {
        double elapsed = clock.step(now);
        double delta = elapsed * config.speed();
        double frequency = config.springFrequency();
        JuiceConfig.Sliders sliders = config.sliders();
        if (elapsed > 1.5) {
            hover.snap(0);
            stretch.snap(0);
            trackScale.snap(1);
            trackHover.snap(0);
            impactSquash.snap(0);
            trackBump.snap(0);
            position.snap(x);
            delta = 0;
        }
        boolean reduceMotion = config.extended().reducedMotion();
        double maxLag = sliders.maxLag();
        if (reduceMotion || !sliders.settle() || dragging || endpoint || maxLag == 0) {
            position.snap(x);
        } else {
            double lag = position.value() - x;
            if (Math.abs(lag) > maxLag) {
                position.snap(x + Math.clamp(lag, -maxLag, maxLag));
            }
            step(position, x, delta, frequency * 1.5, 1);
        }
        visualOffset = (float) Math.clamp(position.value() - x, -maxLag, maxLag);
        step(hover, handleHighlighted || dragging ? 1 : 0, delta, frequency, 1);
        step(trackHover, trackHighlighted || dragging ? 1 : 0, delta, frequency * 0.85, 1);
        if (reduceMotion) {
            stretch.snap(0);
            trackScale.snap(1);
            impactSquash.snap(0);
            trackBump.snap(0);
        } else {
            step(stretch, dragging ? sliders.dragStretch() * config.intensity() : 0, delta,
                    frequency * 1.4, config.dampingRatio());
            double targetTrack = (trackHighlighted || dragging)
                    ? 1 + (sliders.trackScale() - 1) * config.intensity() : 1;
            // Viscous overdamped response so the slider body swells smoothly without jitter.
            step(trackScale, targetTrack, delta, frequency * 0.58, 1.18);
            step(impactSquash, 0, delta, frequency * 1.35, 0.55);
            step(trackBump, 0, delta, frequency * 1.15, 0.65);
        }
    }

    public float offset() { return visualOffset; }
    public float stretch() { return (float) stretch.value(); }
    public double highlight() { return hover.value(); }
    public float trackScale() { return (float) Math.clamp(trackScale.value(), 0.85, 1.6); }
    public double trackHighlight() { return trackHover.value(); }
    public float impactSquash() { return (float) Math.clamp(impactSquash.value(), 0, 1.5); }
    public float trackBump(double intensity) { return (float) Math.clamp(trackBump.value() * 2.2 * intensity, -8, 8); }
    public double velocity() { return position.velocity(); }

    public boolean isAtRest() {
        return visualOffset == 0 && position.isAtRest() && hover.isAtRest() && stretch.isAtRest()
                && trackScale.isAtRest() && trackHover.isAtRest() && impactSquash.isAtRest() && trackBump.isAtRest();
    }

    private static void step(Spring spring, double target, double delta, double frequency, double damping) {
        spring.setTarget(target);
        if (!spring.isAtRest()) {
            spring.advance(delta, frequency, damping);
        }
    }
}
