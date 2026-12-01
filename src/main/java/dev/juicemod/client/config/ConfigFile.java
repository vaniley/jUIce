package dev.juicemod.client.config;

import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class ConfigFile {
    private final Path file;

    ConfigFile(Path file) {
        this.file = file.toAbsolutePath();
    }

    JuiceConfig read() throws IOException {
        try (Reader reader = Files.newBufferedReader(file)) {
            return ConfigCodec.read(reader);
        } catch (NoSuchFileException ignored) {
            return JuiceConfig.defaults();
        }
    }

    void write(JuiceConfig config) throws IOException {
        Files.createDirectories(file.getParent());
        try {
            read();
        } catch (ConfigCodec.UnsupportedVersionException error) {
            throw error;
        } catch (JsonParseException ignored) {
            Path backup = Files.createTempFile(file.getParent(), file.getFileName() + ".broken-", ".bak");
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        }

        Path temporary = Files.createTempFile(file.getParent(), file.getFileName() + ".", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                ConfigCodec.write(config, writer);
            }
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
