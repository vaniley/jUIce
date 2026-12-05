package dev.juicemod.client.hud;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Pure visual spring entrance for audible HUD subtitle rows.
 */
public final class SubtitleMotion {
    private static final double MIN_OMEGA = 0.001;
    private static final double MAX_OMEGA = 1000.0;
    private static final double MIN_DAMPING = 0.001;
    private static final double MAX_DAMPING = 10.0;

    private final FrameClock clock = new FrameClock();
    private final Map<Object, Entry> entries = new IdentityHashMap<>();

    public record Pose(float offsetX, float scale) {
        public static final Pose IDENTITY = new Pose(0f, 1f);

        public boolean isIdentity() {
            return Math.abs(offsetX) < 0.02f && Math.abs(scale - 1f) < 0.0005f;
        }
    }

    private static final class Entry {
        final Spring offsetX;
        final Spring scale;
        boolean seen;

        Entry(double initialOffsetX, double initialScale) {
            this.offsetX = new Spring(initialOffsetX);
            this.scale = new Spring(initialScale);
            this.seen = true;
        }
    }

    public double beginFrame(long now, JuiceConfig config) {
        double elapsed = clock.step(now);
        if (elapsed > 1.5) {
            entries.clear();
            return 0.0;
        }
        for (Entry entry : entries.values()) {
            entry.seen = false;
        }
        return elapsed * Math.max(0.0, config.speed());
    }

    public Pose sample(Object subtitleKey, double delta, JuiceConfig config) {
        if (subtitleKey == null) {
            return Pose.IDENTITY;
        }
        boolean active = isActive(config);
        double strength = Math.min(2.0, Math.max(0.0, config.intensity()));

        Entry entry = entries.get(subtitleKey);
        if (entry == null) {
            entry = new Entry(
                active ? 18.0 * strength : 0.0,
                active ? 1.0 - 0.06 * Math.min(1.4, strength) : 1.0
            );
            entries.put(subtitleKey, entry);
        }
        entry.seen = true;

        if (!active) {
            entry.offsetX.snap(0);
            entry.scale.snap(1);
            return Pose.IDENTITY;
        }

        if (delta > 0) {
            double omega = clamp(config.springFrequency() * 1.25, MIN_OMEGA, MAX_OMEGA);
            double damping = clamp(Math.max(0.75, config.dampingRatio()), MIN_DAMPING, MAX_DAMPING);
            entry.offsetX.setTarget(0);
            entry.scale.setTarget(1);
            entry.offsetX.advance(delta, omega, damping);
            entry.scale.advance(delta, omega, damping);
        }

        Pose pose = new Pose((float) entry.offsetX.value(), (float) entry.scale.value());
        return pose.isIdentity() && entry.offsetX.isAtRest() && entry.scale.isAtRest() ? Pose.IDENTITY : pose;
    }

    public void endFrame() {
        Iterator<Entry> iterator = entries.values().iterator();
        while (iterator.hasNext()) {
            if (!iterator.next().seen) {
                iterator.remove();
            }
        }
    }

    public void reset() {
        entries.clear();
        clock.reset();
    }

    private static boolean isActive(JuiceConfig config) {
        return config.enabled()
            && config.intensity() > 0
            && !config.extended().reducedMotion()
            && config.extended().subtitles();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
