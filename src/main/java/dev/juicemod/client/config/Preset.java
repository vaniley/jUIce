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
                    new Buttons(true, 1.015, 0.985, 0.5, 0, 0.025, 0.09, 0.05, false, 115, 34, 0.8, 25, 0.25, 0.01, 550),
                    new Sliders(true, 1.03, 0.03, true, 0.04, 1, false, 0, 4, 190, 14, 1.008, 0.02, 0),
                    new Inventory(true, 1.04, 0.3, 0, 1, true, false, false, true),
                    0.25, 2.0);
            case SMOOTH -> config(enabled, debug, 24, 1,
                    new Buttons(true, 1.025, 0.97, 0.9, 0.07, 0.04, 0.12, 0.09, true),
                    new Sliders(true, 1.06, 0.05, true, 0.08),
                    new Inventory(true, 1.07, 0.5, 1.5, 1, true, true, true, true),
                    0.35, 3.0);
            case JUICY, CUSTOM -> config(enabled, debug, 26, 0.84,
                    new Buttons(true, 1.055, 0.91, 2.4, 0.15, 0.05, 0.14, 0.12, true),
                    new Sliders(true, 1.08, 0.07, true, 0.10),
                    new Inventory(true, 1.10, 0.75, 3, 1, true, true, true, true),
                    0.55, 4.0);
            case BOUNCY -> config(enabled, debug, 28, 0.67,
                    new Buttons(true, 1.10, 0.86, 4.0, 0.17, 0.06, 0.17, 0.14, true, 125, 34, 0.42, 34, 1.2, 0.06, 520,
                            1.5, 0.8, 0.04),
                    new Sliders(true, 1.14, 0.14, true, 0.12, 2.5, true, 5.0, 3.8, 220, 14, 1.038, 0.06, 0.35),
                    new Inventory(true, 1.12, 0.9, 3.5, 1, true, true, true, true),
                    0.85, 5.0);
            case REDUCED_MOTION -> config(enabled, debug, 26, 1,
                    new Buttons(true, 1, 1, 0, 0, 0.04, 0.12, 0, false),
                    new Sliders(true, 1, 0, false, 0.08, 0, false, 0, 4, 190, 14),
                    new Inventory(true, 1, 0, 0, 1, false, false, false, false),
                    0, 0);
        };
    }

    private JuiceConfig config(boolean enabled, boolean debug, double frequency, double damping,
                              Buttons buttons, Sliders sliders, Inventory inventory,
                              double textShake, double textCharLift) {
        boolean fullMotion = this != REDUCED_MOTION;
        Extended extended = new Extended(true, fullMotion, true, fullMotion, true, false, !fullMotion,
                fullMotion ? 0.014 : 0, 0.22, 0.055, fullMotion ? 1.75 : 0, fullMotion ? 20 : 0,
                fullMotion ? 7 : 0, fullMotion ? 0.055 : 0, fullMotion ? 5 : 0, 26,
                fullMotion ? 0.24 : 0, fullMotion ? 0.55 : 0, fullMotion ? 1.5 : 0,
                fullMotion ? 3 : 0, fullMotion ? 3.5 : 0, textShake, textCharLift,
                fullMotion, true, fullMotion, fullMotion, fullMotion, fullMotion, fullMotion);
        return new JuiceConfig(JuiceConfig.VERSION, this, enabled, 1, 1, frequency, damping, debug, buttons,
                sliders, inventory, extended);
    }
}
