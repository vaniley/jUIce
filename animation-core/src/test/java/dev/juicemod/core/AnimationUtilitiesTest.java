package dev.juicemod.core;

import org.junit.jupiter.api.Test;

import static dev.juicemod.core.AnimationChannels.Channel.BRIGHTNESS;
import static dev.juicemod.core.AnimationChannels.Channel.SCALE;
import static dev.juicemod.core.AnimationChannels.Channel.SHINE;
import static dev.juicemod.core.AnimationChannels.Channel.TRANSLATION_X;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class AnimationUtilitiesTest {
    @Test
    void evaluatesNamedCurvesAndBezierControlPoints() {
        assertEquals(0, Easings.EASE_IN.apply(0));
        assertEquals(1, Easings.EASE_IN.apply(1));
        assertTrue(Easings.EASE_IN.apply(0.5) < 0.5);
        assertTrue(Easings.EASE_OUT.apply(0.5) > 0.5);
        assertEquals(0.5, Easings.EASE_IN_OUT.apply(0.5), 1e-12);
        assertEquals(1 - Easings.EASE_IN.apply(0.8), Easings.EASE_OUT.apply(0.2), 1e-12);
        Easing cubic = Easings.cubicBezier(1d / 3, 0, 2d / 3, 0);
        assertEquals(0.125, cubic.apply(0.5), 1e-12);
        assertEquals(0.75, cubic.slope(0.5), 1e-12);
        Easing overshoot = Easings.cubicBezier(0.25, 2, 0.75, 2);
        assertTrue(overshoot.apply(0.6) > 1);
        assertThrows(IllegalArgumentException.class, () -> Easings.cubicBezier(-0.1, 0, 0.2, 1));
        assertThrows(IllegalArgumentException.class, () -> Easings.cubicBezier(0.1, Double.NaN, 0.2, 1));
    }

    @Test
    void interpolatesScalarsCoordinatesColorsAndTransforms() {
        assertEquals(2, Interpolation.lerp(-4, 4, 0.75));
        assertEquals(0, Interpolation.lerp(-Double.MAX_VALUE, Double.MAX_VALUE, 0.5));
        assertEquals(0x80808080, Interpolation.lerpArgb(0, 0xFFFFFFFF, 0.5));
        var from = new Interpolation.Point(0, 4);
        var to = new Interpolation.Point(4, 8);
        assertEquals(new Interpolation.Point(1, 5), Interpolation.lerp(from, to, 0.25));
        var original = new Interpolation.Transform(0, 0, 1, 1, 0, 0);
        var target = new Interpolation.Transform(2, 4, 3, 5, 2, 1);
        var midpoint = new Interpolation.Transform(1, 2, 2, 3, 1, 0.5);
        assertEquals(midpoint, Interpolation.lerp(original, target, 0.5));
    }

    @Test
    void exponentialDampingIsIndependentOfFrameSubdivision() {
        double slow = Interpolation.damp(0, 1, 20, 0.1);
        double fast = 0;
        for (int i = 0; i < 24; i++) {
            fast = Interpolation.damp(fast, 1, 20, 0.1 / 24);
        }
        assertEquals(slow, fast, 1e-12);
        assertEquals(1, Interpolation.damp(0, 1, 20, Double.MAX_VALUE));
        assertEquals(0, Interpolation.damp(0, 1, 0, Double.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> Interpolation.damp(0, 1, -1, 1));
    }

    @Test
    void channelsRemainIndependentAndReturnToNeutralOnReset() {
        var channels = new AnimationChannels();
        assertTrue(channels.isAtRest());
        assertEquals(1, channels.value(SCALE));
        assertEquals(1, channels.value(BRIGHTNESS));
        assertEquals(0, channels.value(SHINE));
        assertEquals(0xFFFFFFFF, channels.colorValue());
        Spring scale = channels.spring(SCALE);
        scale.setTarget(1.05);
        scale.advance(0.1, 20, 1);
        channels.spring(TRANSLATION_X).snap(4);
        channels.color().setTarget(0xFF123456);
        assertFalse(channels.isAtRest());
        assertTrue(channels.value(SCALE) > 1);
        assertEquals(4, channels.value(TRANSLATION_X));
        assertEquals(0xFF123456, channels.color().advance(10, 20, 1));
        channels.reset();
        assertEquals(1, scale.value());
        assertEquals(0, channels.value(TRANSLATION_X));
        assertEquals(0xFFFFFFFF, channels.colorValue());
        assertTrue(channels.isAtRest());
    }

    @Test
    void clockHandlesDuplicatesLongFramesFocusResetAndWrapAround() {
        FrameClock clock = new FrameClock();
        assertEquals(0, clock.step(0));
        assertEquals(0, clock.step(0));
        assertEquals(0, clock.step(-100));
        assertEquals(0.016, clock.step(16_000_000), 1e-12);
        assertEquals(4.0, clock.step(4_016_000_000L), 1e-12);
        clock.reset();
        assertEquals(0, clock.step(Long.MAX_VALUE - 100));
        assertEquals(2e-7, clock.step(Long.MIN_VALUE + 99), 1e-15);
    }
}
