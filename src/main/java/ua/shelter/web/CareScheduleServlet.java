package ua.shelter.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.shelter.model.CareSchedule;
import ua.shelter.repository.CareScheduleRepository;
import ua.shelter.web.PathParser.ParsedRoute;
import ua.shelter.web.PathParser.RouteKind;
import ua.shelter.web.error.BadRequestException;
import ua.shelter.web.error.MethodNotAllowedException;
import ua.shelter.web.error.NotFoundException;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * REST servlet exposing CRUD, search, sorting, pagination, and aggregation endpoints for {@link CareSchedule}.
 */
public class CareScheduleServlet extends HttpServlet {

    private static final Map<String, Comparator<CareSchedule>> SORT_COMPARATORS = Map.of(
            "scheduleKey", Comparator.comparing(CareSchedule::getScheduleKey),
            "feedingsPerDay", Comparator.comparingInt(CareSchedule::getFeedingsPerDay),
            "startDate", Comparator.comparing(CareSchedule::getStartDate),
            "endDate", Comparator.comparing(CareSchedule::getEndDate, Comparator.nullsLast(Comparator.naturalOrder()))
    );

    private final CareScheduleRepository repository;
    private final JsonSupport jsonSupport;

    public CareScheduleServlet(CareScheduleRepository repository, JsonSupport jsonSupport) {
        this.repository = Objects.requireNonNull(repository, "CareScheduleRepository must not be null");
        this.jsonSupport = Objects.requireNonNull(jsonSupport, "JsonSupport must not be null");
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ParsedRoute route = PathParser.parse(req);
        if (route.kind() == RouteKind.STATS) {
            handleStats(resp);
            return;
        }
        if (route.kind() == RouteKind.ITEM) {
            CareSchedule schedule = repository.findByIdentity(route.identity())
                    .orElseThrow(() -> new NotFoundException("Розклад з ключем '" + route.identity() + "' не знайдено"));
            jsonSupport.write(resp, 200, schedule);
            return;
        }

        handleCollectionGet(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ParsedRoute route = PathParser.parse(req);
        if (route.kind() != RouteKind.COLLECTION) {
            throw new MethodNotAllowedException("Метод POST не підтримується для шляху " + req.getRequestURI());
        }

        CareSchedule schedule = jsonSupport.readValid(req, CareSchedule.class);
        repository.add(schedule);

        String id = repository.identityOf(schedule);
        String encodedId = URLEncoder.encode(id, StandardCharsets.UTF_8).replace("+", "%20");
        resp.setHeader("Location", req.getServletPath() + "/" + encodedId);
        jsonSupport.write(resp, 201, schedule);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ParsedRoute route = PathParser.parse(req);
        if (route.kind() != RouteKind.ITEM) {
            throw new MethodNotAllowedException("Метод PUT не підтримується для шляху " + req.getRequestURI());
        }

        CareSchedule schedule = jsonSupport.readValid(req, CareSchedule.class);
        String bodyId = repository.identityOf(schedule);
        if (!route.identity().equals(bodyId)) {
            throw new BadRequestException("Ідентифікатор у тілі ('" + bodyId + "') не збігається зі шляхом ('" + route.identity() + "')");
        }

        boolean replaced = repository.replace(schedule);
        if (!replaced) {
            throw new NotFoundException("Розклад з ключем '" + route.identity() + "' не знайдено");
        }
        jsonSupport.write(resp, 200, schedule);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) {
        ParsedRoute route = PathParser.parse(req);
        if (route.kind() != RouteKind.ITEM) {
            throw new MethodNotAllowedException("Метод DELETE не підтримується для шляху " + req.getRequestURI());
        }

        boolean removed = repository.removeByIdentity(route.identity());
        if (!removed) {
            throw new NotFoundException("Розклад з ключем '" + route.identity() + "' не знайдено");
        }
        resp.setStatus(204);
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String method = req.getMethod();
        if (!Set.of("GET", "POST", "PUT", "DELETE").contains(method)) {
            throw new MethodNotAllowedException("HTTP-метод " + method + " не підтримується");
        }
        super.service(req, resp);
    }

    private void handleCollectionGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String keeperFilter = req.getParameter("keeper");
        Integer minFeedings = QueryParams.parseOptionalInt(req, "minFeedings");
        Integer maxFeedings = QueryParams.parseOptionalInt(req, "maxFeedings");
        if (minFeedings != null && maxFeedings != null && minFeedings > maxFeedings) {
            throw new BadRequestException("Параметр minFeedings (" + minFeedings + ") не може перевищувати maxFeedings (" + maxFeedings + ")");
        }

        Comparator<CareSchedule> comparator = QueryParams.resolveComparator(
                req.getParameter("sort"),
                req.getParameter("order"),
                SORT_COMPARATORS,
                Comparator.comparing(CareSchedule::getScheduleKey)
        );
        Integer offset = QueryParams.parseOptionalNonNegativeInt(req, "offset");
        Integer limit = QueryParams.parseOptionalNonNegativeInt(req, "limit");

        List<CareSchedule> items = repository.findAllSorted(comparator);

        if (keeperFilter != null && !keeperFilter.isBlank()) {
            Set<String> matchingKeys = repository.findByKeeperNameContaining(keeperFilter).stream()
                    .map(CareSchedule::getScheduleKey)
                    .collect(Collectors.toSet());
            items = items.stream()
                    .filter(s -> matchingKeys.contains(s.getScheduleKey()))
                    .toList();
        }

        if (minFeedings != null || maxFeedings != null) {
            int min = minFeedings != null ? minFeedings : Integer.MIN_VALUE;
            int max = maxFeedings != null ? maxFeedings : Integer.MAX_VALUE;
            Set<String> matchingKeys = repository.findByFeedingsPerDayRange(min, max).stream()
                    .map(CareSchedule::getScheduleKey)
                    .collect(Collectors.toSet());
            items = items.stream()
                    .filter(s -> matchingKeys.contains(s.getScheduleKey()))
                    .toList();
        }

        List<CareSchedule> page = QueryParams.paginate(items, offset, limit);
        jsonSupport.write(resp, 200, page);
    }

    private void handleStats(HttpServletResponse resp) throws IOException {
        Map<String, Integer> countByKeeper = new LinkedHashMap<>();
        repository.groupByKeeperBadge().forEach((badge, list) -> countByKeeper.put(badge, list.size()));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalSchedules", repository.size());
        result.put("sumTotalDailyFeedings", repository.sumTotalDailyFeedings());
        result.put("averageFeedingsByKeeperBadge", repository.averageFeedingsByKeeperBadge());
        result.put("schedulesCountByKeeperBadge", countByKeeper);
        jsonSupport.write(resp, 200, result);
    }
}