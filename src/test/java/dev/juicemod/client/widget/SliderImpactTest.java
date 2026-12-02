package dev.juicemod.client.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.juicemod.client.config.JuiceConfig;
import org.junit.jupiter.api.Test;

class SliderImpactTest {
    @Test
    void flickingToEdgeTriggersSignedImpactWhileSlowDragDoesNot() {
        SliderImpactGesture gesture = new SliderImpactGesture();
        gesture.begin(50, 0.5, 0);
        assertEquals(0, gesture.drag(52, 0.52, 100, 4.0, 200_000_000L));

        // Slow drag to the right edge stays under threshold.
        gesture.begin(50, 0.5, 0);
        assertEquals(0, gesture.drag(100, 1.0, 100, 4.0, 180_000_000L));

        // Fast flick to the right edge triggers positive impact.
        gesture.begin(50, 0.5, 0);
        double right = gesture.drag(110, 1.0, 100, 4.0, 20_000_000L);
        assertTrue(right > 0.65 && right <= 1.0);

        // Fast flick to the left edge triggers negative impact.
        gesture.begin(60, 0.5, 0);
        double left = gesture.drag(0, 0.0, 100, 4.0, 20_000_000L);
        assertTrue(left < -0.65 && left >= -1.0);
    }

    @Test
    void waveOscillatesAndExpiresCleanly() {
        SliderImpactWave wave = new SliderImpactWave(0, 6.0, 0.5, 0.2, 14.0);
        assertEquals(6.0f, wave.offset(0), 1e-4f);
        assertFalse(wave.expired(100_000_000L));
        assertTrue(Math.abs(wave.offset(100_000_000L)) < 6.0f);
        assertTrue(wave.offsetY(10_000_000L) != 0);
        assertTrue(wave.tilt(10_000_000L) != 0);
        assertTrue(wave.expired(200_000_000L));
        assertEquals(0f, wave.offset(200_000_000L));
        assertEquals(0f, wave.offsetY(200_000_000L));
        assertEquals(0f, wave.tilt(200_000_000L));
    }

    @Test
    void sliderTrackSwellsViscouslyAndHandleSquashesOnImpact() {
        JuiceConfig config = JuiceConfig.defaults();
        SliderMotion motion = new SliderMotion(50);
        motion.advance(config, 50, false, false, false, true, 0);
        motion.advance(config, 50, false, false, false, true, 50_000_000L);
        assertTrue(motion.trackScale() > 1.0f && motion.trackScale() <= 1.03f);
        assertTrue(motion.trackHighlight() > 0);

        motion.impact(0.9);
        motion.advance(config, 100, true, true, true, true, 70_000_000L);
        assertTrue(motion.impactSquash() > 0);
        assertTrue(motion.trackBump(config.intensity()) > 0);
        assertFalse(motion.isAtRest());

        motion.advance(config, 100, true, false, false, false, 1_500_000_000L);
        assertTrue(motion.isAtRest());
    }
}
