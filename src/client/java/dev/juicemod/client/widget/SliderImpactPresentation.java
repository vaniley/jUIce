package dev.juicemod.client.widget;

import dev.juicemod.client.config.ConfigManager;
import dev.juicemod.client.config.JuiceConfig;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Render-thread lifetime for an impact. Only the screen that received the gesture can animate. */
public final class SliderImpactPresentation {
    private static SliderImpactWave wave;
    private static WeakReference<Screen> owner = new WeakReference<>(null);
    private static long generation;
    private static float sampledY;
    private static float sampledTilt;

    private SliderImpactPresentation() {}

    public static boolean enabled(JuiceConfig config, Minecraft client) {
        return config.enabled() && config.intensity() > 0 && config.sliders().enabled()
                && config.sliders().edgeImpact() && config.sliders().impactStrength() > 0
                && !config.extended().reducedMotion() && client.isWindowActive()
                && !client.getWindow().isIconified() && client.gui.screen() != null;
    }

    public static long generation() {
        return generation;
    }

    public static void trigger(Minecraft client, JuiceConfig config, double force, long now) {
        owner = new WeakReference<>(client.gui.screen());
        JuiceConfig.Sliders sliders = config.sliders();
        double distance = Math.min(36, sliders.impactStrength() * config.intensity()) * force;
        wave = new SliderImpactWave(now, distance, sliders.impactVertical(), sliders.impactDurationMs() * 0.001,
                sliders.impactFrequency());
    }

    public static float offset(Screen screen) {
        sampledY = 0;
        sampledTilt = 0;
        if (wave == null) {
            return 0;
        }
        Minecraft client = Minecraft.getInstance();
        if (screen != owner.get() || screen != client.gui.screen() || !enabled(ConfigManager.current(), client)) {
            cancel();
            return 0;
        }
        long now = System.nanoTime();
        if (wave.expired(now)) {
            wave = null;
            owner = new WeakReference<>(null);
            return 0;
        }
        sampledY = wave.offsetY(now);
        sampledTilt = wave.tilt(now);
        return wave.offset(now);
    }

    public static float offsetY() {
        return sampledY;
    }

    public static float tilt() {
        return sampledTilt;
    }

    public static void cancel() {
        generation++;
        wave = null;
        owner = new WeakReference<>(null);
        sampledY = 0;
        sampledTilt = 0;
    }
}
