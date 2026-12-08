package ua.shelter.io;

import java.nio.file.Path;
import java.util.Locale;

/**
 * Supported serialization formats resolved by file extension.
 */
public enum DataFormat {
    JSON,
    YAML;

    public static DataFormat fromPath(Path file) {
        if (file == null || file.getFileName() == null) {
            throw new IllegalArgumentException("File path must not be null");
        }
        String fileName = file.getFileName().toString().toLowerCase(Locale.ROOT);
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            throw new IllegalArgumentException("File has no extension: " + fileName);
        }
        String ext = fileName.substring(dotIndex + 1);
        return switch (ext) {
            case "json" -> JSON;
            case "yaml", "yml" -> YAML;
            default -> throw new IllegalArgumentException("Unsupported file format extension '." + ext + "' for file: " + fileName);
        };
    }
}