package dev.juicemod.client.config;

import java.util.Objects;

public record JuiceConfig(int version, Preset preset, boolean enabled, double intensity, double speed,
                          double springFrequency, double dampingRatio, boolean debug, Buttons buttons,
                          Sliders sliders, Inventory inventory, Extended extended) {
    public static final int VERSION = 3;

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
                          boolean togglePulse, double pressAttack, double pressRebound, double pressDamping,
                          double pressHoldMs, double pressSink, double pressSquash, double shineDurationMs,
                          double shineCooldown, double shineChance, double togglePulseScale) {
        public Buttons(boolean enabled, double hoverScale, double pressScale, double magnetism, double shineOpacity,
                       double highlightOpacity, double focusOpacity, double shadowOpacity, boolean togglePulse) {
            this(enabled, hoverScale, pressScale, magnetism, shineOpacity, highlightOpacity, focusOpacity,
                    shadowOpacity, togglePulse, 115, 36, 0.47, 34, pressScale == 1 ? 0 : 0.9,
                    pressScale == 1 ? 0 : 0.045, 550, 2.0, shineOpacity > 0 ? 0.7 : 0, 0.025);
        }

        public Buttons(boolean enabled, double hoverScale, double pressScale, double magnetism, double shineOpacity,
                       double highlightOpacity, double focusOpacity, double shadowOpacity, boolean togglePulse,
                       double pressAttack, double pressRebound, double pressDamping, double pressHoldMs,
                       double pressSink, double pressSquash, double shineDurationMs) {
            this(enabled, hoverScale, pressScale, magnetism, shineOpacity, highlightOpacity, focusOpacity,
                    shadowOpacity, togglePulse, pressAttack, pressRebound, pressDamping, pressHoldMs, pressSink,
                    pressSquash, shineDurationMs, 2.0, shineOpacity > 0 ? 0.7 : 0, 0.025);
        }

        public Buttons {
            hoverScale = ConfigOption.BUTTON_HOVER_SCALE.bound(hoverScale, 1.035);
            pressScale = ConfigOption.BUTTON_PRESS_SCALE.bound(pressScale, 0.96);
            magnetism = ConfigOption.BUTTON_MAGNETISM.bound(magnetism, 1.5);
            shineOpacity = ConfigOption.BUTTON_SHINE_OPACITY.bound(shineOpacity, 0.15);
            highlightOpacity = ConfigOption.BUTTON_HIGHLIGHT_OPACITY.bound(highlightOpacity, 0.05);
            focusOpacity = ConfigOption.BUTTON_FOCUS_OPACITY.bound(focusOpacity, 0.14);
            shadowOpacity = ConfigOption.BUTTON_SHADOW_OPACITY.bound(shadowOpacity, 0.12);
            pressAttack = ConfigOption.BUTTON_PRESS_ATTACK.bound(pressAttack, 115);
            pressRebound = ConfigOption.BUTTON_PRESS_REBOUND.bound(pressRebound, 36);
            pressDamping = ConfigOption.BUTTON_PRESS_DAMPING.bound(pressDamping, 0.47);
            pressHoldMs = ConfigOption.BUTTON_PRESS_HOLD.bound(pressHoldMs, 34);
            pressSink = ConfigOption.BUTTON_PRESS_SINK.bound(pressSink, 0.9);
            pressSquash = ConfigOption.BUTTON_PRESS_SQUASH.bound(pressSquash, 0.045);
            shineDurationMs = ConfigOption.BUTTON_SHINE_DURATION.bound(shineDurationMs, 550);
            shineCooldown = ConfigOption.BUTTON_SHINE_COOLDOWN.bound(shineCooldown, 2.0);
            shineChance = ConfigOption.BUTTON_SHINE_CHANCE.bound(shineChance, 0.7);
            togglePulseScale = ConfigOption.BUTTON_TOGGLE_PULSE_SCALE.bound(togglePulseScale, 0.025);
        }
    }

    public record Sliders(boolean enabled, double hoverScale, double dragStretch, boolean settle,
                          double highlightOpacity, double maxLag, boolean edgeImpact, double impactStrength,
                          double impactSensitivity, double impactDurationMs, double impactFrequency,
                          double trackScale, double trackHighlightOpacity, double impactVertical) {
        public Sliders(boolean enabled, double hoverScale, double dragStretch, boolean settle, double highlightOpacity) {
            this(enabled, hoverScale, dragStretch, settle, highlightOpacity, 2, true, 3.5, 4.0, 190, 14,
                    hoverScale == 1 ? 1 : 1.022, 0.045, 0.25);
        }

        public Sliders(boolean enabled, double hoverScale, double dragStretch, boolean settle, double highlightOpacity,
                       double maxLag, boolean edgeImpact, double impactStrength, double impactSensitivity,
                       double impactDurationMs, double impactFrequency) {
            this(enabled, hoverScale, dragStretch, settle, highlightOpacity, maxLag, edgeImpact, impactStrength,
                    impactSensitivity, impactDurationMs, impactFrequency, hoverScale == 1 ? 1 : 1.022,
                    highlightOpacity > 0 ? 0.045 : 0, edgeImpact ? 0.25 : 0);
        }

        public Sliders {
            hoverScale = ConfigOption.SLIDER_HOVER_SCALE.bound(hoverScale, 1.08);
            dragStretch = ConfigOption.SLIDER_DRAG_STRETCH.bound(dragStretch, 0.07);
            highlightOpacity = ConfigOption.SLIDER_HIGHLIGHT_OPACITY.bound(highlightOpacity, 0.10);
            maxLag = ConfigOption.SLIDER_MAX_LAG.bound(maxLag, 2);
            impactStrength = ConfigOption.SLIDER_IMPACT_STRENGTH.bound(impactStrength, 3.5);
            impactSensitivity = ConfigOption.SLIDER_IMPACT_SENSITIVITY.bound(impactSensitivity, 4.0);
            impactDurationMs = ConfigOption.SLIDER_IMPACT_DURATION.bound(impactDurationMs, 190);
            impactFrequency = ConfigOption.SLIDER_IMPACT_FREQUENCY.bound(impactFrequency, 14);
            trackScale = ConfigOption.SLIDER_TRACK_SCALE.bound(trackScale, 1.022);
            trackHighlightOpacity = ConfigOption.SLIDER_TRACK_HIGHLIGHT_OPACITY.bound(trackHighlightOpacity, 0.045);
            impactVertical = ConfigOption.SLIDER_IMPACT_VERTICAL.bound(impactVertical, 0.25);
        }
    }

    public record Inventory(boolean enabled, double hoverScale, double magnetism, double tiltDegrees,
                            double slotOpacity, boolean pickup, boolean placement, boolean stackPulse,
                            boolean durability, double pickupScale, double placementScale, double stackPulseScale) {
        public Inventory(boolean enabled, double hoverScale, double magnetism, double tiltDegrees, double slotOpacity,
                         boolean pickup, boolean placement, boolean stackPulse, boolean durability) {
            this(enabled, hoverScale, magnetism, tiltDegrees, slotOpacity, pickup, placement, stackPulse, durability,
                    0.95, 0.945, 1.035);
        }

        public Inventory {
            hoverScale = ConfigOption.ITEM_HOVER_SCALE.bound(hoverScale, 1.10);
            magnetism = ConfigOption.ITEM_MAGNETISM.bound(magnetism, 0.75);
            tiltDegrees = ConfigOption.ITEM_TILT_DEGREES.bound(tiltDegrees, 3);
            slotOpacity = ConfigOption.ITEM_SLOT_OPACITY.bound(slotOpacity, 1);
            pickupScale = ConfigOption.ITEM_PICKUP_SCALE.bound(pickupScale, 0.95);
            placementScale = ConfigOption.ITEM_PLACEMENT_SCALE.bound(placementScale, 0.945);
            stackPulseScale = ConfigOption.ITEM_STACK_PULSE_SCALE.bound(stackPulseScale, 1.035);
        }
    }

    public record Extended(boolean tooltips, boolean lists, boolean textFields, boolean transitions, boolean hud,
                           boolean stagger, boolean reducedMotion, double tooltipScale, double tooltipFade,
                           double listHighlightOpacity, double transitionOffset, double staggerDelayMs,
                           double hudHotbarGlide, double hudPulseScale, double listOverscroll,
                           double listScrollFrequency, double textCaretFade, double hudIndicatorLift,
                           double hudActionbarLift, double tooltipLag, double tooltipSwing,
                           double textShake, double textCharLift,
                           boolean chat, boolean bossBars, boolean tabList, boolean subtitles,
                           boolean toasts, boolean containers, boolean advancements) {
        public Extended(boolean tooltips, boolean lists, boolean textFields, boolean transitions, boolean hud,
                        boolean stagger, boolean reducedMotion) {
            this(tooltips, lists, textFields, transitions, hud, stagger, reducedMotion,
                    reducedMotion ? 0 : 0.014, 0.22, 0.055, reducedMotion ? 0 : 1.75,
                    reducedMotion ? 0 : 20, reducedMotion ? 0 : 7, reducedMotion ? 0 : 0.055,
                    reducedMotion ? 0 : 5, 26, reducedMotion ? 0 : 0.24,
                    reducedMotion ? 0 : 0.55, reducedMotion ? 0 : 1.5);
        }

        public Extended(boolean tooltips, boolean lists, boolean textFields, boolean transitions, boolean hud,
                        boolean stagger, boolean reducedMotion, double tooltipScale, double tooltipFade,
                        double listHighlightOpacity, double transitionOffset, double staggerDelayMs,
                        double hudHotbarGlide, double hudPulseScale, double listOverscroll,
                        double listScrollFrequency, double textCaretFade, double hudIndicatorLift,
                        double hudActionbarLift) {
            this(tooltips, lists, textFields, transitions, hud, stagger, reducedMotion, tooltipScale, tooltipFade,
                    listHighlightOpacity, transitionOffset, staggerDelayMs, hudHotbarGlide, hudPulseScale,
                    listOverscroll, listScrollFrequency, textCaretFade, hudIndicatorLift, hudActionbarLift,
                    reducedMotion ? 0 : 3, reducedMotion ? 0 : 3.5);
        }

        public Extended(boolean tooltips, boolean lists, boolean textFields, boolean transitions, boolean hud,
                        boolean stagger, boolean reducedMotion, double tooltipScale, double tooltipFade,
                        double listHighlightOpacity, double transitionOffset, double staggerDelayMs,
                        double hudHotbarGlide, double hudPulseScale, double listOverscroll,
                        double listScrollFrequency, double textCaretFade, double hudIndicatorLift,
                        double hudActionbarLift, double tooltipLag, double tooltipSwing) {
            this(tooltips, lists, textFields, transitions, hud, stagger, reducedMotion, tooltipScale, tooltipFade,
                    listHighlightOpacity, transitionOffset, staggerDelayMs, hudHotbarGlide, hudPulseScale,
                    listOverscroll, listScrollFrequency, textCaretFade, hudIndicatorLift, hudActionbarLift,
                    tooltipLag, tooltipSwing, reducedMotion ? 0 : 0.55, reducedMotion ? 0 : 4.0);
        }

        public Extended(boolean tooltips, boolean lists, boolean textFields, boolean transitions, boolean hud,
                        boolean stagger, boolean reducedMotion, double tooltipScale, double tooltipFade,
                        double listHighlightOpacity, double transitionOffset, double staggerDelayMs,
                        double hudHotbarGlide, double hudPulseScale, double listOverscroll,
                        double listScrollFrequency, double textCaretFade, double hudIndicatorLift,
                        double hudActionbarLift, double tooltipLag, double tooltipSwing,
                        double textShake, double textCharLift) {
            this(tooltips, lists, textFields, transitions, hud, stagger, reducedMotion, tooltipScale, tooltipFade,
                    listHighlightOpacity, transitionOffset, staggerDelayMs, hudHotbarGlide, hudPulseScale,
                    listOverscroll, listScrollFrequency, textCaretFade, hudIndicatorLift, hudActionbarLift,
                    tooltipLag, tooltipSwing, textShake, textCharLift,
                    !reducedMotion, true, !reducedMotion, !reducedMotion,
                    !reducedMotion, !reducedMotion, !reducedMotion);
        }

        public Extended {
            tooltipScale = ConfigOption.TOOLTIP_SCALE.bound(tooltipScale, 0.014);
            tooltipFade = ConfigOption.TOOLTIP_FADE.bound(tooltipFade, 0.22);
            listHighlightOpacity = ConfigOption.LIST_HIGHLIGHT_OPACITY.bound(listHighlightOpacity, 0.055);
            transitionOffset = ConfigOption.TRANSITION_OFFSET.bound(transitionOffset, 1.75);
            staggerDelayMs = ConfigOption.STAGGER_DELAY.bound(staggerDelayMs, 20);
            hudHotbarGlide = ConfigOption.HUD_HOTBAR_GLIDE.bound(hudHotbarGlide, 7);
            hudPulseScale = ConfigOption.HUD_PULSE_SCALE.bound(hudPulseScale, 0.055);
            listOverscroll = ConfigOption.LIST_OVERSCROLL.bound(listOverscroll, 5);
            listScrollFrequency = ConfigOption.LIST_SCROLL_FREQUENCY.bound(listScrollFrequency, 26);
            textCaretFade = ConfigOption.TEXT_CARET_FADE.bound(textCaretFade, 0.24);
            hudIndicatorLift = ConfigOption.HUD_INDICATOR_LIFT.bound(hudIndicatorLift, 0.55);
            hudActionbarLift = ConfigOption.HUD_ACTIONBAR_LIFT.bound(hudActionbarLift, 1.5);
            tooltipLag = ConfigOption.TOOLTIP_LAG.bound(tooltipLag, 3);
            tooltipSwing = ConfigOption.TOOLTIP_SWING.bound(tooltipSwing, 3.5);
            textShake = ConfigOption.TEXT_SHAKE.bound(textShake, 0.55);
            textCharLift = ConfigOption.TEXT_CHAR_LIFT.bound(textCharLift, 4.0);
        }
    }
}
