package ua.shelter.web.error;

/**
 * Single field or object validation error entry in an API error response.
 */
public record FieldViolation(String field, String message) {
}