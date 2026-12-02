package dev.juicemod.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.juicemod.client.config.ConfigOption;
import dev.juicemod.client.config.JuiceConfig;
import org.junit.jupiter.api.Test;

class HudMotionTest {
    @Test
    void clampsExtremeSpringFrequencyAndSpeedDuringHotbarTransition() {
        JuiceConfig base = JuiceConfig.defaults();
        JuiceConfig extreme = new JuiceConfig(JuiceConfig.VERSION, base.preset(), true, 1.0,
                ConfigOption.SPEED.maximum(), ConfigOption.SPRING_FREQUENCY.maximum(), 1.0, false,
                base.buttons(), base.sliders(), base.inventory(), base.extended());
        HudMotion motion = new HudMotion();

        motion.beginFrame(extreme, null, 480, 270, 0L);
        assertEquals(0.0f, motion.hotbarOffset(0));

        motion.beginFrame(extreme, null, 480, 270, 16_000_000L);
        float offset = motion.hotbarOffset(1);
        assertTrue(Float.isFinite(offset));
    }
}
