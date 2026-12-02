package dev.juicemod.client.hud;

import dev.juicemod.client.config.JuiceConfig;
import dev.juicemod.core.FrameClock;
import dev.juicemod.core.Spring;
import java.util.ArrayList;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;

public final class HudMotion {
    static final double MAX_FRAME_GAP = 1.5;
    private static final double INACTIVE = Double.NEGATIVE_INFINITY;

    private final FrameClock clock = new FrameClock();
    private final Spring selection = new Spring(0);
    private final ArrayList<EffectIntro> effects = new ArrayList<>();
    private LocalPlayer player;
    private int width;
    private int height;
    private long frame;
    private boolean fresh;
    private double time;
    private double delta;
    private double intensity;
    private double spatialIntensity;
    private double frequency;
    private double hotbarGlide = 7;
    private double pulseScale = 0.055;
    private double indicatorLift = 0.55;
    private double actionbarLift = 1.5;
    private int selected = -1;
    private double selectionTime = INACTIVE;
    private int health;
    private int absorption;
    private int food;
    private long healthFrame = -1;
    private long foodFrame = -1;
    private long messageFrame = -1;
    private double healthTime = INACTIVE;
    private double foodTime = INACTIVE;
    private double messageTime = INACTIVE;

    public static boolean enabled(JuiceConfig config) {
        return config.enabled() && config.extended().hud() && config.intensity() > 0;
    }

    public void beginFrame(JuiceConfig config, LocalPlayer player, int width, int height, long now) {
        double elapsed = clock.step(now);
        fresh = this.player != player || this.width != width || this.height != height || elapsed > MAX_FRAME_GAP;
        if (fresh) {
            this.player = player;
            this.width = width;
            this.height = height;
            time = 0;
            selected = -1;
            selectionTime = healthTime = foodTime = messageTime = INACTIVE;
            effects.clear();
        }
        frame++;
        intensity = config.intensity();
        spatialIntensity = config.extended().reducedMotion() ? 0 : intensity;
        hotbarGlide = config.extended().hudHotbarGlide();
        pulseScale = config.extended().hudPulseScale();
        indicatorLift = config.extended().hudIndicatorLift();
        actionbarLift = config.extended().hudActionbarLift();
        frequency = Math.min(1000, Math.max(36, config.springFrequency() * 2.2 * config.speed()));
        delta = fresh ? 0 : elapsed;
        time += delta * config.speed();
        for (int i = effects.size() - 1; i >= 0; i--) {
            MobEffectInstance effect = effects.get(i).effect();
            if (player.getEffect(effect.getEffect()) != effect) {
                effects.remove(i);
            }
        }
    }

    public float hotbarOffset(int slot) {
        if (selected < 0 || spatialIntensity == 0) {
            selection.snap(slot);
        } else if (selected != slot) {
            if (Math.abs(selected - slot) > 1) {
                selection.snap(slot);
            } else {
                selection.setTarget(slot);
            }
            selectionTime = time;
        }
        selected = slot;
        if (!selection.isAtRest()) {
            selection.advance(delta, frequency, 1);
        }
        // Keep the frame's center inside the actual selected cell throughout the movement.
        return (float) Math.clamp((selection.value() - slot) * hotbarGlide * spatialIntensity, -18, 18);
    }

    public float itemScale(int slot) {
        return slot == selected ? 1 + pulse(selectionTime, 0.15, pulseScale) : 1;
    }

    public float healthLift(int health, int absorption, float maximum) {
        boolean continuous = !fresh && healthFrame >= frame - 1;
        if (continuous && (this.health != health || this.absorption != absorption)) {
            healthTime = time;
        }
        healthFrame = frame;
        this.health = health;
        this.absorption = absorption;
        if (!continuous || health <= Math.max(6, maximum * 0.25f)) {
            healthTime = INACTIVE;
        }
        return pulse(healthTime, 0.14, indicatorLift);
    }

    public float foodLift(int food) {
        boolean continuous = !fresh && foodFrame >= frame - 1;
        if (continuous && this.food != food) {
            foodTime = time;
        }
        foodFrame = frame;
        this.food = food;
        if (!continuous || food <= 4) {
            foodTime = INACTIVE;
        }
        return pulse(foodTime, 0.14, indicatorLift);
    }

    public int effectColor(MobEffectInstance effect, int vanilla) {
        double start = INACTIVE;
        boolean known = false;
        for (int i = 0; i < effects.size(); i++) {
            EffectIntro intro = effects.get(i);
            if (intro.effect() == effect) {
                known = true;
                start = intro.started();
                break;
            }
        }
        if (!known) {
            start = fresh ? INACTIVE : time;
            effects.add(new EffectIntro(effect, start));
        }
        float remaining = envelope(start, 0.12);
        if (remaining == 0) {
            return vanilla;
        }
        int alpha = Math.round((vanilla >>> 24) * (1 - 0.08f * (float) intensity * remaining));
        return (vanilla & 0xFFFFFF) | (alpha << 24);
    }

    public float messageOffset() {
        if (!fresh && messageFrame < frame - 1) {
            messageTime = time;
        }
        messageFrame = frame;
        return pulse(messageTime, 0.16, actionbarLift);
    }

    private float pulse(double start, double duration, double amplitude) {
        return (float) (spatialIntensity * amplitude * envelope(start, duration));
    }

    private float envelope(double start, double duration) {
        double age = time - start;
        if (age >= duration) {
            return 0;
        }
        double remaining = 1 - age / duration;
        return (float) (remaining * remaining * remaining);
    }

    private record EffectIntro(MobEffectInstance effect, double started) {}
}
