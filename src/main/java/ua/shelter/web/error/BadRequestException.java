package ua.shelter.web.error;

import java.util.List;

public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(400, "Bad Request", message);
    }

    public BadRequestException(String message, Throwable cause) {
        super(400, "Bad Request", message, cause);
    }

    public BadRequestException(String message, List<FieldViolation> violations) {
        super(400, "Bad Request", message, violations);
    }
}