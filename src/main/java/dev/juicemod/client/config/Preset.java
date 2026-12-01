package dev.juicemod.client.config;

import dev.juicemod.client.config.JuiceConfig.Buttons;
import dev.juicemod.client.config.JuiceConfig.Extended;
import dev.juicemod.client.config.JuiceConfig.Inventory;
import dev.juicemod.client.config.JuiceConfig.Sliders;

public enum Preset {
    SUBTLE,
    SMOOTH,
    JUICY,
    BOUNCY,
    CUSTOM,
    REDUCED_MOTION;

    JuiceConfig configuration(boolean enabled, boolean debug) {
        return switch (this) {
            case SUBTLE -> config(enabled, debug, 25, 1,
                    new Buttons(true, 1.015, 0.985, 0.5, 0, 0.025, 0.09, 0.05, false),
                    new Sliders(true, 1.03, 0.03, true, 0.04),
                    new Inventory(true, 1.04, 0.3, 0, 1, true, false, false, true));
            case SMOOTH -> config(enabled, debug, 24, 1,
                    new Buttons(true, 1.025, 0.97, 0.9, 0.07, 0.04, 0.12, 0.09, true),
                    new Sliders(true, 1.06, 0.05, true, 0.08),
                    new Inventory(true, 1.07, 0.5, 1.5, 1, true, true, true, true));
            case JUICY, CUSTOM -> config(enabled, debug, 26, 0.84,
                    new Buttons(true, 1.035, 0.96, 1.5, 0.15, 0.05, 0.14, 0.12, true),
                    new Sliders(true, 1.08, 0.07, true, 0.10),
                    new Inventory(true, 1.10, 0.75, 3, 1, true, true, true, true));
            case BOUNCY -> config(enabled, debug, 28, 0.67,
                    new Buttons(true, 1.045, 0.95, 1.8, 0.17, 0.06, 0.17, 0.14, true),
                    new Sliders(true, 1.10, 0.10, true, 0.12),
                    new Inventory(true, 1.12, 0.9, 3.5, 1, true, true, true, true));
            case REDUCED_MOTION -> config(enabled, debug, 26, 1,
                    new Buttons(true, 1, 1, 0, 0, 0.04, 0.12, 0, false),
                    new Sliders(true, 1, 0, false, 0.08),
                    new Inventory(true, 1, 0, 0, 1, false, false, false, false));
        };
    }

    private JuiceConfig config(boolean enabled, boolean debug, double frequency, double damping,
                              Buttons buttons, Sliders sliders, Inventory inventory) {
        boolean fullMotion = this != REDUCED_MOTION;
        return new JuiceConfig(JuiceConfig.VERSION, this, enabled, 1, 1, frequency, damping, debug, buttons,
                sliders, inventory, new Extended(true, fullMotion, true, fullMotion, true, false, !fullMotion));
    }
}
