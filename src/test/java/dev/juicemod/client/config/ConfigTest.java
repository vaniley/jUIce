package dev.juicemod.client.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigTest {
    @TempDir
    Path directory;

    @Test
    void roundTripsEveryPresetAndAnAdjustedConfiguration() {
        for (Preset preset : Preset.values()) {
            JuiceConfig chosen = JuiceConfig.defaults().select(preset);
            assertEquals(chosen, roundTrip(chosen));
        }
        JuiceConfig custom = ConfigCodec.update(JuiceConfig.defaults(), ConfigOption.BUTTON_MAGNETISM, 18.5);
        custom = ConfigCodec.update(custom, ConfigOption.BUTTON_SHINE_COOLDOWN, 3.5);
        custom = ConfigCodec.update(custom, ConfigOption.BUTTON_SHINE_CHANCE, 0.45);
        custom = ConfigCodec.update(custom, ConfigOption.ITEM_PICKUP, 0);
        custom = ConfigCodec.update(custom, ConfigOption.TEXT_FIELDS_ENABLED, 0);
        custom = ConfigCodec.update(custom, ConfigOption.CHAT_ENABLED, 0);
        custom = ConfigCodec.update(custom, ConfigOption.BOSS_BARS_ENABLED, 0);
        custom = ConfigCodec.update(custom, ConfigOption.TAB_LIST_ENABLED, 0);
        custom = ConfigCodec.update(custom, ConfigOption.SUBTITLES_ENABLED, 0);
        custom = ConfigCodec.update(custom, ConfigOption.TOASTS_ENABLED, 0);
        custom = ConfigCodec.update(custom, ConfigOption.CONTAINERS_ENABLED, 0);
        custom = ConfigCodec.update(custom, ConfigOption.ADVANCEMENTS_ENABLED, 0);
        custom = ConfigCodec.update(custom, ConfigOption.HUD_HOTBAR_GLIDE, 12);
        assertEquals(Preset.CUSTOM, custom.preset());
        assertEquals(18.5, custom.buttons().magnetism());
        assertEquals(3.5, custom.buttons().shineCooldown());
        assertEquals(0.45, custom.buttons().shineChance());
        assertFalse(custom.inventory().pickup());
        assertFalse(custom.extended().textFields());
        assertFalse(custom.extended().chat());
        assertFalse(custom.extended().bossBars());
        assertFalse(custom.extended().tabList());
        assertFalse(custom.extended().subtitles());
        assertFalse(custom.extended().toasts());
        assertFalse(custom.extended().containers());
        assertFalse(custom.extended().advancements());
        assertEquals(12, custom.extended().hudHotbarGlide());
        assertEquals(custom, roundTrip(custom));
        JuiceConfig resetButtons = ConfigCodec.resetGroup(custom, ConfigOption.Group.BUTTONS);
        assertEquals(JuiceConfig.defaults().buttons(), resetButtons.buttons());
        assertEquals(12, resetButtons.extended().hudHotbarGlide());
    }

    @Test
    void preservesMasterSwitchAndDebugAcrossPresets() {
        JuiceConfig disabled = ConfigCodec.update(JuiceConfig.defaults(), ConfigOption.ENABLED, 0);
        JuiceConfig debugging = ConfigCodec.update(disabled, ConfigOption.DEBUG, 1);
        assertEquals(Preset.JUICY, debugging.preset());
        JuiceConfig smooth = debugging.select(Preset.SMOOTH);
        assertEquals(Preset.SMOOTH, smooth.preset());
        assertEquals(1, smooth.dampingRatio());
        assertFalse(smooth.enabled());
        assertTrue(smooth.debug());
        assertSame(smooth, ConfigCodec.update(smooth, ConfigOption.SPEED, Double.POSITIVE_INFINITY));
    }

    @Test
    void reducedMotionDisablesDisplacementScalingAndPulses() {
        JuiceConfig reduced = JuiceConfig.defaults().select(Preset.REDUCED_MOTION);
        assertEquals(1, reduced.buttons().hoverScale());
        assertEquals(1, reduced.buttons().pressScale());
        assertEquals(0, reduced.buttons().magnetism());
        assertEquals(0, reduced.buttons().shineOpacity());
        assertFalse(reduced.buttons().togglePulse());
        assertFalse(reduced.sliders().settle());
        assertEquals(1, reduced.inventory().hoverScale());
        assertEquals(0, reduced.inventory().tiltDegrees());
        assertFalse(reduced.inventory().pickup());
        assertFalse(reduced.inventory().placement());
        assertFalse(reduced.inventory().stackPulse());
        assertTrue(reduced.extended().tooltips());
        assertFalse(reduced.extended().lists());
        assertTrue(reduced.extended().textFields());
        assertFalse(reduced.extended().transitions());
        assertTrue(reduced.extended().hud());
        assertFalse(reduced.extended().stagger());
        assertTrue(reduced.extended().reducedMotion());
    }

    @Test
    void validatesTypesAndClampsFiniteValuesIndividually() {
        JuiceConfig result = read("""
                {"version":1,"preset":"SMOOTH","speed":100,"enabled":"false","dampingRatio":1e9999,
                 "buttons":{"hoverScale":0.2,"pressScale":null,"magnetism":[4]},"sliders":false,
                 "inventory":{"enabled":false,"tiltDegrees":9}}
                """);
        JuiceConfig smooth = JuiceConfig.defaults().select(Preset.SMOOTH);
        assertEquals(4, result.speed());
        assertTrue(result.enabled());
        assertEquals(1, result.dampingRatio());
        assertEquals(1, result.buttons().hoverScale());
        assertEquals(smooth.buttons().pressScale(), result.buttons().pressScale());
        assertEquals(smooth.buttons().magnetism(), result.buttons().magnetism());
        assertEquals(smooth.sliders(), result.sliders());
        assertFalse(result.inventory().enabled());
        assertEquals(9, result.inventory().tiltDegrees());
    }

    @Test
    void migratesUnversionedAndExplicitV0Values() {
        JuiceConfig result = read("""
                {"motionIntensity":0.6,"animationSpeed":1.25,"preset":"UNKNOWN"}
                """);
        assertEquals(JuiceConfig.VERSION, result.version());
        assertEquals(Preset.JUICY, result.preset());
        assertEquals(0.6, result.intensity());
        assertEquals(1.25, result.speed());
        assertEquals(0.75, read("{\"version\":0,\"speed\":0.75,\"animationSpeed\":1.25}").speed());
    }

    @Test
    void upgradesV1AndRetainsPresetDefaultsForNewEffects() {
        JuiceConfig result = read("""
                {"version":1,"preset":"REDUCED_MOTION","buttons":{"enabled":false},
                 "inventory":{"placement":true}}
                """);
        assertEquals(JuiceConfig.VERSION, result.version());
        assertFalse(result.buttons().enabled());
        assertTrue(result.inventory().placement());
        assertEquals(JuiceConfig.defaults().select(Preset.REDUCED_MOTION).extended(), result.extended());
        assertEquals(result, roundTrip(result));
    }

    @Test
    void versionTwoKeepsExistingTuningAndSuppliesNewPressAndImpactSettings() {
        JuiceConfig old = read("""
                {"version":2,"preset":"CUSTOM","buttons":{"pressScale":0.97,"magnetism":1.5},
                 "sliders":{"dragStretch":0.1},"inventory":{"hoverScale":1.06}}
                """);
        assertEquals(3, old.version());
        assertEquals(0.97, old.buttons().pressScale());
        assertEquals(1.5, old.buttons().magnetism());
        assertEquals(0.1, old.sliders().dragStretch());
        assertEquals(1.06, old.inventory().hoverScale());
        assertTrue(old.sliders().edgeImpact());
        assertEquals(115, old.buttons().pressAttack());
        assertEquals(2.0, old.buttons().shineCooldown());
        assertEquals(0.7, old.buttons().shineChance());
        assertEquals(old, roundTrip(old));
    }

    @Test
    void retainsReducedMotionWhenEditingLegacyProfilesAndSavingCustom() {
        for (int version : new int[]{1, 2}) {
            JuiceConfig legacy = read("{\"version\":" + version + ",\"preset\":\"REDUCED_MOTION\"}");
            assertTrue(legacy.extended().reducedMotion());
            assertTrue(legacy.select(Preset.CUSTOM).extended().reducedMotion());
            JuiceConfig adjusted = ConfigCodec.update(legacy, ConfigOption.SPEED, 1.2);
            assertEquals(Preset.CUSTOM, adjusted.preset());
            assertTrue(roundTrip(adjusted).extended().reducedMotion());
            assertFalse(roundTrip(ConfigCodec.update(adjusted, ConfigOption.REDUCED_MOTION, 0))
                    .extended().reducedMotion());
        }
        JuiceConfig enabled = ConfigCodec.update(JuiceConfig.defaults(), ConfigOption.REDUCED_MOTION, 1);
        assertEquals(Preset.CUSTOM, enabled.preset());
        assertTrue(roundTrip(enabled).extended().reducedMotion());
        assertFalse(enabled.select(Preset.JUICY).extended().reducedMotion());
    }

    @Test
    void rejectsMalformedDocumentsAndInvalidVersions() {
        assertThrows(JsonParseException.class, () -> read("null"));
        assertThrows(JsonParseException.class, () -> read("{version:1}"));
        assertThrows(JsonParseException.class, () -> read("{\"version\":-1}"));
        assertThrows(JsonParseException.class, () -> read("{\"version\":1.25}"));
        assertThrows(JsonParseException.class, () -> read("{\"version\":\"1\"}"));
        assertThrows(ConfigCodec.UnsupportedVersionException.class, () -> read("{\"version\":4}"));
        assertThrows(ConfigCodec.UnsupportedVersionException.class, () -> read("{\"version\":1e1000}"));
    }

    @Test
    void createsMissingConfigAndPreservesMalformedBytesOnReplacement() throws IOException {
        Path path = directory.resolve("juice.json");
        ConfigFile file = new ConfigFile(path);
        assertEquals(JuiceConfig.defaults(), file.read());
        assertFalse(Files.exists(path));
        Files.writeString(path, "{broken JSON");
        JuiceConfig alternate = JuiceConfig.defaults().select(Preset.BOUNCY);
        file.write(alternate);
        assertEquals(alternate, file.read());
        try (var files = Files.list(directory)) {
            Path backup = files.filter(p -> p.getFileName().toString().endsWith(".bak")).findFirst().orElseThrow();
            assertEquals("{broken JSON", Files.readString(backup));
        }
    }

    @Test
    void refusesToOverwriteAFutureFormat() throws IOException {
        Path path = directory.resolve("juice.json");
        String future = "{\"version\":4,\"futureProperty\":42}";
        Files.writeString(path, future);
        ConfigFile file = new ConfigFile(path);
        assertThrows(ConfigCodec.UnsupportedVersionException.class, () -> file.write(JuiceConfig.defaults()));
        assertEquals(future, Files.readString(path));
    }

    @Test
    void everyConfigOptionHasEnglishAndRussianLabelsAndTooltips() throws IOException {
        JsonObject en = readLang("/assets/juice/lang/en_us.json");
        JsonObject ru = readLang("/assets/juice/lang/ru_ru.json");
        for (ConfigOption option : ConfigOption.values()) {
            String key = "juice.config.option." + option.group().key() + "." + option.key();
            assertTrue(en.has(key), "Missing en_us key: " + key);
            assertTrue(ru.has(key), "Missing ru_ru key: " + key);
            assertTrue(en.has(key + ".tooltip"), "Missing en_us tooltip: " + key + ".tooltip");
            assertTrue(ru.has(key + ".tooltip"), "Missing ru_ru tooltip: " + key + ".tooltip");
        }
    }

    @Test
    void updatesEveryOptionDirectlyAndPreservesOtherFields() {
        JuiceConfig base = JuiceConfig.defaults();
        for (ConfigOption option : ConfigOption.values()) {
            double target = option.unit() == ConfigOption.Unit.FLAG
                    ? (option.read(base) > 0.5 ? 0 : 1)
                    : (option.read(base) == option.maximum() ? option.minimum() : option.maximum());
            JuiceConfig updated = ConfigCodec.update(base, option, target);
            assertEquals(target, option.read(updated), option.name());
            assertEquals(updated, roundTrip(updated), option.name());
        }
    }

    private static JsonObject readLang(String resource) throws IOException {
        try (var stream = Objects.requireNonNull(ConfigTest.class.getResourceAsStream(resource), resource);
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static JuiceConfig read(String json) {
        return ConfigCodec.read(new StringReader(json));
    }

    private static JuiceConfig roundTrip(JuiceConfig config) {
        StringWriter writer = new StringWriter();
        ConfigCodec.write(config, writer);
        return read(writer.toString());
    }
}
