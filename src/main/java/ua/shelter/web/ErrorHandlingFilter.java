package ua.shelter.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.exception.DuplicateIdentityException;
import ua.shelter.web.error.ApiError;
import ua.shelter.web.error.ApiException;

import java.io.IOException;
import java.util.Objects;

/**
 * Top-level servlet filter converting all thrown exceptions into unified {@link ApiError} JSON responses.
 */
public class ErrorHandlingFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandlingFilter.class);

    private final JsonSupport jsonSupport;

    public ErrorHandlingFilter(JsonSupport jsonSupport) {
        this.jsonSupport = Objects.requireNonNull(jsonSupport, "JsonSupport must not be null");
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getRequestURI();

        try {
            chain.doFilter(request, response);
        } catch (ApiException ex) {
            ApiError error = new ApiError(
                    ex.getStatus(),
                    ex.getError(),
                    ex.getMessage(),
                    path,
                    ex.getViolations()
            );
            jsonSupport.write(response, ex.getStatus(), error);
        } catch (DuplicateIdentityException ex) {
            ApiError error = ApiError.of(
                    409,
                    "Conflict",
                    ex.getMessage(),
                    path
            );
            jsonSupport.write(response, 409, error);
        } catch (IllegalArgumentException ex) {
            ApiError error = ApiError.of(
                    400,
                    "Bad Request",
                    ex.getMessage() != null ? ex.getMessage() : "Некоректні дані запиту",
                    path
            );
            jsonSupport.write(response, 400, error);
        } catch (Exception ex) {
            log.error("Unhandled exception processing {} {}", request.getMethod(), path, ex);
            ApiError error = ApiError.of(
                    500,
                    "Internal Server Error",
                    "Внутрішня помилка сервера",
                    path
            );
            jsonSupport.write(response, 500, error);
        }
    }
}