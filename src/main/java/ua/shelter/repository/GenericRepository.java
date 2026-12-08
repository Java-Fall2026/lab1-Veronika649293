package ua.shelter.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.exception.DuplicateIdentityException;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Thread-safe generic in-memory repository storing entities of type {@code T} keyed by their unique identity.
 *
 * @param <T> stored entity type
 */
public class GenericRepository<T> {

    private static final Logger log = LoggerFactory.getLogger(GenericRepository.class);

    private final String name;
    private final IdentityExtractor<T> extractor;
    private final Map<String, T> storage = new ConcurrentHashMap<>();

    public GenericRepository(String name, IdentityExtractor<T> extractor) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Repository name must not be null or blank");
        }
        this.name = name;
        this.extractor = Objects.requireNonNull(extractor, "IdentityExtractor must not be null");
    }

    public String getName() {
        return name;
    }

    public String identityOf(T item) {
        return validateAndExtractId(item);
    }

    public void add(T item) {
        String id = validateAndExtractId(item);
        T existing = storage.putIfAbsent(id, item);
        if (existing != null) {
            DuplicateIdentityException ex = new DuplicateIdentityException(name, id);
            log.warn("Rejected duplicate entity: {}", ex.getMessage());
            throw ex;
        }
        log.info("[{}] Added entity with identity '{}'", name, id);
    }

    public boolean addIfAbsent(T item) {
        String id = validateAndExtractId(item);
        T existing = storage.putIfAbsent(id, item);
        if (existing != null) {
            log.warn("[{}] Skipped duplicate entity with identity '{}'", name, id);
            return false;
        }
        log.info("[{}] Added entity with identity '{}'", name, id);
        return true;
    }

    public boolean replace(T item) {
        String id = validateAndExtractId(item);
        T updated = storage.computeIfPresent(id, (key, oldVal) -> item);
        if (updated != null) {
            log.info("[{}] Replaced entity with identity '{}'", name, id);
            return true;
        }
        log.warn("[{}] Entity with identity '{}' not found for replacement", name, id);
        return false;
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
            log.warn("[{}] Attempted to remove entity with blank or null identity", name);
            return false;
        }
        T removed = storage.remove(identity);
        if (removed != null) {
            log.info("[{}] Removed entity with identity '{}'", name, identity);
            return true;
        }
        log.warn("[{}] Entity with identity '{}' was not found for removal", name, identity);
        return false;
    }

    public Optional<T> findByIdentity(String identity) {
        if (identity == null || identity.isBlank()) {
            log.warn("[{}] Search requested with blank or null identity", name);
            return Optional.empty();
        }
        T found = storage.get(identity);
        if (found != null) {
            log.info("[{}] Found entity with identity '{}'", name, identity);
            return Optional.of(found);
        }
        log.warn("[{}] Entity with identity '{}' not found", name, identity);
        return Optional.empty();
    }

    public List<T> findAll() {
        return List.copyOf(storage.values());
    }

    public Stream<T> stream() {
        return storage.values().stream();
    }

    public List<T> findAllSorted(Comparator<T> comparator) {
        Objects.requireNonNull(comparator, "Comparator must not be null");
        List<T> sorted = storage.values().stream()
                .sorted(comparator)
                .toList();
        log.info("[{}] Sorted {} entities using custom comparator", name, sorted.size());
        return sorted;
    }

    public List<T> findAllSortedByIdentity(SortOrder order) {
        Objects.requireNonNull(order, "SortOrder must not be null");
        var keys = new java.util.ArrayList<>(storage.keySet());
        java.util.Collections.sort(keys);
        if (order == SortOrder.DESC) {
            java.util.Collections.reverse(keys);
        }
        var sorted = new java.util.ArrayList<T>(keys.size());
        for (String key : keys) {
            T val = storage.get(key);
            if (val != null) {
                sorted.add(val);
            }
        }
        log.info("[{}] Sorted {} entities by identity ({})", name, sorted.size(), order);
        return java.util.List.copyOf(sorted);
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
            throw new IllegalArgumentException("Extracted identity in repository '" + name + "' must not be null or blank");
        }
        return id;
    }
}