package dev.juicemod.client.list;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ListScrollMotionTest {
    @Test
    void primesFirstPixelAndAccumulatesWheelTargetsDuringMotion() {
        ListScrollMotion motion = new ListScrollMotion(10, 0);
        motion.add(20, 100);
        assertEquals(11, motion.prime());
        double moving = motion.advance(100, 40_000_000, 1, 26);
        assertTrue(moving > 11 && moving < 30);
        motion.add(20, 100);
        assertEquals(50, motion.advance(100, 2_000_000_000, 1, 26));
        assertTrue(motion.isAtRest());
    }

    @Test
    void retargetsAtBothEndpointsAndHandlesAShrinkingList() {
        ListScrollMotion motion = new ListScrollMotion(5, 0);
        motion.add(-30, 100);
        assertEquals(4, motion.prime());
        motion.advance(100, 40_000_000, 1, 26);
        motion.add(200, 100);
        double redirected = motion.advance(100, 80_000_000, 1, 26);
        assertTrue(redirected > 4 && redirected < 100);
        assertEquals(3, motion.advance(3, 110_000_000, 1, 26));
        assertTrue(motion.isAtRest());
    }
}
