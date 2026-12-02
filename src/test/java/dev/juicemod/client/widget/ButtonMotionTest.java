package dev.juicemod.client.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.juicemod.client.config.JuiceConfig;
import org.junit.jupiter.api.Test;

class ButtonMotionTest {
    @Test
    void shineEnforcesPerElementCooldownAcrossMicroTouches() {
        JuiceConfig config = JuiceConfig.defaults();
        ButtonMotion motion = new ButtonMotion(() -> 0.0);

        motion.advance(null, config, 0, 0, true, false, false, 0);
        assertEquals(0, motion.shine());

        motion.advance(null, config, 0, 0, false, false, false, 600_000_000L);
        assertEquals(1, motion.shine());

        // Re-hovering within the 2-second cooldown must not retrigger shine.
        motion.advance(null, config, 0, 0, true, false, false, 1_500_000_000L);
        assertEquals(1, motion.shine());

        motion.advance(null, config, 0, 0, false, false, false, 1_800_000_000L);
        // Once 2 seconds have elapsed, shine triggers again.
        motion.advance(null, config, 0, 0, true, false, false, 2_000_000_000L);
        assertEquals(0, motion.shine());
    }

    @Test
    void shineRespectsRandomChanceAndStartsCooldownOnSkip() {
        JuiceConfig config = withShine(2.0, 0.5);
        double[] roll = {0.8};
        ButtonMotion motion = new ButtonMotion(() -> roll[0]);

        // Roll fails (0.8 >= 0.5): no shine, and cooldown begins so immediate micro-touch does not re-roll.
        motion.advance(null, config, 0, 0, true, false, false, 0);
        assertEquals(1, motion.shine());

        motion.advance(null, config, 0, 0, false, false, false, 100_000_000L);
        roll[0] = 0.2;
        motion.advance(null, config, 0, 0, true, false, false, 500_000_000L);
        assertEquals(1, motion.shine());

        // After the 2-second cooldown, a passing roll triggers shine.
        motion.advance(null, config, 0, 0, false, false, false, 1_900_000_000L);
        motion.advance(null, config, 0, 0, true, false, false, 2_100_000_000L);
        assertEquals(0, motion.shine());
    }

    @Test
    void zeroCooldownAllowsImmediateRetriggerWhenChanceIsFull() {
        JuiceConfig config = withShine(0, 1.0);
        ButtonMotion motion = new ButtonMotion(() -> 0.99);

        motion.advance(null, config, 0, 0, true, false, false, 0);
        assertEquals(0, motion.shine());

        motion.advance(null, config, 0, 0, false, false, false, 600_000_000L);
        assertTrue(motion.shine() >= 1);

        motion.advance(null, config, 0, 0, true, false, false, 650_000_000L);
        assertEquals(0, motion.shine());
    }

    @Test
    void settlesToRestAfterUnhoverAndResetsCleanlyAfterLongPause() {
        JuiceConfig config = JuiceConfig.defaults();
        ButtonMotion motion = new ButtonMotion(() -> 0.99);

        motion.advance(null, config, 0, 0, true, false, false, 0);
        motion.advance(null, config, 0, 0, true, false, false, 50_000_000L);
        assertTrue(motion.scale(0) > 1.0f);
        assertFalse(motion.isAtRest());

        // After a > 1.5s pause, state snaps to neutral instead of jumping straight to the hover target.
        motion.advance(null, config, 0, 0, true, false, false, 2_500_000_000L);
        assertEquals(1.0f, motion.scale(0), 1e-6f);

        motion.advance(null, config, 0, 0, false, false, false, 2_550_000_000L);
        motion.advance(null, config, 0, 0, false, false, false, 4_000_000_000L);
        assertTrue(motion.isAtRest());
    }

    private static JuiceConfig withShine(double cooldown, double chance) {
        JuiceConfig d = JuiceConfig.defaults();
        JuiceConfig.Buttons b = d.buttons();
        JuiceConfig.Buttons updated = new JuiceConfig.Buttons(b.enabled(), b.hoverScale(), b.pressScale(), b.magnetism(),
                b.shineOpacity(), b.highlightOpacity(), b.focusOpacity(), b.shadowOpacity(), b.togglePulse(),
                b.pressAttack(), b.pressRebound(), b.pressDamping(), b.pressHoldMs(), b.pressSink(), b.pressSquash(),
                b.shineDurationMs(), cooldown, chance, b.togglePulseScale());
        return new JuiceConfig(d.version(), d.preset(), d.enabled(), d.intensity(), d.speed(), d.springFrequency(),
                d.dampingRatio(), d.debug(), updated, d.sliders(), d.inventory(), d.extended());
    }
}
