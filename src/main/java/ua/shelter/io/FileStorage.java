package ua.shelter.io;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Generic file storage supporting JSON and YAML serialization with ISO-8601 dates.
 *
 * @param <T> element type stored in lists
 */
public class FileStorage<T> {

    private final Class<T> type;
    private final ObjectMapper jsonMapper;
    private final ObjectMapper yamlMapper;

    public FileStorage(Class<T> type) {
        this.type = Objects.requireNonNull(type, "Entity class type must not be null");
        this.jsonMapper = JacksonConfig.createJsonMapper();
        this.yamlMapper = JacksonConfig.createYamlMapper();
    }

    public List<T> load(Path file) throws IOException {
        Objects.requireNonNull(file, "File path must not be null");
        DataFormat format = DataFormat.fromPath(file);
        ObjectMapper mapper = mapperFor(format);
        JavaType listType = mapper.getTypeFactory().constructCollectionType(List.class, type);
        List<T> items = mapper.readValue(file.toFile(), listType);
        return items != null ? items : List.of();
    }

    public void save(Path file, List<T> items) throws IOException {
        Objects.requireNonNull(file, "File path must not be null");
        Objects.requireNonNull(items, "Items list must not be null");
        DataFormat format = DataFormat.fromPath(file);
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        mapperFor(format).writerWithDefaultPrettyPrinter().writeValue(file.toFile(), items);
    }

    private ObjectMapper mapperFor(DataFormat format) {
        return switch (format) {
            case JSON -> jsonMapper;
            case YAML -> yamlMapper;
        };
    }
}