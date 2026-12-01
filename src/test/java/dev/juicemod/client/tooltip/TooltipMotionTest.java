package dev.juicemod.client.tooltip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TooltipMotionTest {
    @Test
    void showStartsReadableAndChangesSizeWithoutRestartingOpacity() {
        TooltipMotion motion = new TooltipMotion();
        Object screen = new Object();
        motion.sample(screen, 90, 20, 0, 1, 1, false);
        assertEquals(0.78, motion.opacity(), 1e-8);
        assertTrue(motion.scale() < 1);
        motion.sample(screen, 90, 20, 150_000_000, 1, 1, false);
        assertEquals(1, motion.scale());
        motion.sample(screen, 250, 40, 180_000_000, 1, 1, false);
        assertEquals(1, motion.opacity());
        assertTrue(motion.scale() >= 0.99f && motion.scale() < 1);
        motion.sample(screen, 250, 40, 340_000_000, 1, 1, false);
        assertEquals(1, motion.scale());
    }

    @Test
    void disappearanceAndScreenChangesRestartTheFade() {
        TooltipMotion motion = new TooltipMotion();
        Object first = new Object();
        Object second = new Object();
        motion.sample(first, 90, 20, 0, 1, 1, true);
        assertEquals(1, motion.scale());
        motion.sample(first, 90, 20, 200_000_000, 1, 1, true);
        assertEquals(1, motion.opacity());
        motion.sample(second, 90, 20, 300_000_000, 1, 1, true);
        assertEquals(0.78, motion.opacity(), 1e-8);
        motion.hide();
        motion.sample(second, 90, 20, 600_000_000, 1, 1, true);
        assertEquals(0.78, motion.opacity(), 1e-8);
    }
}
