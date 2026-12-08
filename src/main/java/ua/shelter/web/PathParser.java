package ua.shelter.web;

import jakarta.servlet.http.HttpServletRequest;
import ua.shelter.web.error.NotFoundException;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Utility for parsing servlet sub-paths into collection, stats, or item identity segments.
 */
public final class PathParser {

    public enum RouteKind {
        COLLECTION,
        STATS,
        ITEM
    }

    public record ParsedRoute(RouteKind kind, String identity) {
    }

    private PathParser() {
    }

    public static ParsedRoute parse(HttpServletRequest request) {
        String rawUri = request.getRequestURI();
        String servletPath = request.getServletPath();
        String subPath = rawUri.substring(servletPath.length());

        if (subPath.isEmpty() || "/".equals(subPath)) {
            return new ParsedRoute(RouteKind.COLLECTION, null);
        }

        String trimmed = subPath.startsWith("/") ? subPath.substring(1) : subPath;
        if (trimmed.contains("/")) {
            throw new NotFoundException("Ресурс за шляхом '" + rawUri + "' не знайдено");
        }

        String decodedSegment = URLDecoder.decode(trimmed, StandardCharsets.UTF_8);
        if ("stats".equals(decodedSegment)) {
            return new ParsedRoute(RouteKind.STATS, null);
        }

        return new ParsedRoute(RouteKind.ITEM, decodedSegment);
    }
}