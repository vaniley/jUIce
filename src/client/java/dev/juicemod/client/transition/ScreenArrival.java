package dev.juicemod.client.transition;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.Easings;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ScreenArrival {
    private static final double FADE_SECONDS = 0.18;
    private static final double LIFT_SECONDS = 0.17;
    private static final double STAGGER_SECONDS = 0.02;
    private static final int MAX_STAGGER_INDEX = 3;

    private final long openedAt;
    private final double speed;
    private final double intensity;
    private final boolean stagger;
    private double age;
    private boolean extracting;
    private int widgetIndex;

    public ScreenArrival(long openedAt, JuiceConfig config) {
        this.openedAt = openedAt;
        speed = config.speed();
        intensity = config.intensity();
        stagger = config.extended().stagger();
    }

    public boolean beginFrame(long now) {
        age = Math.max(0, now - openedAt) * 1e-9 * speed;
        widgetIndex = 0;
        double end = stagger ? LIFT_SECONDS + MAX_STAGGER_INDEX * STAGGER_SECONDS : LIFT_SECONDS;
        extracting = age < Math.max(end, FADE_SECONDS);
        return extracting;
    }

    public float widgetOffset() {
        if (!extracting) {
            return 0;
        }
        double delay = stagger ? Math.min(MAX_STAGGER_INDEX, widgetIndex++) * STAGGER_SECONDS : 0;
        double progress = Easings.EASE_OUT.apply((age - delay) / LIFT_SECONDS);
        return (float) (Math.min(2.5, 1.75 * intensity) * (1 - progress));
    }

    public void finishFrame(GuiGraphicsExtractor graphics) {
        if (extracting && age < FADE_SECONDS) {
            double progress = Easings.EASE_OUT.apply(age / FADE_SECONDS);
            int alpha = (int) Math.round(Math.min(31, 20 * intensity) * (1 - progress));
            if (alpha > 0) {
                graphics.nextStratum();
                graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), alpha << 24);
            }
        }
        extracting = false;
    }
}
