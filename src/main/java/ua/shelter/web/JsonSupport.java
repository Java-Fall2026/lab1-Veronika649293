package ua.shelter.web;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import ua.shelter.web.error.BadRequestException;
import ua.shelter.web.error.FieldViolation;
import ua.shelter.web.error.UnsupportedMediaTypeException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Helper component handling JSON request deserialization, Jakarta Bean Validation, and UTF-8 JSON responses.
 */
public class JsonSupport {

    public static final String JSON_CONTENT_TYPE = "application/json; charset=UTF-8";

    private final ObjectMapper mapper;
    private final Validator validator;

    public JsonSupport(ObjectMapper mapper, Validator validator) {
        this.mapper = Objects.requireNonNull(mapper, "ObjectMapper must not be null");
        this.validator = Objects.requireNonNull(validator, "Validator must not be null");
    }

    public <T> T readValid(HttpServletRequest request, Class<T> type) throws IOException {
        Objects.requireNonNull(request, "Request must not be null");
        Objects.requireNonNull(type, "Target class type must not be null");

        String contentType = request.getContentType();
        if (contentType == null || !isJsonMediaType(contentType)) {
            throw new UnsupportedMediaTypeException("Очікується Content-Type: application/json");
        }

        T parsed;
        try (InputStream in = request.getInputStream()) {
            byte[] bodyBytes = in.readAllBytes();
            if (bodyBytes.length == 0) {
                throw new BadRequestException("Тіло запиту не може бути порожнім");
            }
            parsed = mapper.readValue(bodyBytes, type);
        } catch (JacksonException ex) {
            throw new BadRequestException("Некоректний формат JSON у тілі запиту", ex);
        }

        if (parsed == null) {
            throw new BadRequestException("Тіло JSON не може бути null");
        }

        Set<ConstraintViolation<T>> violations = validator.validate(parsed);
        if (!violations.isEmpty()) {
            List<FieldViolation> details = violations.stream()
                    .map(v -> new FieldViolation(extractFieldName(v), v.getMessage()))
                    .sorted(Comparator.comparing(FieldViolation::field).thenComparing(FieldViolation::message))
                    .toList();
            throw new BadRequestException("Тіло запиту не пройшло валідацію", details);
        }

        return parsed;
    }

    public <T> void write(HttpServletResponse response, int status, T body) throws IOException {
        Objects.requireNonNull(response, "Response must not be null");
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(JSON_CONTENT_TYPE);
        mapper.writeValue(response.getOutputStream(), body);
    }

    private static boolean isJsonMediaType(String contentType) {
        String mediaType = contentType.split(";")[0].trim().toLowerCase();
        return "application/json".equals(mediaType);
    }

    private static String extractFieldName(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        return path.isBlank() ? "<object>" : path;
    }
}