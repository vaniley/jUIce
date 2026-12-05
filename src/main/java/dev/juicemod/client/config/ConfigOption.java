package dev.juicemod.client.config;

import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public enum ConfigOption {
    ENABLED(Group.GENERAL, "enabled", JuiceConfig::enabled),
    INTENSITY(Group.GENERAL, "intensity", Unit.PERCENT, 0, 5, 0.05, JuiceConfig::intensity),
    SPEED(Group.GENERAL, "speed", Unit.PERCENT, 0.15, 4, 0.05, JuiceConfig::speed),
    SPRING_FREQUENCY(Group.GENERAL, "springFrequency", Unit.FREQUENCY, 5, 120, 1, JuiceConfig::springFrequency),
    DAMPING_RATIO(Group.GENERAL, "dampingRatio", Unit.DECIMAL, 0.15, 2.5, 0.01, JuiceConfig::dampingRatio),
    DEBUG(Group.GENERAL, "debug", JuiceConfig::debug),

    BUTTONS_ENABLED(Group.BUTTONS, "enabled", c -> c.buttons().enabled()),
    BUTTON_HOVER_SCALE(Group.BUTTONS, "hoverScale", Unit.PERCENT, 1, 1.75, 0.005, c -> c.buttons().hoverScale()),
    BUTTON_PRESS_SCALE(Group.BUTTONS, "pressScale", Unit.PERCENT, 0.4, 1, 0.005, c -> c.buttons().pressScale()),
    BUTTON_PRESS_ATTACK(Group.BUTTONS, "pressAttack", Unit.FREQUENCY, 20, 300, 1, c -> c.buttons().pressAttack()),
    BUTTON_PRESS_REBOUND(Group.BUTTONS, "pressRebound", Unit.FREQUENCY, 8, 120, 1, c -> c.buttons().pressRebound()),
    BUTTON_PRESS_DAMPING(Group.BUTTONS, "pressDamping", Unit.DECIMAL, 0.15, 1.8, 0.01, c -> c.buttons().pressDamping()),
    BUTTON_PRESS_HOLD(Group.BUTTONS, "pressHoldMs", Unit.MILLISECONDS, 0, 250, 1, c -> c.buttons().pressHoldMs()),
    BUTTON_PRESS_SINK(Group.BUTTONS, "pressSink", Unit.PIXELS, 0, 16, 0.1, c -> c.buttons().pressSink()),
    BUTTON_PRESS_SQUASH(Group.BUTTONS, "pressSquash", Unit.PERCENT, 0, 0.6, 0.005, c -> c.buttons().pressSquash()),
    BUTTON_MAGNETISM(Group.BUTTONS, "magnetism", Unit.PIXELS, 0, 24, 0.1, c -> c.buttons().magnetism()),
    BUTTON_SHINE_OPACITY(Group.BUTTONS, "shineOpacity", Unit.PERCENT, 0, 1, 0.01, c -> c.buttons().shineOpacity()),
    BUTTON_SHINE_DURATION(Group.BUTTONS, "shineDurationMs", Unit.MILLISECONDS, 80, 2000, 10,
            c -> c.buttons().shineDurationMs()),
    BUTTON_SHINE_COOLDOWN(Group.BUTTONS, "shineCooldown", Unit.SECONDS, 0, 15, 0.25, c -> c.buttons().shineCooldown()),
    BUTTON_SHINE_CHANCE(Group.BUTTONS, "shineChance", Unit.PERCENT, 0, 1, 0.05, c -> c.buttons().shineChance()),
    BUTTON_HIGHLIGHT_OPACITY(Group.BUTTONS, "highlightOpacity", Unit.PERCENT, 0, 1, 0.01,
            c -> c.buttons().highlightOpacity()),
    BUTTON_FOCUS_OPACITY(Group.BUTTONS, "focusOpacity", Unit.PERCENT, 0, 1, 0.01, c -> c.buttons().focusOpacity()),
    BUTTON_SHADOW_OPACITY(Group.BUTTONS, "shadowOpacity", Unit.PERCENT, 0, 1, 0.01, c -> c.buttons().shadowOpacity()),
    BUTTON_TOGGLE_PULSE(Group.BUTTONS, "togglePulse", c -> c.buttons().togglePulse()),
    BUTTON_TOGGLE_PULSE_SCALE(Group.BUTTONS, "togglePulseScale", Unit.PERCENT, 0, 0.25, 0.005,
            c -> c.buttons().togglePulseScale()),

    SLIDERS_ENABLED(Group.SLIDERS, "enabled", c -> c.sliders().enabled()),
    SLIDER_TRACK_SCALE(Group.SLIDERS, "trackScale", Unit.PERCENT, 1, 1.25, 0.005, c -> c.sliders().trackScale()),
    SLIDER_TRACK_HIGHLIGHT_OPACITY(Group.SLIDERS, "trackHighlightOpacity", Unit.PERCENT, 0, 0.4, 0.01,
            c -> c.sliders().trackHighlightOpacity()),
    SLIDER_HOVER_SCALE(Group.SLIDERS, "hoverScale", Unit.PERCENT, 1, 2, 0.01, c -> c.sliders().hoverScale()),
    SLIDER_DRAG_STRETCH(Group.SLIDERS, "dragStretch", Unit.PERCENT, 0, 0.85, 0.01, c -> c.sliders().dragStretch()),
    SLIDER_SETTLE(Group.SLIDERS, "settle", c -> c.sliders().settle()),
    SLIDER_HIGHLIGHT_OPACITY(Group.SLIDERS, "highlightOpacity", Unit.PERCENT, 0, 1, 0.01,
            c -> c.sliders().highlightOpacity()),

    SLIDER_MAX_LAG(Group.SLIDERS, "maxLag", Unit.PIXELS, 0, 16, 0.25, c -> c.sliders().maxLag()),
    SLIDER_EDGE_IMPACT(Group.SLIDERS, "edgeImpact", c -> c.sliders().edgeImpact()),
    SLIDER_IMPACT_STRENGTH(Group.SLIDERS, "impactStrength", Unit.PIXELS, 0, 24, 0.25, c -> c.sliders().impactStrength()),
    SLIDER_IMPACT_VERTICAL(Group.SLIDERS, "impactVertical", Unit.PERCENT, 0, 1, 0.05, c -> c.sliders().impactVertical()),
    SLIDER_IMPACT_SENSITIVITY(Group.SLIDERS, "impactSensitivity", Unit.DECIMAL, 0.25, 20, 0.1,
            c -> c.sliders().impactSensitivity()),
    SLIDER_IMPACT_DURATION(Group.SLIDERS, "impactDurationMs", Unit.MILLISECONDS, 50, 800, 5,
            c -> c.sliders().impactDurationMs()),
    SLIDER_IMPACT_FREQUENCY(Group.SLIDERS, "impactFrequency", Unit.HERTZ, 4, 40, 0.5, c -> c.sliders().impactFrequency()),

    INVENTORY_ENABLED(Group.INVENTORY, "enabled", c -> c.inventory().enabled()),
    ITEM_HOVER_SCALE(Group.INVENTORY, "hoverScale", Unit.PERCENT, 1, 2, 0.01, c -> c.inventory().hoverScale()),
    ITEM_MAGNETISM(Group.INVENTORY, "magnetism", Unit.PIXELS, 0, 16, 0.1, c -> c.inventory().magnetism()),
    ITEM_TILT_DEGREES(Group.INVENTORY, "tiltDegrees", Unit.DEGREES, 0, 45, 0.5, c -> c.inventory().tiltDegrees()),
    ITEM_SLOT_OPACITY(Group.INVENTORY, "slotOpacity", Unit.PERCENT, 0, 1, 0.05, c -> c.inventory().slotOpacity()),
    ITEM_PICKUP(Group.INVENTORY, "pickup", c -> c.inventory().pickup()),
    ITEM_PLACEMENT(Group.INVENTORY, "placement", c -> c.inventory().placement()),
    ITEM_STACK_PULSE(Group.INVENTORY, "stackPulse", c -> c.inventory().stackPulse()),
    ITEM_PICKUP_SCALE(Group.INVENTORY, "pickupScale", Unit.PERCENT, 0.45, 1.85, 0.01, c -> c.inventory().pickupScale()),
    ITEM_PLACEMENT_SCALE(Group.INVENTORY, "placementScale", Unit.PERCENT, 0.45, 1.85, 0.01,
            c -> c.inventory().placementScale()),
    ITEM_STACK_PULSE_SCALE(Group.INVENTORY, "stackPulseScale", Unit.PERCENT, 0.45, 1.85, 0.01,
            c -> c.inventory().stackPulseScale()),
    ITEM_DURABILITY(Group.INVENTORY, "durability", c -> c.inventory().durability()),

    TOOLTIPS_ENABLED(Group.EXTENDED, "tooltips", c -> c.extended().tooltips()),
    TOOLTIP_SCALE(Group.EXTENDED, "tooltipScale", Unit.PERCENT, 0, 0.15, 0.002, c -> c.extended().tooltipScale()),
    TOOLTIP_FADE(Group.EXTENDED, "tooltipFade", Unit.PERCENT, 0, 0.8, 0.02, c -> c.extended().tooltipFade()),
    TOOLTIP_LAG(Group.EXTENDED, "tooltipLag", Unit.PIXELS, 0, 8, 0.25, c -> c.extended().tooltipLag()),
    TOOLTIP_SWING(Group.EXTENDED, "tooltipSwing", Unit.DEGREES, 0, 10, 0.5, c -> c.extended().tooltipSwing()),
    LISTS_ENABLED(Group.EXTENDED, "lists", c -> c.extended().lists()),
    LIST_HIGHLIGHT_OPACITY(Group.EXTENDED, "listHighlightOpacity", Unit.PERCENT, 0, 0.4, 0.005,
            c -> c.extended().listHighlightOpacity()),
    LIST_OVERSCROLL(Group.EXTENDED, "listOverscroll", Unit.PIXELS, 0, 16, 0.5, c -> c.extended().listOverscroll()),
    LIST_SCROLL_FREQUENCY(Group.EXTENDED, "listScrollFrequency", Unit.FREQUENCY, 10, 60, 1,
            c -> c.extended().listScrollFrequency()),
    TEXT_FIELDS_ENABLED(Group.EXTENDED, "textFields", c -> c.extended().textFields()),
    TEXT_CARET_FADE(Group.EXTENDED, "textCaretFade", Unit.PERCENT, 0, 1, 0.05, c -> c.extended().textCaretFade()),
    TEXT_SHAKE(Group.EXTENDED, "textShake", Unit.PIXELS, 0, 3, 0.05, c -> c.extended().textShake()),
    TEXT_CHAR_LIFT(Group.EXTENDED, "textCharLift", Unit.PIXELS, 0, 10, 0.25, c -> c.extended().textCharLift()),
    TRANSITIONS_ENABLED(Group.EXTENDED, "transitions", c -> c.extended().transitions()),
    TRANSITION_OFFSET(Group.EXTENDED, "transitionOffset", Unit.PIXELS, 0, 12, 0.25,
            c -> c.extended().transitionOffset()),
    STAGGER_ENABLED(Group.EXTENDED, "stagger", c -> c.extended().stagger()),
    STAGGER_DELAY(Group.EXTENDED, "staggerDelayMs", Unit.MILLISECONDS, 0, 80, 2, c -> c.extended().staggerDelayMs()),
    HUD_ENABLED(Group.EXTENDED, "hud", c -> c.extended().hud()),
    HUD_HOTBAR_GLIDE(Group.EXTENDED, "hudHotbarGlide", Unit.PIXELS, 0, 16, 0.5, c -> c.extended().hudHotbarGlide()),
    HUD_PULSE_SCALE(Group.EXTENDED, "hudPulseScale", Unit.PERCENT, 0, 0.35, 0.005, c -> c.extended().hudPulseScale()),
    HUD_INDICATOR_LIFT(Group.EXTENDED, "hudIndicatorLift", Unit.PIXELS, 0, 4, 0.1,
            c -> c.extended().hudIndicatorLift()),
    HUD_ACTIONBAR_LIFT(Group.EXTENDED, "hudActionbarLift", Unit.PIXELS, 0, 8, 0.25,
            c -> c.extended().hudActionbarLift()),
    CHAT_ENABLED(Group.EXTENDED, "chat", c -> c.extended().chat()),
    BOSS_BARS_ENABLED(Group.EXTENDED, "bossBars", c -> c.extended().bossBars()),
    TAB_LIST_ENABLED(Group.EXTENDED, "tabList", c -> c.extended().tabList()),
    SUBTITLES_ENABLED(Group.EXTENDED, "subtitles", c -> c.extended().subtitles()),
    TOASTS_ENABLED(Group.EXTENDED, "toasts", c -> c.extended().toasts()),
    CONTAINERS_ENABLED(Group.EXTENDED, "containers", c -> c.extended().containers()),
    ADVANCEMENTS_ENABLED(Group.EXTENDED, "advancements", c -> c.extended().advancements()),
    REDUCED_MOTION(Group.EXTENDED, "reducedMotion", c -> c.extended().reducedMotion());

    public enum Group {
        GENERAL("general"), BUTTONS("buttons"), SLIDERS("sliders"), INVENTORY("inventory"), EXTENDED("extended");

        private final String key;

        Group(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    public enum Unit { FLAG, PERCENT, FREQUENCY, DECIMAL, PIXELS, DEGREES, MILLISECONDS, SECONDS, HERTZ }

    private final Group group;
    private final String key;
    private final Unit unit;
    private final double minimum;
    private final double maximum;
    private final double step;
    private final ToDoubleFunction<JuiceConfig> read;

    ConfigOption(Group group, String key, Predicate<JuiceConfig> read) {
        this(group, key, Unit.FLAG, 0, 1, 1, config -> read.test(config) ? 1 : 0);
    }

    ConfigOption(Group group, String key, Unit unit, double minimum, double maximum, double step,
                 ToDoubleFunction<JuiceConfig> read) {
        this.group = group;
        this.key = key;
        this.unit = unit;
        this.minimum = minimum;
        this.maximum = maximum;
        this.step = step;
        this.read = read;
    }

    public Group group() { return group; }
    public String key() { return key; }
    public Unit unit() { return unit; }
    public double minimum() { return minimum; }
    public double maximum() { return maximum; }
    public double step() { return step; }
    public double read(JuiceConfig config) { return read.applyAsDouble(config); }

    double bound(double value, double fallback) {
        return Double.isFinite(value) ? Math.clamp(value, minimum, maximum) : fallback;
    }
}
