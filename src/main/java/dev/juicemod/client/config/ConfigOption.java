package dev.juicemod.client.config;

import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public enum ConfigOption {
    ENABLED(Group.GENERAL, "enabled", JuiceConfig::enabled),
    INTENSITY(Group.GENERAL, "intensity", Unit.PERCENT, 0, 1.5, 0.05, JuiceConfig::intensity),
    SPEED(Group.GENERAL, "speed", Unit.PERCENT, 0.5, 2, 0.05, JuiceConfig::speed),
    SPRING_FREQUENCY(Group.GENERAL, "springFrequency", Unit.FREQUENCY, 12, 45, 1, JuiceConfig::springFrequency),
    DAMPING_RATIO(Group.GENERAL, "dampingRatio", Unit.DECIMAL, 0.6, 1.5, 0.01, JuiceConfig::dampingRatio),
    DEBUG(Group.GENERAL, "debug", JuiceConfig::debug),

    BUTTONS_ENABLED(Group.BUTTONS, "enabled", c -> c.buttons().enabled()),
    BUTTON_HOVER_SCALE(Group.BUTTONS, "hoverScale", Unit.PERCENT, 1, 1.06, 0.005, c -> c.buttons().hoverScale()),
    BUTTON_PRESS_SCALE(Group.BUTTONS, "pressScale", Unit.PERCENT, 0.94, 1, 0.005, c -> c.buttons().pressScale()),
    BUTTON_MAGNETISM(Group.BUTTONS, "magnetism", Unit.PIXELS, 0, 2, 0.05, c -> c.buttons().magnetism()),
    BUTTON_SHINE_OPACITY(Group.BUTTONS, "shineOpacity", Unit.PERCENT, 0, 0.25, 0.01, c -> c.buttons().shineOpacity()),
    BUTTON_HIGHLIGHT_OPACITY(Group.BUTTONS, "highlightOpacity", Unit.PERCENT, 0, 0.15, 0.01,
            c -> c.buttons().highlightOpacity()),
    BUTTON_FOCUS_OPACITY(Group.BUTTONS, "focusOpacity", Unit.PERCENT, 0, 0.25, 0.01, c -> c.buttons().focusOpacity()),
    BUTTON_SHADOW_OPACITY(Group.BUTTONS, "shadowOpacity", Unit.PERCENT, 0, 0.25, 0.01, c -> c.buttons().shadowOpacity()),
    BUTTON_TOGGLE_PULSE(Group.BUTTONS, "togglePulse", c -> c.buttons().togglePulse()),

    SLIDERS_ENABLED(Group.SLIDERS, "enabled", c -> c.sliders().enabled()),
    SLIDER_HOVER_SCALE(Group.SLIDERS, "hoverScale", Unit.PERCENT, 1, 1.14, 0.01, c -> c.sliders().hoverScale()),
    SLIDER_DRAG_STRETCH(Group.SLIDERS, "dragStretch", Unit.PERCENT, 0, 0.14, 0.01, c -> c.sliders().dragStretch()),
    SLIDER_SETTLE(Group.SLIDERS, "settle", c -> c.sliders().settle()),
    SLIDER_HIGHLIGHT_OPACITY(Group.SLIDERS, "highlightOpacity", Unit.PERCENT, 0, 0.20, 0.01,
            c -> c.sliders().highlightOpacity()),

    INVENTORY_ENABLED(Group.INVENTORY, "enabled", c -> c.inventory().enabled()),
    ITEM_HOVER_SCALE(Group.INVENTORY, "hoverScale", Unit.PERCENT, 1, 1.15, 0.01, c -> c.inventory().hoverScale()),
    ITEM_MAGNETISM(Group.INVENTORY, "magnetism", Unit.PIXELS, 0, 1, 0.05, c -> c.inventory().magnetism()),
    ITEM_TILT_DEGREES(Group.INVENTORY, "tiltDegrees", Unit.DEGREES, 0, 4, 0.1, c -> c.inventory().tiltDegrees()),
    ITEM_SLOT_OPACITY(Group.INVENTORY, "slotOpacity", Unit.PERCENT, 0, 1, 0.05, c -> c.inventory().slotOpacity()),
    ITEM_PICKUP(Group.INVENTORY, "pickup", c -> c.inventory().pickup()),
    ITEM_PLACEMENT(Group.INVENTORY, "placement", c -> c.inventory().placement()),
    ITEM_STACK_PULSE(Group.INVENTORY, "stackPulse", c -> c.inventory().stackPulse()),
    ITEM_DURABILITY(Group.INVENTORY, "durability", c -> c.inventory().durability()),

    TOOLTIPS_ENABLED(Group.EXTENDED, "tooltips", c -> c.extended().tooltips()),
    LISTS_ENABLED(Group.EXTENDED, "lists", c -> c.extended().lists()),
    TEXT_FIELDS_ENABLED(Group.EXTENDED, "textFields", c -> c.extended().textFields()),
    TRANSITIONS_ENABLED(Group.EXTENDED, "transitions", c -> c.extended().transitions()),
    HUD_ENABLED(Group.EXTENDED, "hud", c -> c.extended().hud()),
    STAGGER_ENABLED(Group.EXTENDED, "stagger", c -> c.extended().stagger()),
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

    public enum Unit { FLAG, PERCENT, FREQUENCY, DECIMAL, PIXELS, DEGREES }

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
