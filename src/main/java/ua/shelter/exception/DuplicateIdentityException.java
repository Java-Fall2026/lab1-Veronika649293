package ua.shelter.exception;

/**
 * Unchecked exception thrown when an entity with an already existing identity
 * is added to a repository.
 */
public class DuplicateIdentityException extends IllegalStateException {

    public DuplicateIdentityException(String repositoryName, String identity) {
        super("Duplicate identity '" + identity + "' in repository '" + repositoryName + "'");
    }
}