package dev.juicemod.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.client.config.Preset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HudOverlaysMotionTest {
    private static final long STEP_NS = 16_000_000L;

    @Test
    void chatMotionSlidesInAndSettlesAndRespectsDisabledFlag() {
        JuiceConfig full = JuiceConfig.defaults();
        ChatMotion motion = new ChatMotion();
        long now = 1_000_000_000L;
        assertEquals(0f, motion.advance(full, now));

        motion.onMessageAdded(9, 0, full);
        float pushed = motion.advance(full, now + STEP_NS);
        assertTrue(pushed > 0f, "new chat line should shift content downward before rising into place");

        motion.onScroll(0, 2, 9, full);
        float scrolled = motion.advance(full, now + 2 * STEP_NS);
        assertTrue(scrolled < pushed, "scrolling up should pull visual offset upward toward previous view");

        for (int i = 3; i < 90; i++) {
            motion.advance(full, now + i * STEP_NS);
        }
        assertEquals(0f, motion.offsetY(), 0.05f);

        JuiceConfig chatOff = full.select(Preset.REDUCED_MOTION);
        motion.onMessageAdded(9, 0, chatOff);
        assertEquals(0f, motion.advance(chatOff, now + 91 * STEP_NS));
    }

    @Test
    void bossBarMotionSmoothsHealthDropsAndPrunesExpiredBars() {
        JuiceConfig config = JuiceConfig.defaults();
        BossBarMotion motion = new BossBarMotion();
        UUID id = UUID.randomUUID();
        long now = 1_000_000_000L;

        double dt0 = motion.beginFrame(now, config);
        BossBarMotion.Sample initial = motion.sample(id, 1.0f, dt0, config);
        motion.endFrame();
        assertEquals(1.0f, initial.progress(), 0.001f);
        assertTrue(initial.offsetY() < 0f, "brand new boss bar should slide slightly from above");

        double dt1 = motion.beginFrame(now + STEP_NS, config);
        BossBarMotion.Sample damaged = motion.sample(id, 0.5f, dt1, config);
        motion.endFrame();
        assertTrue(damaged.progress() > 0.5f && damaged.progress() < 1.0f, "health bar should interpolate smoothly");
        assertTrue(damaged.offsetY() > 0f, "damage drop should apply brief vertical thump");

        for (int i = 2; i < 120; i++) {
            double dt = motion.beginFrame(now + i * STEP_NS, config);
            motion.sample(id, 0.5f, dt, config);
            motion.endFrame();
        }
        double settleDt = motion.beginFrame(now + 120 * STEP_NS, config);
        BossBarMotion.Sample settled = motion.sample(id, 0.5f, settleDt, config);
        motion.endFrame();
        assertEquals(0.5f, settled.progress(), 0.01f);
        assertEquals(0f, settled.offsetY(), 0.05f);
    }

    @Test
    void tabListSubtitlesAndToastsRevealAndResetCleanly() {
        JuiceConfig config = JuiceConfig.defaults();
        long now = 1_000_000_000L;

        TabListMotion tabList = new TabListMotion();
        tabList.advance(config, now);
        tabList.setVisible(true, config);
        TabListMotion.Pose tabPose = tabList.advance(config, now + STEP_NS);
        assertTrue(tabPose.offsetY() < 0f && tabPose.scale() < 1f);
        tabList.setVisible(false, config);
        assertEquals(TabListMotion.Pose.IDENTITY, tabList.advance(config, now + 2 * STEP_NS));

        SubtitleMotion subtitles = new SubtitleMotion();
        Object token = new Object();
        double sdt0 = subtitles.beginFrame(now, config);
        SubtitleMotion.Pose subPose = subtitles.sample(token, sdt0, config);
        subtitles.endFrame();
        assertTrue(subPose.offsetX() > 0f && subPose.scale() < 1f);
        subtitles.beginFrame(now + STEP_NS, config);
        subtitles.endFrame();
        double sdt2 = subtitles.beginFrame(now + 2 * STEP_NS, config);
        assertTrue(subtitles.sample(token, sdt2, config).offsetX() > 0f, "removed subtitle should be pruned cleanly");
        subtitles.endFrame();

        ToastMotion toast = new ToastMotion();
        assertEquals(0f, toast.advanceVisiblePortion(0f, true, config, now));
        assertTrue(toast.advanceVisiblePortion(1.0f, true, config, now + STEP_NS) > 0f);
        assertEquals(20f, toast.advanceSlotY(20f, config));
        float midSlot = toast.advanceSlotY(52f, config);
        assertTrue(midSlot > 20f && midSlot < 52f, "slot Y should glide smoothly between stacked rows");
    }
}
