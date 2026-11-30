package ua.shelter.exception;

/**
 * Checked exception thrown when external input data (such as CSV records)
 * is malformed or violates domain constraints.
 */
public class InvalidDataException extends Exception {

    /**
     * Constructs a new InvalidDataException with the specified detail message.
     *
     * @param message the detail message
     */
    public InvalidDataException(String message) {
        super(message);
    }

    /**
     * Constructs a new InvalidDataException with the specified detail message and cause.
     *
     * @param message the detail message
     * @param cause   the underlying cause of the exception
     */
    public InvalidDataException(String message, Throwable cause) {
        super(message, cause);
    }
}