package ua.shelter.io;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Properties;

/**
 * Loads application configuration properties and resolves file paths without hardcoded literals.
 */
public class AppConfig {

    private final Properties properties;

    public AppConfig(Properties properties) {
        this.properties = Objects.requireNonNull(properties, "Properties must not be null");
    }

    public static AppConfig fromClasspath(String resourceName) {
        Objects.requireNonNull(resourceName, "Resource name must not be null");
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (in == null) {
                throw new IllegalStateException("Configuration resource not found on classpath: " + resourceName);
            }
            props.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load configuration resource: " + resourceName, e);
        }
        return new AppConfig(props);
    }

    public String getRequiredProperty(String key) {
        Objects.requireNonNull(key, "Property key must not be null");
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required configuration key: '" + key + "'");
        }
        return value.trim();
    }

    public Path getRequiredPath(String key) {
        return Path.of(getRequiredProperty(key));
    }

    public int getRequiredInt(String key) {
        String raw = getRequiredProperty(key);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("Configuration key '" + key + "' must be a valid integer, got: '" + raw + "'", ex);
        }
    }
}