package dev.juicemod.client.config;

import java.util.Objects;

public record JuiceConfig(int version, Preset preset, boolean enabled, double intensity, double speed,
                          double springFrequency, double dampingRatio, boolean debug, Buttons buttons,
                          Sliders sliders, Inventory inventory, Extended extended) {
    public static final int VERSION = 2;

    public JuiceConfig {
        version = VERSION;
        Objects.requireNonNull(preset, "preset");
        Objects.requireNonNull(buttons, "buttons");
        Objects.requireNonNull(sliders, "sliders");
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(extended, "extended");
        intensity = ConfigOption.INTENSITY.bound(intensity, 1);
        speed = ConfigOption.SPEED.bound(speed, 1);
        springFrequency = ConfigOption.SPRING_FREQUENCY.bound(springFrequency, 26);
        dampingRatio = ConfigOption.DAMPING_RATIO.bound(dampingRatio, 0.84);
    }

    public static JuiceConfig defaults() {
        return Preset.JUICY.configuration(true, false);
    }

    public JuiceConfig select(Preset next) {
        return next == Preset.CUSTOM ? withPreset(next) : next.configuration(enabled, debug);
    }

    JuiceConfig withPreset(Preset next) {
        return new JuiceConfig(VERSION, next, enabled, intensity, speed, springFrequency, dampingRatio, debug,
                buttons, sliders, inventory, extended);
    }

    public record Buttons(boolean enabled, double hoverScale, double pressScale, double magnetism,
                          double shineOpacity, double highlightOpacity, double focusOpacity, double shadowOpacity,
                          boolean togglePulse) {
        public Buttons {
            hoverScale = ConfigOption.BUTTON_HOVER_SCALE.bound(hoverScale, 1.035);
            pressScale = ConfigOption.BUTTON_PRESS_SCALE.bound(pressScale, 0.96);
            magnetism = ConfigOption.BUTTON_MAGNETISM.bound(magnetism, 1.5);
            shineOpacity = ConfigOption.BUTTON_SHINE_OPACITY.bound(shineOpacity, 0.15);
            highlightOpacity = ConfigOption.BUTTON_HIGHLIGHT_OPACITY.bound(highlightOpacity, 0.05);
            focusOpacity = ConfigOption.BUTTON_FOCUS_OPACITY.bound(focusOpacity, 0.14);
            shadowOpacity = ConfigOption.BUTTON_SHADOW_OPACITY.bound(shadowOpacity, 0.12);
        }
    }

    public record Sliders(boolean enabled, double hoverScale, double dragStretch, boolean settle,
                          double highlightOpacity) {
        public Sliders {
            hoverScale = ConfigOption.SLIDER_HOVER_SCALE.bound(hoverScale, 1.08);
            dragStretch = ConfigOption.SLIDER_DRAG_STRETCH.bound(dragStretch, 0.07);
            highlightOpacity = ConfigOption.SLIDER_HIGHLIGHT_OPACITY.bound(highlightOpacity, 0.10);
        }
    }

    public record Inventory(boolean enabled, double hoverScale, double magnetism, double tiltDegrees,
                            double slotOpacity, boolean pickup, boolean placement, boolean stackPulse,
                            boolean durability) {
        public Inventory {
            hoverScale = ConfigOption.ITEM_HOVER_SCALE.bound(hoverScale, 1.10);
            magnetism = ConfigOption.ITEM_MAGNETISM.bound(magnetism, 0.75);
            tiltDegrees = ConfigOption.ITEM_TILT_DEGREES.bound(tiltDegrees, 3);
            slotOpacity = ConfigOption.ITEM_SLOT_OPACITY.bound(slotOpacity, 1);
        }
    }

    public record Extended(boolean tooltips, boolean lists, boolean textFields, boolean transitions, boolean hud,
                           boolean stagger, boolean reducedMotion) {
    }
}
