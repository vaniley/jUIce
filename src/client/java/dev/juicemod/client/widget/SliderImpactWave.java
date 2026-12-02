package dev.juicemod.client.widget;

/** A bounded visual impulse with a finite lifetime and a continuous return to rest. */
record SliderImpactWave(long started, double distance, double verticalRatio, double durationSeconds,
                        double frequency) {
    SliderImpactWave(long started, double distance, double durationSeconds, double frequency) {
        this(started, distance, 0, durationSeconds, frequency);
    }

    float offset(long now) {
        double elapsed = (now - started) * 1e-9;
        double envelope = envelope(elapsed);
        return envelope == 0 ? 0 : (float) (distance * envelope * Math.cos(2 * Math.PI * frequency * elapsed));
    }

    float offsetY(long now) {
        if (verticalRatio <= 0) {
            return 0;
        }
        double elapsed = (now - started) * 1e-9;
        double envelope = envelope(elapsed);
        return envelope == 0 ? 0
                : (float) (distance * verticalRatio * 0.45 * envelope
                        * Math.sin(2 * Math.PI * frequency * 1.37 * elapsed));
    }

    float tilt(long now) {
        if (verticalRatio <= 0) {
            return 0;
        }
        double elapsed = (now - started) * 1e-9;
        double envelope = envelope(elapsed);
        return envelope == 0 ? 0
                : (float) Math.clamp(distance * verticalRatio * 0.0007 * envelope
                        * Math.sin(2 * Math.PI * frequency * 0.85 * elapsed), -0.015, 0.015);
    }

    private double envelope(double elapsed) {
        double progress = elapsed / durationSeconds;
        if (progress < 0 || progress >= 1) {
            return 0;
        }
        double remaining = 1 - progress;
        return remaining * remaining * Math.exp(-2.2 * progress);
    }

    boolean expired(long now) {
        return (now - started) * 1e-9 >= durationSeconds;
    }
}
