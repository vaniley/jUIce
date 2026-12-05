package dev.juicemod.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;

final class ConfigCodec {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().setStrictness(Strictness.STRICT).create();

    private ConfigCodec() {
    }

    static JuiceConfig read(Reader reader) {
        JsonObject source = GSON.fromJson(reader, JsonObject.class);
        if (source == null) {
            throw new JsonParseException("Expected a jUIce configuration object");
        }
        int version = version(source);
        if (version == 0) {
            migrateV0(source);
        }
        Preset preset = preset(source.get("preset"));
        JuiceConfig defaults = preset.configuration(true, false);
        JsonObject normalized = encode(defaults);
        for (ConfigOption option : ConfigOption.values()) {
            JsonObject group = group(source, option.group());
            if (group == null || !(group.get(option.key()) instanceof JsonPrimitive field)) {
                continue;
            }
            if (option.unit() == ConfigOption.Unit.FLAG && field.isBoolean()) {
                writeOption(normalized, option, field.getAsBoolean() ? 1 : 0);
            } else if (option.unit() != ConfigOption.Unit.FLAG && field.isNumber()) {
                writeOption(normalized, option, option.bound(field.getAsDouble(), option.read(defaults)));
            }
        }
        return GSON.fromJson(normalized, JuiceConfig.class);
    }

    static void write(JuiceConfig config, Writer writer) {
        GSON.toJson(config, writer);
    }

    static JuiceConfig update(JuiceConfig config, ConfigOption option, double value) {
        double normalized = option.bound(value, option.read(config));
        boolean flag = normalized > 0.5;
        if (option.unit() == ConfigOption.Unit.FLAG) {
            normalized = flag ? 1 : 0;
        }
        if (normalized == option.read(config)) {
            return config;
        }
        Preset preset = (option == ConfigOption.ENABLED || option == ConfigOption.DEBUG)
                ? config.preset() : Preset.CUSTOM;
        JuiceConfig.Buttons b = config.buttons();
        JuiceConfig.Sliders s = config.sliders();
        JuiceConfig.Inventory inv = config.inventory();
        JuiceConfig.Extended ext = config.extended();
        return switch (option) {
            case ENABLED -> new JuiceConfig(JuiceConfig.VERSION, preset, flag, config.intensity(), config.speed(),
                    config.springFrequency(), config.dampingRatio(), config.debug(), b, s, inv, ext);
            case INTENSITY -> new JuiceConfig(JuiceConfig.VERSION, preset, config.enabled(), normalized, config.speed(),
                    config.springFrequency(), config.dampingRatio(), config.debug(), b, s, inv, ext);
            case SPEED -> new JuiceConfig(JuiceConfig.VERSION, preset, config.enabled(), config.intensity(), normalized,
                    config.springFrequency(), config.dampingRatio(), config.debug(), b, s, inv, ext);
            case SPRING_FREQUENCY -> new JuiceConfig(JuiceConfig.VERSION, preset, config.enabled(), config.intensity(),
                    config.speed(), normalized, config.dampingRatio(), config.debug(), b, s, inv, ext);
            case DAMPING_RATIO -> new JuiceConfig(JuiceConfig.VERSION, preset, config.enabled(), config.intensity(),
                    config.speed(), config.springFrequency(), normalized, config.debug(), b, s, inv, ext);
            case DEBUG -> new JuiceConfig(JuiceConfig.VERSION, preset, config.enabled(), config.intensity(),
                    config.speed(), config.springFrequency(), config.dampingRatio(), flag, b, s, inv, ext);
            case BUTTONS_ENABLED, BUTTON_HOVER_SCALE, BUTTON_PRESS_SCALE, BUTTON_PRESS_ATTACK, BUTTON_PRESS_REBOUND,
                 BUTTON_PRESS_DAMPING, BUTTON_PRESS_HOLD, BUTTON_PRESS_SINK, BUTTON_PRESS_SQUASH, BUTTON_MAGNETISM,
                 BUTTON_SHINE_OPACITY, BUTTON_SHINE_DURATION, BUTTON_SHINE_COOLDOWN, BUTTON_SHINE_CHANCE,
                 BUTTON_HIGHLIGHT_OPACITY, BUTTON_FOCUS_OPACITY, BUTTON_SHADOW_OPACITY, BUTTON_TOGGLE_PULSE,
                 BUTTON_TOGGLE_PULSE_SCALE -> new JuiceConfig(JuiceConfig.VERSION, preset, config.enabled(),
                    config.intensity(), config.speed(), config.springFrequency(), config.dampingRatio(),
                    config.debug(), updateButtons(b, option, normalized, flag), s, inv, ext);
            case SLIDERS_ENABLED, SLIDER_TRACK_SCALE, SLIDER_TRACK_HIGHLIGHT_OPACITY, SLIDER_HOVER_SCALE,
                 SLIDER_DRAG_STRETCH, SLIDER_SETTLE, SLIDER_HIGHLIGHT_OPACITY, SLIDER_MAX_LAG, SLIDER_EDGE_IMPACT,
                 SLIDER_IMPACT_STRENGTH, SLIDER_IMPACT_VERTICAL, SLIDER_IMPACT_SENSITIVITY, SLIDER_IMPACT_DURATION,
                 SLIDER_IMPACT_FREQUENCY -> new JuiceConfig(JuiceConfig.VERSION, preset, config.enabled(),
                    config.intensity(), config.speed(), config.springFrequency(), config.dampingRatio(),
                    config.debug(), b, updateSliders(s, option, normalized, flag), inv, ext);
            case INVENTORY_ENABLED, ITEM_HOVER_SCALE, ITEM_MAGNETISM, ITEM_TILT_DEGREES, ITEM_SLOT_OPACITY,
                 ITEM_PICKUP, ITEM_PLACEMENT, ITEM_STACK_PULSE, ITEM_PICKUP_SCALE, ITEM_PLACEMENT_SCALE,
                 ITEM_STACK_PULSE_SCALE, ITEM_DURABILITY -> new JuiceConfig(JuiceConfig.VERSION, preset,
                    config.enabled(), config.intensity(), config.speed(), config.springFrequency(),
                    config.dampingRatio(), config.debug(), b, s, updateInventory(inv, option, normalized, flag), ext);
            case TOOLTIPS_ENABLED, TOOLTIP_SCALE, TOOLTIP_FADE, TOOLTIP_LAG, TOOLTIP_SWING, LISTS_ENABLED, LIST_HIGHLIGHT_OPACITY,
                 LIST_OVERSCROLL, LIST_SCROLL_FREQUENCY, TEXT_FIELDS_ENABLED, TEXT_CARET_FADE, TEXT_SHAKE,
                 TEXT_CHAR_LIFT, TRANSITIONS_ENABLED, TRANSITION_OFFSET, STAGGER_ENABLED, STAGGER_DELAY, HUD_ENABLED,
                 HUD_HOTBAR_GLIDE, HUD_PULSE_SCALE, HUD_INDICATOR_LIFT, HUD_ACTIONBAR_LIFT,
                 CHAT_ENABLED, BOSS_BARS_ENABLED, TAB_LIST_ENABLED, SUBTITLES_ENABLED, TOASTS_ENABLED,
                 CONTAINERS_ENABLED, ADVANCEMENTS_ENABLED, REDUCED_MOTION -> new JuiceConfig(JuiceConfig.VERSION, preset,
                    config.enabled(), config.intensity(), config.speed(), config.springFrequency(),
                    config.dampingRatio(), config.debug(), b, s, inv, updateExtended(ext, option, normalized, flag));
        };
    }

    private static JuiceConfig.Buttons updateButtons(JuiceConfig.Buttons b, ConfigOption option, double v, boolean f) {
        return new JuiceConfig.Buttons(
                option == ConfigOption.BUTTONS_ENABLED ? f : b.enabled(),
                option == ConfigOption.BUTTON_HOVER_SCALE ? v : b.hoverScale(),
                option == ConfigOption.BUTTON_PRESS_SCALE ? v : b.pressScale(),
                option == ConfigOption.BUTTON_MAGNETISM ? v : b.magnetism(),
                option == ConfigOption.BUTTON_SHINE_OPACITY ? v : b.shineOpacity(),
                option == ConfigOption.BUTTON_HIGHLIGHT_OPACITY ? v : b.highlightOpacity(),
                option == ConfigOption.BUTTON_FOCUS_OPACITY ? v : b.focusOpacity(),
                option == ConfigOption.BUTTON_SHADOW_OPACITY ? v : b.shadowOpacity(),
                option == ConfigOption.BUTTON_TOGGLE_PULSE ? f : b.togglePulse(),
                option == ConfigOption.BUTTON_PRESS_ATTACK ? v : b.pressAttack(),
                option == ConfigOption.BUTTON_PRESS_REBOUND ? v : b.pressRebound(),
                option == ConfigOption.BUTTON_PRESS_DAMPING ? v : b.pressDamping(),
                option == ConfigOption.BUTTON_PRESS_HOLD ? v : b.pressHoldMs(),
                option == ConfigOption.BUTTON_PRESS_SINK ? v : b.pressSink(),
                option == ConfigOption.BUTTON_PRESS_SQUASH ? v : b.pressSquash(),
                option == ConfigOption.BUTTON_SHINE_DURATION ? v : b.shineDurationMs(),
                option == ConfigOption.BUTTON_SHINE_COOLDOWN ? v : b.shineCooldown(),
                option == ConfigOption.BUTTON_SHINE_CHANCE ? v : b.shineChance(),
                option == ConfigOption.BUTTON_TOGGLE_PULSE_SCALE ? v : b.togglePulseScale());
    }

    private static JuiceConfig.Sliders updateSliders(JuiceConfig.Sliders s, ConfigOption option, double v, boolean f) {
        return new JuiceConfig.Sliders(
                option == ConfigOption.SLIDERS_ENABLED ? f : s.enabled(),
                option == ConfigOption.SLIDER_HOVER_SCALE ? v : s.hoverScale(),
                option == ConfigOption.SLIDER_DRAG_STRETCH ? v : s.dragStretch(),
                option == ConfigOption.SLIDER_SETTLE ? f : s.settle(),
                option == ConfigOption.SLIDER_HIGHLIGHT_OPACITY ? v : s.highlightOpacity(),
                option == ConfigOption.SLIDER_MAX_LAG ? v : s.maxLag(),
                option == ConfigOption.SLIDER_EDGE_IMPACT ? f : s.edgeImpact(),
                option == ConfigOption.SLIDER_IMPACT_STRENGTH ? v : s.impactStrength(),
                option == ConfigOption.SLIDER_IMPACT_SENSITIVITY ? v : s.impactSensitivity(),
                option == ConfigOption.SLIDER_IMPACT_DURATION ? v : s.impactDurationMs(),
                option == ConfigOption.SLIDER_IMPACT_FREQUENCY ? v : s.impactFrequency(),
                option == ConfigOption.SLIDER_TRACK_SCALE ? v : s.trackScale(),
                option == ConfigOption.SLIDER_TRACK_HIGHLIGHT_OPACITY ? v : s.trackHighlightOpacity(),
                option == ConfigOption.SLIDER_IMPACT_VERTICAL ? v : s.impactVertical());
    }

    private static JuiceConfig.Inventory updateInventory(JuiceConfig.Inventory i, ConfigOption option, double v,
                                                         boolean f) {
        return new JuiceConfig.Inventory(
                option == ConfigOption.INVENTORY_ENABLED ? f : i.enabled(),
                option == ConfigOption.ITEM_HOVER_SCALE ? v : i.hoverScale(),
                option == ConfigOption.ITEM_MAGNETISM ? v : i.magnetism(),
                option == ConfigOption.ITEM_TILT_DEGREES ? v : i.tiltDegrees(),
                option == ConfigOption.ITEM_SLOT_OPACITY ? v : i.slotOpacity(),
                option == ConfigOption.ITEM_PICKUP ? f : i.pickup(),
                option == ConfigOption.ITEM_PLACEMENT ? f : i.placement(),
                option == ConfigOption.ITEM_STACK_PULSE ? f : i.stackPulse(),
                option == ConfigOption.ITEM_DURABILITY ? f : i.durability(),
                option == ConfigOption.ITEM_PICKUP_SCALE ? v : i.pickupScale(),
                option == ConfigOption.ITEM_PLACEMENT_SCALE ? v : i.placementScale(),
                option == ConfigOption.ITEM_STACK_PULSE_SCALE ? v : i.stackPulseScale());
    }

    private static JuiceConfig.Extended updateExtended(JuiceConfig.Extended e, ConfigOption option, double v,
                                                       boolean f) {
        return new JuiceConfig.Extended(
                option == ConfigOption.TOOLTIPS_ENABLED ? f : e.tooltips(),
                option == ConfigOption.LISTS_ENABLED ? f : e.lists(),
                option == ConfigOption.TEXT_FIELDS_ENABLED ? f : e.textFields(),
                option == ConfigOption.TRANSITIONS_ENABLED ? f : e.transitions(),
                option == ConfigOption.HUD_ENABLED ? f : e.hud(),
                option == ConfigOption.STAGGER_ENABLED ? f : e.stagger(),
                option == ConfigOption.REDUCED_MOTION ? f : e.reducedMotion(),
                option == ConfigOption.TOOLTIP_SCALE ? v : e.tooltipScale(),
                option == ConfigOption.TOOLTIP_FADE ? v : e.tooltipFade(),
                option == ConfigOption.LIST_HIGHLIGHT_OPACITY ? v : e.listHighlightOpacity(),
                option == ConfigOption.TRANSITION_OFFSET ? v : e.transitionOffset(),
                option == ConfigOption.STAGGER_DELAY ? v : e.staggerDelayMs(),
                option == ConfigOption.HUD_HOTBAR_GLIDE ? v : e.hudHotbarGlide(),
                option == ConfigOption.HUD_PULSE_SCALE ? v : e.hudPulseScale(),
                option == ConfigOption.LIST_OVERSCROLL ? v : e.listOverscroll(),
                option == ConfigOption.LIST_SCROLL_FREQUENCY ? v : e.listScrollFrequency(),
                option == ConfigOption.TEXT_CARET_FADE ? v : e.textCaretFade(),
                option == ConfigOption.HUD_INDICATOR_LIFT ? v : e.hudIndicatorLift(),
                option == ConfigOption.HUD_ACTIONBAR_LIFT ? v : e.hudActionbarLift(),
                option == ConfigOption.TOOLTIP_LAG ? v : e.tooltipLag(),
                option == ConfigOption.TOOLTIP_SWING ? v : e.tooltipSwing(),
                option == ConfigOption.TEXT_SHAKE ? v : e.textShake(),
                option == ConfigOption.TEXT_CHAR_LIFT ? v : e.textCharLift(),
                option == ConfigOption.CHAT_ENABLED ? f : e.chat(),
                option == ConfigOption.BOSS_BARS_ENABLED ? f : e.bossBars(),
                option == ConfigOption.TAB_LIST_ENABLED ? f : e.tabList(),
                option == ConfigOption.SUBTITLES_ENABLED ? f : e.subtitles(),
                option == ConfigOption.TOASTS_ENABLED ? f : e.toasts(),
                option == ConfigOption.CONTAINERS_ENABLED ? f : e.containers(),
                option == ConfigOption.ADVANCEMENTS_ENABLED ? f : e.advancements());
    }

    static JuiceConfig resetGroup(JuiceConfig config, ConfigOption.Group group) {
        JuiceConfig defaults = JuiceConfig.defaults();
        JuiceConfig updated = switch (group) {
            case GENERAL -> new JuiceConfig(JuiceConfig.VERSION, config.preset(), defaults.enabled(),
                    defaults.intensity(), defaults.speed(), defaults.springFrequency(), defaults.dampingRatio(),
                    defaults.debug(), config.buttons(), config.sliders(), config.inventory(), config.extended());
            case BUTTONS -> new JuiceConfig(JuiceConfig.VERSION, Preset.CUSTOM, config.enabled(),
                    config.intensity(), config.speed(), config.springFrequency(), config.dampingRatio(),
                    config.debug(), defaults.buttons(), config.sliders(), config.inventory(), config.extended());
            case SLIDERS -> new JuiceConfig(JuiceConfig.VERSION, Preset.CUSTOM, config.enabled(),
                    config.intensity(), config.speed(), config.springFrequency(), config.dampingRatio(),
                    config.debug(), config.buttons(), defaults.sliders(), config.inventory(), config.extended());
            case INVENTORY -> new JuiceConfig(JuiceConfig.VERSION, Preset.CUSTOM, config.enabled(),
                    config.intensity(), config.speed(), config.springFrequency(), config.dampingRatio(),
                    config.debug(), config.buttons(), config.sliders(), defaults.inventory(), config.extended());
            case EXTENDED -> new JuiceConfig(JuiceConfig.VERSION, Preset.CUSTOM, config.enabled(),
                    config.intensity(), config.speed(), config.springFrequency(), config.dampingRatio(),
                    config.debug(), config.buttons(), config.sliders(), config.inventory(), defaults.extended());
        };
        return updated.withPreset(Preset.JUICY).equals(defaults) ? defaults : updated;
    }

    private static JsonObject encode(JuiceConfig config) {
        return GSON.toJsonTree(config).getAsJsonObject();
    }

    private static void writeOption(JsonObject fields, ConfigOption option, double value) {
        JsonObject group = group(fields, option.group());
        if (option.unit() == ConfigOption.Unit.FLAG) {
            group.addProperty(option.key(), value > 0.5);
        } else {
            group.addProperty(option.key(), value);
        }
    }

    private static JsonObject group(JsonObject source, ConfigOption.Group group) {
        return group == ConfigOption.Group.GENERAL ? source
                : source.get(group.key()) instanceof JsonObject category ? category : null;
    }

    private static int version(JsonObject source) {
        if (!source.has("version")) {
            return 0;
        }
        if (source.get("version") instanceof JsonPrimitive value && value.isNumber()) {
            try {
                BigDecimal version = value.getAsBigDecimal().stripTrailingZeros();
                if (version.signum() >= 0 && version.scale() <= 0) {
                    if (version.compareTo(BigDecimal.valueOf(JuiceConfig.VERSION)) > 0) {
                        throw new UnsupportedVersionException(value.getAsString());
                    }
                    return version.intValueExact();
                }
            } catch (ArithmeticException | NumberFormatException ignored) {
                // Only non-negative integer versions are defined.
            }
        }
        throw new JsonParseException("Invalid jUIce configuration version");
    }

    private static Preset preset(JsonElement field) {
        if (field instanceof JsonPrimitive value && value.isString()) {
            try {
                return Preset.valueOf(value.getAsString());
            } catch (IllegalArgumentException ignored) {
                // An unavailable preset falls back to the default values.
            }
        }
        return Preset.JUICY;
    }

    private static void migrateV0(JsonObject fields) {
        rename(fields, "motionIntensity", "intensity");
        rename(fields, "animationSpeed", "speed");
    }

    private static void rename(JsonObject fields, String oldName, String newName) {
        if (!fields.has(newName) && fields.has(oldName)) {
            fields.add(newName, fields.get(oldName));
        }
    }

    static final class UnsupportedVersionException extends JsonParseException {
        private static final long serialVersionUID = 1L;

        UnsupportedVersionException(String version) {
            super("Unsupported jUIce configuration version " + version);
        }
    }
}
