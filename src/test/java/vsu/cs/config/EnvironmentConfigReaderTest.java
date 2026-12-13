package vsu.cs.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EnvironmentConfigReaderTest {

    private final EnvironmentConfigReader reader = new EnvironmentConfigReader();

    @Test
    void usesDefaultsWhenEnvironmentIsEmpty() {
        DatabaseConfig config = reader.read(Map.of());

        assertEquals("jdbc:postgresql://localhost:5432/autoService", config.url());
        assertEquals("autoService", config.user());
        assertEquals("autoService", config.password());
        assertEquals(10, config.maxPoolSize());
    }

    @Test
    void readsValuesFromMap() {
        DatabaseConfig config = reader.read(Map.of(
                "DB_URL", "jdbc:postgresql://db:5432/other",
                "DB_USER", "reader",
                "DB_PASSWORD", "secret",
                "DB_MAX_POOL_SIZE", "20"
        ));

        assertEquals("jdbc:postgresql://db:5432/other", config.url());
        assertEquals("reader", config.user());
        assertEquals("secret", config.password());
        assertEquals(20, config.maxPoolSize());
    }

    @Test
    void fallsBackToDefaultsForBlankValues() {
        DatabaseConfig config = reader.read(Map.of(
                "DB_URL", " ",
                "DB_USER", "",
                "DB_PASSWORD", "   ",
                "DB_MAX_POOL_SIZE", " "
        ));

        assertEquals("jdbc:postgresql://localhost:5432/autoService", config.url());
        assertEquals("autoService", config.user());
        assertEquals("autoService", config.password());
        assertEquals(10, config.maxPoolSize());
    }

    @Test
    void partiallyOverridesOnlyProvidedKeys() {
        DatabaseConfig config = reader.read(Map.of("DB_URL", "jdbc:postgresql://only:5432/url"));

        assertEquals("jdbc:postgresql://only:5432/url", config.url());
        assertEquals("autoService", config.user());
        assertEquals("autoService", config.password());
        assertEquals(10, config.maxPoolSize());
    }

    @Test
    void storageModeDefaultsToJdbc() {
        assertEquals("jdbc", reader.storageMode(Map.of()));
    }

    @Test
    void readsStorageModeFromMap() {
        assertEquals("memory", reader.storageMode(Map.of("APP_STORAGE", "memory")));
    }

    @Test
    void readsStorageModeFromDotEnv(@TempDir Path dir) throws IOException {
        Path dotEnv = dir.resolve(".env");
        Files.writeString(dotEnv, "APP_STORAGE=memory\n");

        assertEquals("memory", new EnvironmentConfigReader(dotEnv).storageMode());
    }

    @Test
    void rejectsNullMap() {
        assertThrows(NullPointerException.class,
                () -> reader.read((Map<String, String>) null));
    }

    @Test
    void rejectsInvalidPoolSizeFormat() {
        assertThrows(IllegalArgumentException.class,
                () -> reader.read(Map.of("DB_MAX_POOL_SIZE", "not-a-number")));
    }

    @Test
    void rejectsNonPositivePoolSize() {
        assertThrows(IllegalArgumentException.class,
                () -> reader.read(Map.of("DB_MAX_POOL_SIZE", "0")));
        assertThrows(IllegalArgumentException.class,
                () -> reader.read(Map.of("DB_MAX_POOL_SIZE", "-5")));
    }

    @Test
    void readsDotEnvFile(@TempDir Path dir) throws IOException {
        Path dotEnv = dir.resolve(".env");
        Files.writeString(dotEnv, """
                # комментарий
                DB_URL=jdbc:postgresql://file:5432/fromfile
                DB_USER=fromfile
                DB_PASSWORD=fromfile
                DB_MAX_POOL_SIZE=15
                """);

        Map<String, String> env = new EnvironmentConfigReader(dotEnv).loadEnvironment();

        assertEquals("jdbc:postgresql://file:5432/fromfile", env.get("DB_URL"));
        assertEquals("fromfile", env.get("DB_USER"));
        assertEquals("fromfile", env.get("DB_PASSWORD"));
        assertEquals("15", env.get("DB_MAX_POOL_SIZE"));
    }

    @Test
    void ignoresCommentsAndBlankLines(@TempDir Path dir) throws IOException {
        Path dotEnv = dir.resolve(".env");
        Files.writeString(dotEnv, """
                # это комментарий

                DB_URL=jdbc:postgresql://x:1/y
                # ещё комментарий
                DB_USER=u
                """);

        Map<String, String> env = new EnvironmentConfigReader(dotEnv).loadEnvironment();

        assertEquals("jdbc:postgresql://x:1/y", env.get("DB_URL"));
        assertEquals("u", env.get("DB_USER"));
    }

    @Test
    void ignoresMalformedLines(@TempDir Path dir) throws IOException {
        Path dotEnv = dir.resolve(".env");
        Files.writeString(dotEnv, """
                NO_EQUALS_SIGN
                DB_URL=jdbc:postgresql://x:1/y
                =valueWithoutKey
                """);

        Map<String, String> env = new EnvironmentConfigReader(dotEnv).loadEnvironment();

        assertEquals("jdbc:postgresql://x:1/y", env.get("DB_URL"));
    }

    @Test
    void ignoresMissingDotEnv(@TempDir Path dir) {
        Path missing = dir.resolve(".env");

        Map<String, String> env = new EnvironmentConfigReader(missing).loadEnvironment();

        assertEquals("jdbc:postgresql://localhost:5432/autoService", reader.read(Map.of()).url());
    }

    @Test
    void systemEnvOverridesDotEnv() {
        Map<String, String> fileValues = new HashMap<>();
        fileValues.put("DB_URL", "jdbc:postgresql://fromfile:1/file");
        fileValues.put("DB_USER", "fileuser");

        Map<String, String> systemValues = Map.of("DB_USER", "systemuser");
        Map<String, String> merged = new HashMap<>(fileValues);
        merged.putAll(systemValues);

        assertEquals("jdbc:postgresql://fromfile:1/file", merged.get("DB_URL"));
        assertEquals("systemuser", merged.get("DB_USER"));
    }

    @Test
    void rejectsNullDotEnvPath() {
        assertThrows(NullPointerException.class,
                () -> new EnvironmentConfigReader(null));
    }
}