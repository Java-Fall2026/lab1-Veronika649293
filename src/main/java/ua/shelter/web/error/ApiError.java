package ua.shelter.web.error;

import java.util.List;

/**
 * Unified error response payload returned for all HTTP 4xx and 5xx errors.
 */
public record ApiError(
        int status,
        String error,
        String message,
        String path,
        List<FieldViolation> violations
) {
    public ApiError {
        violations = violations == null ? List.of() : List.copyOf(violations);
    }

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(status, error, message, path, List.of());
    }
}