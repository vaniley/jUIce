package dev.juicemod.client.hud;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;

public final class ExperienceMotion {
    private final FrameClock clock = new FrameClock();
    private final Spring fill = new Spring(0);
    private int level = Integer.MIN_VALUE;
    private int playerId = Integer.MIN_VALUE;
    private int x;
    private int y;
    private double intensity;

    public void advance(JuiceConfig config, int playerId, int level, float progress, int x, int y, long now) {
        double elapsed = clock.step(now);
        double target = Float.isFinite(progress) ? Math.clamp(progress, 0, 1) : 0;
        if (this.playerId != playerId || this.level != level || this.x != x || this.y != y
                || elapsed > HudMotion.MAX_FRAME_GAP || target < fill.target()) {
            fill.snap(target);
        } else {
            fill.setTarget(target);
            if (!fill.isAtRest()) {
                fill.advance(elapsed, Math.max(32, config.springFrequency() * 1.6 * config.speed()), 1);
            }
        }
        this.playerId = playerId;
        this.level = level;
        this.x = x;
        this.y = y;
        intensity = Math.min(1, config.intensity());
    }

    public int visibleWidth(int vanillaWidth) {
        if (fill.isAtRest() || fill.target() == 0 || vanillaWidth <= 0) {
            return vanillaWidth;
        }
        double progressRatio = 1 + (fill.value() / fill.target() - 1) * intensity;
        int pixelWidth = (int) Math.round(vanillaWidth * progressRatio);
        return Math.clamp(pixelWidth, 1, vanillaWidth);
    }
}
