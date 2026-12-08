package ua.shelter.io;

/**
 * Structured representation of a rejected record or file-level error during data loading.
 *
 * @param recordNumber 1-based record index in the file (0 for file-level errors)
 * @param field        field name where validation failed, target identifier, or file path
 * @param message      human-readable rejection reason
 */
public record RejectedRecord(int recordNumber, String field, String message) {

    @Override
    public String toString() {
        if (recordNumber <= 0) {
            return "File error [" + field + "]: " + message;
        }
        return "Record #" + recordNumber + " [" + field + "]: " + message;
    }
}
