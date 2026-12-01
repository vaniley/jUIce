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
        if (option.unit() == ConfigOption.Unit.FLAG) {
            normalized = normalized > 0.5 ? 1 : 0;
        }
        if (normalized == option.read(config)) {
            return config;
        }
        if (option != ConfigOption.ENABLED && option != ConfigOption.DEBUG) {
            config = config.withPreset(Preset.CUSTOM);
        }
        JsonObject fields = encode(config);
        writeOption(fields, option, normalized);
        return GSON.fromJson(fields, JuiceConfig.class);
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
