package dev.juicemod.client.textfield;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

public final class TextFieldMotion {
    private static final long VANILLA_CARET_PHASE_MS = 300;
    private final FrameClock clock = new FrameClock();
    private final Spring focus = new Spring(0);

    public float focus(JuiceConfig config, boolean focused, long now) {
        double target = focused ? 1 : 0;
        double elapsed = clock.step(now);
        if (elapsed > 1.5) {
            focus.snap(target);
        } else {
            focus.setTarget(target);
            double frequency = Math.min(1000, config.springFrequency() * config.speed()
                    * (2.1 - 0.8 * Math.min(1, config.intensity())));
            focus.advance(elapsed, frequency, 1);
        }
        return (float) Math.clamp(focus.value(), 0, 1);
    }

    public boolean atRest() {
        return focus.isAtRest();
    }

    public static int caretColor(JuiceConfig config, int color, long elapsedMillis) {
        if (elapsedMillis < 0 || (elapsedMillis / VANILLA_CARET_PHASE_MS) % 2 != 0) {
            return color;
        }
        long phase = elapsedMillis % VANILLA_CARET_PHASE_MS;
        long edge = VANILLA_CARET_PHASE_MS - phase;
        if (elapsedMillis >= VANILLA_CARET_PHASE_MS * 2) {
            edge = Math.min(edge, phase);
        }
        double progress = Math.clamp(edge * config.speed() / 55, 0, 1);
        double amount = config.extended().textCaretFade() * Math.min(1, config.intensity());
        double smooth = progress * progress * (3 - 2 * progress);
        int alpha = (int) Math.round((color >>> 24) * (1 - amount * (1 - smooth)));
        return (color & 0x00ffffff) | (alpha << 24);
    }
}
