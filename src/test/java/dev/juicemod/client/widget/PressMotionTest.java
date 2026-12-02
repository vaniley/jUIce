package dev.juicemod.client.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.juicemod.client.config.JuiceConfig;
import org.junit.jupiter.api.Test;

class PressMotionTest {
    private final JuiceConfig.Buttons options = JuiceConfig.defaults().buttons();

    @Test
    void compressesOnFirstFrameAndSpringsAboveRestAfterRelease() {
        PressMotion press = new PressMotion();
        press.trigger(0, true);
        press.advance(options, 0, 1, true, 0);
        assertTrue(press.value() >= 0.7);
        press.advance(options, 0.05, 1, true, 50_000_000);
        assertTrue(press.value() > 0.98);
        press.advance(options, 0.1, 1, false, 150_000_000);
        assertTrue(press.value() < 0);
        press.advance(options, 2, 1, false, 2_150_000_000L);
        assertEquals(0, press.value());
    }

    @Test
    void keyboardPulseReleasesAndAnExpiredTapDoesNotFlashAfterSuspending() {
        PressMotion press = new PressMotion();
        press.trigger(0, false);
        press.advance(options, 0.02, 1, true, 20_000_000);
        assertTrue(press.value() > 0.7);
        press.advance(options, 0.18, 1, true, 200_000_000);
        assertEquals(0, press.target());
        press.trigger(200_000_000, false);
        press.advance(options, 1, 1, false, 1_200_000_000);
        assertEquals(0, press.value());
    }
}
