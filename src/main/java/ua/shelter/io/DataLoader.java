package ua.shelter.io;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.exception.DuplicateIdentityException;
import ua.shelter.repository.GenericRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Loads entities from JSON/YAML files into a {@link GenericRepository},
 * rejecting invalid records, duplicates, and unreadable files without crashing.
 *
 * @param <T> entity type
 */
public class DataLoader<T> {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final FileStorage<T> storage;
    private final Validator validator;

    public DataLoader(Class<T> type) {
        this(new FileStorage<>(type), createDefaultValidator());
    }

    public DataLoader(FileStorage<T> storage, Validator validator) {
        this.storage = Objects.requireNonNull(storage, "FileStorage must not be null");
        this.validator = Objects.requireNonNull(validator, "Validator must not be null");
    }

    public LoadResult loadInto(Path file, GenericRepository<T> repository) {
        Objects.requireNonNull(file, "File path must not be null");
        Objects.requireNonNull(repository, "Repository must not be null");

        String fileLabel = file.toString();
        List<T> rawItems;
        try {
            rawItems = storage.load(file);
        } catch (IOException | RuntimeException e) {
            String errorMsg = "File error [" + fileLabel + "]: " + e.getMessage();
            log.error("Failed to read file '{}': {}", fileLabel, e.getMessage());
            return new LoadResult(fileLabel, 0, 0, List.of(errorMsg));
        }

        int totalRead = rawItems.size();
        int addedCount = 0;
        List<String> rejected = new ArrayList<>();

        for (int i = 0; i < rawItems.size(); i++) {
            int recordNumber = i + 1;
            T item = rawItems.get(i);
            if (item == null) {
                String msg = "Record #" + recordNumber + ": null entry in file";
                rejected.add(msg);
                log.warn("[{}] Rejected {}", fileLabel, msg);
                continue;
            }

            Set<ConstraintViolation<T>> violations = validator.validate(item);
            if (!violations.isEmpty()) {
                String details = violations.stream()
                        .sorted(Comparator.comparing((ConstraintViolation<T> v) -> v.getPropertyPath().toString())
                                .thenComparing(ConstraintViolation::getMessage))
                        .map(v -> {
                            String field = v.getPropertyPath().toString();
                            String target = field.isEmpty() ? "<object>" : field;
                            return target + " -> " + v.getMessage();
                        })
                        .collect(Collectors.joining("; "));
                String msg = "Record #" + recordNumber + " validation failed: " + details;
                rejected.add(msg);
                log.warn("[{}] Rejected {}", fileLabel, msg);
                continue;
            }

            try {
                repository.add(item);
                addedCount++;
            } catch (DuplicateIdentityException | IllegalArgumentException e) {
                String msg = "Record #" + recordNumber + " rejected by repository: " + e.getMessage();
                rejected.add(msg);
                log.warn("[{}] Rejected {}", fileLabel, msg);
            }
        }

        log.info("File '{}' summary: read={}, added={}, rejected={}",
                fileLabel, totalRead, addedCount, rejected.size());
        return new LoadResult(fileLabel, totalRead, addedCount, rejected);
    }

    public static Validator createDefaultValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            return factory.getValidator();
        }
    }
}