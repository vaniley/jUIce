package dev.juicemod.client.textfield;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.juicemod.client.config.JuiceConfig;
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
}
