package dev.juicemod.client.config;

import com.google.gson.JsonParseException;
import java.io.IOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ConfigManager {
    private static final Logger LOGGER = System.getLogger("jUIce");
    private static final ExecutorService SAVES = Executors.newSingleThreadExecutor(
            Thread.ofVirtual().name("jUIce configuration").factory());
    private static volatile JuiceConfig current = JuiceConfig.defaults();
    private static ConfigFile file;

    private ConfigManager() {
    }

    public static void initialize(Path path) {
        file = new ConfigFile(path);
        try {
            current = file.read();
        } catch (JsonParseException | IOException error) {
            current = JuiceConfig.defaults();
            LOGGER.log(Level.WARNING, "Using default jUIce configuration. Could not read " + path, error);
        }
    }

    public static JuiceConfig current() {
        return current;
    }

    public static void apply(JuiceConfig config) {
        current = Objects.requireNonNull(config, "config");
    }

    public static void adjust(ConfigOption option, double value) {
        apply(ConfigCodec.update(current, option, value));
    }

    public static void resetGroup(ConfigOption.Group group) {
        apply(ConfigCodec.resetGroup(current, group));
    }

    public static CompletableFuture<SaveResult> save() {
        JuiceConfig snapshot = current;
        ConfigFile destination = Objects.requireNonNull(file, "Configuration has not been initialized");
        return CompletableFuture.supplyAsync(() -> {
            try {
                destination.write(snapshot);
                return SaveResult.SAVED;
            } catch (ConfigCodec.UnsupportedVersionException error) {
                LOGGER.log(Level.WARNING, "The jUIce configuration uses a newer format", error);
                return SaveResult.NEWER_VERSION;
            } catch (IOException | JsonParseException error) {
                LOGGER.log(Level.WARNING, "Could not save the jUIce configuration", error);
                return SaveResult.FAILED;
            }
        }, SAVES);
    }

    public enum SaveResult { SAVED, NEWER_VERSION, FAILED }
}
