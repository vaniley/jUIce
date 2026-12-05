package dev.juicemod.client.textfield;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.juicemod.client.config.ConfigOption;
import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.config.Preset;
import org.junit.jupiter.api.Test;

class TextFieldMotionTest {
    private static final JuiceConfig CONFIG = JuiceConfig.defaults();
    private static final int CURSOR = 0xffc7ddee;

    @Test
    void preservesCaretColorAndImmediateFocusVisibility() {
        assertEquals(CURSOR, TextFieldMotion.caretColor(CONFIG, CURSOR, 0));
        assertEquals(CURSOR, TextFieldMotion.caretColor(CONFIG, CURSOR, 150));
        assertEquals(CURSOR, TextFieldMotion.caretColor(CONFIG, CURSOR, 450));
        for (long time : new long[]{275, 299, 600, 635}) {
            int animated = TextFieldMotion.caretColor(CONFIG, CURSOR, time);
            int alpha = animated >>> 24;
            assertEquals(CURSOR & 0x00ffffff, animated & 0x00ffffff);
            assertTrue(alpha >= 190 && alpha < 255);
        }
    }

    @Test
    void redirectsFocusFadeAndSettlesAfterLongFrame() {
        TextFieldMotion motion = new TextFieldMotion();
        assertEquals(0, motion.focus(CONFIG, true, 0));
        float active = motion.focus(CONFIG, true, 50_000_000);
        assertTrue(active > 0 && active < 1);
        assertEquals(active, motion.focus(CONFIG, false, 50_000_000));
        assertEquals(0, motion.focus(CONFIG, false, 2_000_000_000));
        assertTrue(motion.atRest());
    }

    @Test
    void clampsExtremeFrequencyAndSpeed() {
        JuiceConfig extreme = new JuiceConfig(JuiceConfig.VERSION, CONFIG.preset(), true, 0.01,
                ConfigOption.SPEED.maximum(), ConfigOption.SPRING_FREQUENCY.maximum(), 1, false,
                CONFIG.buttons(), CONFIG.sliders(), CONFIG.inventory(), CONFIG.extended());
        TextFieldMotion motion = new TextFieldMotion();
        motion.focus(extreme, true, 0);
        float active = motion.focus(extreme, true, 16_000_000);
        assertTrue(active > 0 && active <= 1);
    }

    @Test
    void shakesOnPressAndTypingAndSettlesToRest() {
        TextFieldMotion motion = new TextFieldMotion();
        motion.onPress(CONFIG, 0);
        motion.advance(CONFIG, "", 0);
        assertTrue(motion.shakeY() > 0);
        assertEquals(0, motion.shakeX());

        motion.advance(CONFIG, "", 600_000_000L);
        assertEquals(0, motion.shakeY());

        motion.onInsert(CONFIG, 0, 0, 1, "a", 610_000_000L);
        motion.advance(CONFIG, "a", 610_000_000L);
        float firstX = motion.shakeX();
        assertTrue(firstX != 0 && motion.shakeY() > 0);

        motion.onInsert(CONFIG, 1, 0, 1, "ab", 630_000_000L);
        motion.advance(CONFIG, "ab", 630_000_000L);
        assertTrue(Math.signum(motion.shakeX()) != Math.signum(firstX));

        motion.advance(CONFIG, "ab", 1_600_000_000L);
        assertEquals(0, motion.shakeX());
        assertEquals(0, motion.shakeY());
        assertTrue(motion.atRest());
    }

    @Test
    void animatesInsertedGlyphsFromBelowAndTransparentToOpaque() {
        TextFieldMotion motion = new TextFieldMotion();
        motion.onInsert(CONFIG, 0, 0, 1, "a", 0);
        motion.advance(CONFIG, "a", 0);
        TextFieldMotion.Glyph initial = motion.glyphAt(0);
        assertNotNull(initial);
        assertTrue(initial.offsetY() > 1.0f);
        assertEquals(0f, initial.alpha());

        motion.advance(CONFIG, "a", 25_000_000L);
        TextFieldMotion.Glyph rising = motion.glyphAt(0);
        assertNotNull(rising);
        assertTrue(rising.offsetY() < initial.offsetY());
        assertTrue(rising.alpha() > 0f && rising.alpha() < 1f);

        // Inserting at index 0 shifts the existing animated glyph from 0 to 1.
        motion.onInsert(CONFIG, 0, 0, 1, "xa", 30_000_000L);
        motion.advance(CONFIG, "xa", 30_000_000L);
        assertNotNull(motion.glyphAt(0));
        assertNotNull(motion.glyphAt(1));

        // Deleting index 0 shifts index 1 back to 0.
        motion.onDelete(CONFIG, 0, 1, "a", 35_000_000L);
        motion.advance(CONFIG, "a", 35_000_000L);
        assertNotNull(motion.glyphAt(0));
        assertNull(motion.glyphAt(1));

        // Programmatic replacement clears transient glyph animations.
        motion.advance(CONFIG, "reset", 40_000_000L);
        assertFalse(motion.hasGlyphAnimations());

        // Settles completely over time.
        motion.onInsert(CONFIG, 5, 0, 1, "reset!", 50_000_000L);
        for (long t = 66_000_000L; t <= 1_000_000_000L; t += 16_000_000L) {
            motion.advance(CONFIG, "reset!", t);
        }
        assertFalse(motion.hasGlyphAnimations());
        assertNull(motion.glyphAt(5));
    }

    @Test
    void reducedMotionSuppressesShakeAndGlyphPop() {
        JuiceConfig reduced = CONFIG.select(Preset.REDUCED_MOTION);
        TextFieldMotion motion = new TextFieldMotion();
        motion.onPress(reduced, 0);
        motion.onInsert(reduced, 0, 0, 1, "a", 10_000_000L);
        motion.advance(reduced, "a", 10_000_000L);
        assertEquals(0, motion.shakeX());
        assertEquals(0, motion.shakeY());
        assertFalse(motion.hasGlyphAnimations());
    }
}
