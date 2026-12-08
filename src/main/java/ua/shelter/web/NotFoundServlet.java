package ua.shelter.web;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.shelter.web.error.NotFoundException;

/**
 * Fallback servlet mapped to {@code /*} ensuring unmapped routes throw {@link NotFoundException}
 * so {@link ErrorHandlingFilter} renders them as unified JSON {@code ApiError} responses.
 */
public class NotFoundServlet extends HttpServlet {

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) {
        throw new NotFoundException("Ендпоінт '" + req.getRequestURI() + "' не знайдено");
    }
}