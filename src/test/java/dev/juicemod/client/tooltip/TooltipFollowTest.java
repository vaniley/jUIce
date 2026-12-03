package dev.juicemod.client.tooltip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TooltipFollowTest {
    private static final long FRAME = 16_666_667L;

    private static void sample(TooltipFollow follow, long frame, double cursorX, double cursorY) {
        follow.sample(frame * FRAME, cursorX, cursorY, (int) cursorX + 12, (int) cursorY - 12, 110, 30,
                1, 1, 26, 0.84, 3, 3.5);
    }

    @Test
    void firstFrameIsAttachedAndLevel() {
        TooltipFollow follow = new TooltipFollow();
        sample(follow, 0, 100, 60);
        assertFalse(follow.isMoving());
        assertEquals(112, follow.pivotX());
        assertEquals(48, follow.pivotY());
    }

    @Test
    void downwardFlickTrailsTheAnchorAndSwingsTheFarSideUp() {
        TooltipFollow follow = new TooltipFollow();
        sample(follow, 0, 100, 60);
        double maxLag = 0;
        double minRotation = 0;
        for (int frame = 1; frame <= 6; frame++) {
            sample(follow, frame, 100, 60 + frame * 7);
            assertTrue(follow.offsetY() <= 0, "The anchor trails above a cursor moving down");
            assertTrue(Math.abs(follow.offsetY()) <= 3.0001f, "Lag stays within the configured distance");
            maxLag = Math.max(maxLag, -follow.offsetY());
            minRotation = Math.min(minRotation, follow.rotation());
        }
        assertTrue(maxLag > 1, "A fast move produces visible lag");
        assertTrue(minRotation < -Math.toRadians(0.5), "The far side lags upward (counterclockwise)");
        assertTrue(minRotation >= -Math.atan(6 / Math.hypot(110, 30)) - 1e-6, "Swing respects the edge limit");
    }

    @Test
    void sidewaysFlickSwingsTheBottomBehind() {
        TooltipFollow follow = new TooltipFollow();
        sample(follow, 0, 100, 60);
        double maxRotation = 0;
        for (int frame = 1; frame <= 5; frame++) {
            sample(follow, frame, 100 + frame * 10, 60);
            maxRotation = Math.max(maxRotation, follow.rotation());
        }
        assertTrue(maxRotation > Math.toRadians(0.2), "Moving right swings the lower edge to the left");
    }

    @Test
    void settlesToRestAfterTheCursorStops() {
        TooltipFollow follow = new TooltipFollow();
        sample(follow, 0, 100, 60);
        for (int frame = 1; frame <= 6; frame++) {
            sample(follow, frame, 100, 60 + frame * 7);
        }
        for (int frame = 7; frame <= 120; frame++) {
            sample(follow, frame, 100, 102);
        }
        assertFalse(follow.isMoving());
    }

    @Test
    void stableAcrossFrameRates() {
        double low = peakRotation(30);
        double high = peakRotation(240);
        assertTrue(Math.abs(low - high) < Math.toRadians(0.6), "Peak swing barely depends on frame rate");
    }

    @Test
    void detachedOrDisabledTooltipsStayStill() {
        TooltipFollow follow = new TooltipFollow();
        follow.sample(0, 100, 60, 300, 200, 110, 30, 1, 1, 26, 0.84, 3, 3.5);
        follow.sample(FRAME, 100, 90, 300, 200, 110, 30, 1, 1, 26, 0.84, 3, 3.5);
        assertFalse(follow.isMoving(), "A tooltip far from the cursor is not cursor-anchored");

        TooltipFollow disabled = new TooltipFollow();
        disabled.sample(0, 100, 60, 112, 48, 110, 30, 1, 1, 26, 0.84, 0, 0);
        disabled.sample(FRAME, 100, 90, 112, 78, 110, 30, 1, 1, 26, 0.84, 0, 0);
        assertFalse(disabled.isMoving());
    }

    @Test
    void hingeFlipStartsAttachedAndLevel() {
        TooltipFollow follow = new TooltipFollow();
        sampleAt(follow, 0, 170, 50);
        for (int frame = 1; frame <= 4; frame++) {
            sampleAt(follow, frame, 170 + frame * 4, 50);
        }
        assertTrue(follow.isMoving());
        sampleAt(follow, 5, 300, 50);
        assertFalse(follow.isMoving(), "A tooltip that flips sides starts attached and level");
        assertEquals(310, follow.pivotX());
        assertEquals(40, follow.pivotY());
    }

    @Test
    void clipKeepsTheTooltipInsideTheViewport() {
        TooltipFollow follow = new TooltipFollow();
        sampleAtEdge(follow, 0, 270, 50);
        for (int frame = 1; frame <= 5; frame++) {
            sampleAtEdge(follow, frame, 270 - frame * 6, 50);
        }
        assertTrue(follow.offsetX() > 0, "Leftward motion lets the tooltip trail to the right");
        follow.clipTo(360, 300);
        double cos = Math.cos(follow.rotation());
        double sin = Math.sin(follow.rotation());
        for (double cx : new double[] {250, 360}) {
            for (double cy : new double[] {40, 70}) {
                double tx = follow.pivotX() + (cx - follow.pivotX()) * cos - (cy - follow.pivotY()) * sin
                        + follow.offsetX();
                double ty = follow.pivotY() + (cx - follow.pivotX()) * sin + (cy - follow.pivotY()) * cos
                        + follow.offsetY();
                assertTrue(tx >= -1e-3 && tx <= 360 + 1e-3, "Horizontal bounds are clamped");
                assertTrue(ty >= -1e-3 && ty <= 300 + 1e-3, "Vertical bounds are clamped");
            }
        }
    }

    private static void sampleAt(TooltipFollow follow, long frame, double cursorX, double cursorY) {
        follow.sample(frame * FRAME, cursorX, cursorY, 200, 40, 110, 30, 1, 1, 26, 0.84, 3, 3.5);
    }

    private static void sampleAtEdge(TooltipFollow follow, long frame, double cursorX, double cursorY) {
        follow.sample(frame * FRAME, cursorX, cursorY, 250, 40, 110, 30, 1, 1, 26, 0.84, 3, 3.5);
    }

    @Test
    void longFrameMatchesSplitFramesAtMaximumSpeedAndFrequency() {
        TooltipFollow longFrame = new TooltipFollow();
        TooltipFollow splitFrames = new TooltipFollow();
        sampleFast(longFrame, 0, 60);
        sampleFast(splitFrames, 0, 60);

        sampleFast(longFrame, 100_000_000L, 102);
        sampleFast(splitFrames, 50_000_000L, 102);
        sampleFast(splitFrames, 100_000_000L, 102);

        assertEquals(splitFrames.offsetY(), longFrame.offsetY(), 1e-4);
        assertEquals(splitFrames.rotation(), longFrame.rotation(), 1e-4);
        assertFalse(longFrame.isMoving());
    }

    private static void sampleFast(TooltipFollow follow, long now, int cursorY) {
        follow.sample(now, 100, cursorY, 112, cursorY - 12, 110, 30, 4, 1, 120, 0.84, 3, 3.5);
    }

    private static double peakRotation(double fps) {
        TooltipFollow follow = new TooltipFollow();
        long step = (long) (1e9 / fps);
        double peak = 0;
        for (int i = 0; i <= (int) (0.6 * fps); i++) {
            double t = i / fps;
            double cursorY = 60 + Math.min(1, Math.max(0, (t - 0.1) / 0.1)) * 40;
            follow.sample(i * step, 100, cursorY, 112, (int) cursorY - 12, 110, 30, 1, 1, 26, 0.84, 3, 3.5);
            peak = Math.max(peak, Math.abs(follow.rotation()));
        }
        return peak;
    }
}
