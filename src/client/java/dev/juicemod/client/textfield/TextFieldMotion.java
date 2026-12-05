package dev.juicemod.client.textfield;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;
import java.util.ArrayList;
import java.util.Objects;

public final class TextFieldMotion {
    private static final long VANILLA_CARET_PHASE_MS = 300;
    private static final int MAX_GLYPHS = 32;
    private static final double PASTE_STAGGER_SECONDS = 0.012;
    private static final double MAX_STAGGER_SECONDS = 0.16;

    private final FrameClock focusClock = new FrameClock();
    private final FrameClock motionClock = new FrameClock();
    private final Spring focus = new Spring(0);
    private final Spring shakeX = new Spring(0);
    private final Spring shakeY = new Spring(0);
    private final ArrayList<GlyphState> glyphs = new ArrayList<>();
    private String knownValue;
    private int shakeDirection = 1;

    public float focus(JuiceConfig config, boolean focused, long now) {
        double target = focused ? 1 : 0;
        double elapsed = focusClock.step(now);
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

    public void onPress(JuiceConfig config, long now) {
        if (config.extended().reducedMotion()) {
            return;
        }
        syncClock(now);
        double kick = shakeAmplitude(config);
        if (kick <= 0) {
            return;
        }
        shakeY.snap(Math.clamp(shakeY.value() + kick * 1.15, -2.5, 2.5));
        shakeY.setTarget(0);
    }

    public void onInsert(JuiceConfig config, int start, int removedLength, int insertedLength, String updatedValue,
                         long now) {
        syncClock(now);
        knownValue = updatedValue;
        shiftGlyphs(start, removedLength, insertedLength);
        if (config.extended().reducedMotion()) {
            return;
        }
        double kick = shakeAmplitude(config);
        if (kick > 0) {
            shakeDirection = -shakeDirection;
            double pasteScale = Math.min(1.4, 1 + 0.08 * Math.max(0, insertedLength - 1));
            shakeX.snap(Math.clamp(shakeX.value() + shakeDirection * kick * 0.65 * pasteScale, -2.5, 2.5));
            shakeY.snap(Math.clamp(shakeY.value() + kick * 0.75 * pasteScale, -2.5, 2.5));
            shakeX.setTarget(0);
            shakeY.setTarget(0);
        }
        double lift = Math.min(14, config.extended().textCharLift() * config.intensity());
        if (lift <= 0 || insertedLength <= 0) {
            return;
        }
        int animateCount = Math.min(insertedLength, MAX_GLYPHS);
        int firstIndex = start + insertedLength - animateCount;
        for (int i = 0; i < animateCount; i++) {
            if (glyphs.size() >= MAX_GLYPHS) {
                glyphs.removeFirst();
            }
            double delay = Math.min(MAX_STAGGER_SECONDS, i * PASTE_STAGGER_SECONDS);
            glyphs.add(new GlyphState(firstIndex + i, lift, delay));
        }
    }

    public void onDelete(JuiceConfig config, int start, int removedLength, String updatedValue, long now) {
        syncClock(now);
        knownValue = updatedValue;
        shiftGlyphs(start, removedLength, 0);
        if (config.extended().reducedMotion()) {
            return;
        }
        double kick = shakeAmplitude(config);
        if (kick <= 0) {
            return;
        }
        shakeX.snap(Math.clamp(shakeX.value() - kick * 0.6, -2.5, 2.5));
        shakeY.snap(Math.clamp(shakeY.value() + kick * 0.4, -2.5, 2.5));
        shakeX.setTarget(0);
        shakeY.setTarget(0);
    }

    private void syncClock(long now) {
        if (motionClock.step(now) > 1.5) {
            shakeX.snap(0);
            shakeY.snap(0);
            glyphs.clear();
        }
    }

    public void advance(JuiceConfig config, String currentValue, long now) {
        if (!Objects.equals(knownValue, currentValue)) {
            knownValue = currentValue;
            glyphs.clear();
        }
        double elapsed = motionClock.step(now);
        if (config.extended().reducedMotion() || elapsed > 1.5) {
            shakeX.snap(0);
            shakeY.snap(0);
            glyphs.clear();
            return;
        }
        double speed = config.speed();
        double baseFreq = config.springFrequency();
        double baseDamping = config.dampingRatio();

        double shakeOmega = Math.min(1000, Math.max(32, baseFreq * 1.75) * speed);
        double shakeDamping = Math.clamp(baseDamping * 0.62, 0.35, 0.85);
        if (!shakeX.isAtRest()) {
            shakeX.advance(elapsed, shakeOmega, shakeDamping);
        }
        if (!shakeY.isAtRest()) {
            shakeY.advance(elapsed, shakeOmega, shakeDamping);
        }

        if (!glyphs.isEmpty()) {
            double liftOmega = Math.min(1000, Math.max(24, baseFreq * 1.35) * speed);
            double liftDamping = Math.clamp(baseDamping * 0.68, 0.42, 0.88);
            double alphaOmega = Math.min(1000, Math.max(28, baseFreq * 1.55) * speed);
            for (int i = glyphs.size() - 1; i >= 0; i--) {
                GlyphState state = glyphs.get(i);
                if (state.advance(elapsed, speed, liftOmega, liftDamping, alphaOmega)) {
                    glyphs.remove(i);
                }
            }
        }
    }

    public void resetMotion() {
        motionClock.reset();
        shakeX.snap(0);
        shakeY.snap(0);
        glyphs.clear();
        knownValue = null;
    }

    public float shakeX() {
        return (float) Math.clamp(shakeX.value(), -3, 3);
    }

    public float shakeY() {
        return (float) Math.clamp(shakeY.value(), -3, 3);
    }

    public boolean hasGlyphAnimations() {
        return !glyphs.isEmpty();
    }

    public Glyph glyphAt(int index) {
        for (int i = 0; i < glyphs.size(); i++) {
            GlyphState state = glyphs.get(i);
            if (state.index == index) {
                return new Glyph((float) state.lift.value(), (float) Math.clamp(state.alpha.value(), 0, 1));
            }
        }
        return null;
    }

    public boolean atRest() {
        return focus.isAtRest() && shakeX.isAtRest() && shakeY.isAtRest() && glyphs.isEmpty();
    }

    private void shiftGlyphs(int start, int removedLength, int insertedLength) {
        int delta = insertedLength - removedLength;
        int end = start + removedLength;
        for (int i = glyphs.size() - 1; i >= 0; i--) {
            GlyphState state = glyphs.get(i);
            if (state.index >= end) {
                state.index += delta;
            } else if (state.index >= start) {
                glyphs.remove(i);
            }
        }
    }

    private static double shakeAmplitude(JuiceConfig config) {
        return Math.min(2.5, config.extended().textShake() * config.intensity());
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

    public record Glyph(float offsetY, float alpha) {}

    private static final class GlyphState {
        private int index;
        private double delayRemaining;
        private final Spring lift;
        private final Spring alpha = new Spring(0);

        private GlyphState(int index, double initialLift, double delayRemaining) {
            this.index = index;
            this.delayRemaining = delayRemaining;
            this.lift = new Spring(initialLift);
            this.lift.setTarget(0);
            this.alpha.setTarget(1);
        }

        private boolean advance(double elapsed, double speed, double liftOmega, double liftDamping, double alphaOmega) {
            double step = elapsed;
            if (delayRemaining > 0) {
                double consumed = Math.min(delayRemaining, step * speed);
                delayRemaining -= consumed;
                step -= consumed / Math.max(0.01, speed);
                if (step <= 0) {
                    return false;
                }
            }
            lift.advance(step, liftOmega, liftDamping);
            alpha.advance(step, alphaOmega, 1);
            return lift.isAtRest() && alpha.isAtRest();
        }
    }
}
