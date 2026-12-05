package ua.shelter.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.exception.DuplicateIdentityException;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Generic in-memory repository storing entities of type {@code T} keyed by their unique identity.
 *
 * @param <T> stored entity type
 */
public class GenericRepository<T> {

    private static final Logger log = LoggerFactory.getLogger(GenericRepository.class);

    private final Class<T> type;
    private final IdentityExtractor<T> extractor;
    private final Map<String, T> storage = new LinkedHashMap<>();

    public GenericRepository(Class<T> type, IdentityExtractor<T> extractor) {
        this.type = Objects.requireNonNull(type, "Entity type must not be null");
        this.extractor = Objects.requireNonNull(extractor, "IdentityExtractor must not be null");
    }

    public void add(T item) {
        String id = validateAndExtractId(item);
        if (storage.containsKey(id)) {
            DuplicateIdentityException ex = new DuplicateIdentityException(type, id);
            log.warn("Rejected duplicate entity: {}", ex.getMessage());
            throw ex;
        }
        storage.put(id, item);
        log.info("Added {} with identity '{}'", type.getSimpleName(), id);
    }

    public boolean addIfAbsent(T item) {
        String id = validateAndExtractId(item);
        if (storage.containsKey(id)) {
            log.warn("Skipped duplicate {} with identity '{}'", type.getSimpleName(), id);
            return false;
        }
        storage.put(id, item);
        log.info("Added {} with identity '{}'", type.getSimpleName(), id);
        return true;
    }

    public void addAll(Collection<T> items) {
        if (items == null) {
            throw new IllegalArgumentException("Collection of items must not be null");
        }
        for (T item : items) {
            add(item);
        }
    }

    public boolean removeByIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            log.warn("Attempted to remove {} with blank or null identity", type.getSimpleName());
            return false;
        }
        T removed = storage.remove(identity);
        if (removed != null) {
            log.info("Removed {} with identity '{}'", type.getSimpleName(), identity);
            return true;
        }
        log.warn("{} with identity '{}' was not found for removal", type.getSimpleName(), identity);
        return false;
    }

    public Optional<T> findByIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            log.warn("Search requested for {} with blank or null identity", type.getSimpleName());
            return Optional.empty();
        }
        T found = storage.get(identity);
        if (found != null) {
            log.info("Found {} with identity '{}'", type.getSimpleName(), identity);
            return Optional.of(found);
        }
        log.warn("{} with identity '{}' not found", type.getSimpleName(), identity);
        return Optional.empty();
    }

    public List<T> findAll() {
        return List.copyOf(storage.values());
    }

    public int size() {
        return storage.size();
    }

    private String validateAndExtractId(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item must not be null");
        }
        String id = extractor.identityOf(item);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Extracted identity for " + type.getSimpleName() + " must not be null or blank");
        }
        return id;
    }
}