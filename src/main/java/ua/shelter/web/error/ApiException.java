package ua.shelter.web.error;

import java.util.List;

/**
 * Base runtime exception carrying HTTP status metadata and optional field validation violations.
 */
public class ApiException extends RuntimeException {

    private final int status;
    private final String error;
    private final List<FieldViolation> violations;

    public ApiException(int status, String error, String message) {
        this(status, error, message, List.of(), null);
    }

    public ApiException(int status, String error, String message, Throwable cause) {
        this(status, error, message, List.of(), cause);
    }

    public ApiException(int status, String error, String message, List<FieldViolation> violations) {
        this(status, error, message, violations, null);
    }

    public ApiException(int status, String error, String message, List<FieldViolation> violations, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.error = error;
        this.violations = violations == null ? List.of() : List.copyOf(violations);
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public List<FieldViolation> getViolations() {
        return violations;
    }
}