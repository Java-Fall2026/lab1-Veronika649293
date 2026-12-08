package ua.shelter.web;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ua.shelter.model.Animal;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;
import ua.shelter.repository.AnimalRepository;
import ua.shelter.web.PathParser.ParsedRoute;
import ua.shelter.web.PathParser.RouteKind;
import ua.shelter.web.error.BadRequestException;
import ua.shelter.web.error.MethodNotAllowedException;
import ua.shelter.web.error.NotFoundException;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * REST servlet exposing CRUD, search, sorting, pagination, and aggregation endpoints for {@link Animal}.
 */
public class AnimalServlet extends HttpServlet {

    private static final Map<String, Comparator<Animal>> SORT_COMPARATORS = Map.of(
            "chipNumber", Comparator.comparing(Animal::getChipNumber),
            "nickname", Comparator.comparing(Animal::getNickname, String.CASE_INSENSITIVE_ORDER),
            "birthDate", Comparator.comparing(Animal::getBirthDate),
            "health", Comparator.comparing(Animal::getHealth),
            "dailyFood", Comparator.comparingDouble(a -> a.getSpecies().diet().getBaseFoodKgPerDay())
    );

    private final AnimalRepository repository;
    private final JsonSupport jsonSupport;

    public AnimalServlet(AnimalRepository repository, JsonSupport jsonSupport) {
        this.repository = Objects.requireNonNull(repository, "AnimalRepository must not be null");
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
            Animal animal = repository.findByIdentity(route.identity())
                    .orElseThrow(() -> new NotFoundException("Тварину з чипом '" + route.identity() + "' не знайдено"));
            jsonSupport.write(resp, 200, animal);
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

        Animal animal = jsonSupport.readValid(req, Animal.class);
        repository.add(animal);

        String id = repository.identityOf(animal);
        String encodedId = URLEncoder.encode(id, StandardCharsets.UTF_8).replace("+", "%20");
        resp.setHeader("Location", req.getServletPath() + "/" + encodedId);
        jsonSupport.write(resp, 201, animal);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ParsedRoute route = PathParser.parse(req);
        if (route.kind() != RouteKind.ITEM) {
            throw new MethodNotAllowedException("Метод PUT не підтримується для шляху " + req.getRequestURI());
        }

        Animal animal = jsonSupport.readValid(req, Animal.class);
        String bodyId = repository.identityOf(animal);
        if (!route.identity().equals(bodyId)) {
            throw new BadRequestException("Ідентифікатор у тілі ('" + bodyId + "') не збігається зі шляхом ('" + route.identity() + "')");
        }

        boolean replaced = repository.replace(animal);
        if (!replaced) {
            throw new NotFoundException("Тварину з чипом '" + route.identity() + "' не знайдено");
        }
        jsonSupport.write(resp, 200, animal);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) {
        ParsedRoute route = PathParser.parse(req);
        if (route.kind() != RouteKind.ITEM) {
            throw new MethodNotAllowedException("Метод DELETE не підтримується для шляху " + req.getRequestURI());
        }

        boolean removed = repository.removeByIdentity(route.identity());
        if (!removed) {
            throw new NotFoundException("Тварину з чипом '" + route.identity() + "' не знайдено");
        }
        resp.setStatus(204);
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws jakarta.servlet.ServletException, IOException {
        String method = req.getMethod();
        if (!Set.of("GET", "POST", "PUT", "DELETE").contains(method)) {
            throw new MethodNotAllowedException("HTTP-метод " + method + " не підтримується");
        }
        super.service(req, resp);
    }

    private void handleCollectionGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String nicknameFilter = req.getParameter("nickname");
        LocalDate bornFrom = QueryParams.parseOptionalDate(req, "bornFrom");
        LocalDate bornTo = QueryParams.parseOptionalDate(req, "bornTo");
        if (bornFrom != null && bornTo != null && bornFrom.isAfter(bornTo)) {
            throw new BadRequestException("Дата bornFrom (" + bornFrom + ") не може бути пізніше за bornTo (" + bornTo + ")");
        }

        Comparator<Animal> comparator = QueryParams.resolveComparator(
                req.getParameter("sort"),
                req.getParameter("order"),
                SORT_COMPARATORS,
                Comparator.comparing(Animal::getChipNumber)
        );
        Integer offset = QueryParams.parseOptionalNonNegativeInt(req, "offset");
        Integer limit = QueryParams.parseOptionalNonNegativeInt(req, "limit");

        List<Animal> items = repository.findAllSorted(comparator);

        if (nicknameFilter != null && !nicknameFilter.isBlank()) {
            Set<String> matchingIds = repository.findByNicknameContaining(nicknameFilter).stream()
                    .map(Animal::getChipNumber)
                    .collect(Collectors.toSet());
            items = items.stream()
                    .filter(a -> matchingIds.contains(a.getChipNumber()))
                    .toList();
        }

        if (bornFrom != null || bornTo != null) {
            LocalDate from = bornFrom != null ? bornFrom : LocalDate.of(1900, 1, 1);
            LocalDate to = bornTo != null ? bornTo : LocalDate.now().plusYears(100);
            Set<String> matchingIds = repository.findByBirthDateBetween(from, to).stream()
                    .map(Animal::getChipNumber)
                    .collect(Collectors.toSet());
            items = items.stream()
                    .filter(a -> matchingIds.contains(a.getChipNumber()))
                    .toList();
        }

        List<Animal> page = QueryParams.paginate(items, offset, limit);
        jsonSupport.write(resp, 200, page);
    }

    private void handleStats(HttpServletResponse resp) throws IOException {
        Map<Diet, Long> countByDiet = repository.countByDiet();
        Map<HealthStatus, Integer> countByHealth = new LinkedHashMap<>();
        repository.groupByHealthStatus().forEach((status, list) -> countByHealth.put(status, list.size()));
        DoubleSummaryStatistics foodStats = repository.getDailyFoodStatistics();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalAnimals", repository.size());
        result.put("countByDiet", countByDiet);
        result.put("countByHealth", countByHealth);
        result.put("totalDailyFoodKg", repository.calculateTotalDailyFoodKg());
        result.put("averageDailyFoodKg", foodStats.getAverage());
        jsonSupport.write(resp, 200, result);
    }
}