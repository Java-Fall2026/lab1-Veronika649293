package ua.shelter.web;

import jakarta.servlet.http.HttpServletRequest;
import ua.shelter.repository.SortOrder;
import ua.shelter.web.error.BadRequestException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Helper for parsing and validating query parameters (sorting, pagination, dates, integers).
 */
public final class QueryParams {

    private QueryParams() {
    }

    public static SortOrder parseSortOrder(String rawOrder) {
        if (rawOrder == null || rawOrder.isBlank()) {
            return SortOrder.ASC;
        }
        try {
            return SortOrder.valueOf(rawOrder.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Некоректне значення параметра order: '" + rawOrder + "'. Допустимі: ASC, DESC");
        }
    }

    public static <T> Comparator<T> resolveComparator(
            String sortField,
            String rawOrder,
            Map<String, Comparator<T>> comparators,
            Comparator<T> defaultComparator
    ) {
        SortOrder order = parseSortOrder(rawOrder);
        Comparator<T> base;
        if (sortField == null || sortField.isBlank()) {
            base = defaultComparator;
        } else {
            base = comparators.get(sortField.trim());
            if (base == null) {
                throw new BadRequestException("Невідоме поле сортування sort: '" + sortField + "'. Допустимі: " + comparators.keySet());
            }
        }
        return order == SortOrder.DESC ? base.reversed() : base;
    }

    public static Integer parseOptionalNonNegativeInt(HttpServletRequest request, String paramName) {
        String raw = request.getParameter(paramName);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            if (value < 0) {
                throw new BadRequestException("Параметр '" + paramName + "' не може бути від'ємним: " + value);
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Параметр '" + paramName + "' повинен бути цілим числом: '" + raw + "'");
        }
    }

    public static Integer parseOptionalInt(HttpServletRequest request, String paramName) {
        String raw = request.getParameter(paramName);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Параметр '" + paramName + "' повинен бути цілим числом: '" + raw + "'");
        }
    }

    public static LocalDate parseOptionalDate(HttpServletRequest request, String paramName) {
        String raw = request.getParameter(paramName);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Параметр '" + paramName + "' повинен бути датою у форматі YYYY-MM-DD: '" + raw + "'");
        }
    }

    public static <T> List<T> paginate(List<T> items, Integer offset, Integer limit) {
        int start = offset != null ? offset : 0;
        if (start >= items.size()) {
            return List.of();
        }
        int end = limit != null ? Math.min(items.size(), start + limit) : items.size();
        return items.subList(start, end);
    }
}