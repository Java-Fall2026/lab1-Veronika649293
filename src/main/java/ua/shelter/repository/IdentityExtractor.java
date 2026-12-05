package ua.shelter.repository;

/**
 * Functional interface for extracting a unique string identity from an entity of type {@code T}.
 *
 * @param <T> entity type
 */
@FunctionalInterface
public interface IdentityExtractor<T> {

    /**
     * Extracts the unique identity string of the given item.
     *
     * @param item domain object
     * @return unique identity string
     */
    String identityOf(T item);
}