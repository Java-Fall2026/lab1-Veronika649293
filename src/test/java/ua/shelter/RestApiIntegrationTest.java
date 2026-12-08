package ua.shelter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.shelter.io.JacksonConfig;
import ua.shelter.model.Animal;
import ua.shelter.model.CareSchedule;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;
import ua.shelter.model.Keeper;
import ua.shelter.model.Species;
import ua.shelter.repository.AnimalRepository;
import ua.shelter.repository.CareScheduleRepository;
import ua.shelter.web.ApiServer;
import ua.shelter.web.error.ApiError;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Laboratory Work #7: Embedded Jetty REST API integration tests")
class RestApiIntegrationTest {

    private final ObjectMapper mapper = JacksonConfig.createJsonMapper();
    private final HttpClient client = HttpClient.newHttpClient();

    private AnimalRepository animalRepo;
    private CareScheduleRepository scheduleRepo;
    private ApiServer server;
    private String baseUrl;

    private final Species dog = new Species("CAN-01", "Собака домашній", Diet.CARNIVORE);
    private final Species cat = new Species("FEL-01", "Кіт домашній", Diet.CARNIVORE);
    private final Keeper keeper = new Keeper("EMP-01", "Олена Коваленко", LocalDate.of(2020, 1, 15));

    @BeforeEach
    void setUp() throws Exception {
        animalRepo = new AnimalRepository();
        scheduleRepo = new CareScheduleRepository();

        Animal a1 = new Animal("CHIP-01", "Альфа", dog, LocalDate.of(2021, 3, 10), HealthStatus.HEALTHY);
        Animal a2 = new Animal("CHIP-02", "Бета", cat, LocalDate.of(2022, 6, 20), HealthStatus.QUARANTINE);
        Animal a3 = new Animal("CHIP-03", "Гамма", dog, LocalDate.of(2023, 9, 5), HealthStatus.HEALTHY);
        animalRepo.addAll(List.of(a1, a2, a3));

        scheduleRepo.add(new CareSchedule(a1, keeper, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 1), 2));
        scheduleRepo.add(new CareSchedule(a2, keeper, LocalDate.of(2025, 2, 1), LocalDate.of(2025, 7, 1), 4));

        server = new ApiServer(0, animalRepo, scheduleRepo);
        server.start();
        baseUrl = "http://localhost:" + server.port();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (server != null) {
            server.stop();
        }
    }

    @Test
    @DisplayName("GET collection should return 200, expected array size, and UTF-8 JSON Content-Type")
    void shouldGetCollectionWithUtf8JsonContentType() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals"))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, response.statusCode());

        String contentType = response.headers().firstValue("Content-Type").orElse("");
        assertTrue(contentType.contains("application/json"));
        assertTrue(contentType.toLowerCase().contains("charset=utf-8"));

        List<Animal> items = mapper.readValue(response.body(), new TypeReference<>() {});
        assertEquals(3, items.size());
    }

    @Test
    @DisplayName("GET by identity should return 200 when found and 404 ApiError when missing")
    void shouldGetByIdentityOrReturn404() throws Exception {
        HttpResponse<String> okResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP-01")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(200, okResp.statusCode());
        Animal found = mapper.readValue(okResp.body(), Animal.class);
        assertEquals("CHIP-01", found.getChipNumber());

        HttpResponse<String> missingResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP-999")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(404, missingResp.statusCode());
        ApiError error = mapper.readValue(missingResp.body(), ApiError.class);
        assertEquals(404, error.status());
        assertEquals("Not Found", error.error());
        assertTrue(error.violations().isEmpty());
    }

    @Test
    @DisplayName("POST valid entity should return 201 with Location header retrievable via GET")
    void shouldCreateEntityAndReturnLocation() throws Exception {
        Animal createdInput = new Animal("CHIP-10", "Бровко", dog, LocalDate.of(2022, 11, 1), HealthStatus.HEALTHY);
        String jsonBody = mapper.writeValueAsString(createdInput);

        HttpRequest postReq = HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> postResp = client.send(postReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(201, postResp.statusCode());

        String location = postResp.headers().firstValue("Location").orElseThrow();
        assertEquals("/api/animals/CHIP-10", location);

        HttpResponse<String> getResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + location)).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(200, getResp.statusCode());
        Animal fetched = mapper.readValue(getResp.body(), Animal.class);
        assertEquals(createdInput, fetched);
    }

    @Test
    @DisplayName("POST invalid schedule should return 400 with all violations including custom @ValidSchedulePeriod")
    void shouldReturn400WithAllViolationsIncludingCustomConstraint() throws Exception {
        int initialSize = scheduleRepo.size();
        String invalidScheduleJson = """
                {
                  "animal": {
                    "chipNumber": "CHIP-01",
                    "nickname": "Альфа",
                    "species": { "speciesCode": "CAN-01", "commonName": "Собака", "diet": "CARNIVORE" },
                    "birthDate": "2021-03-10",
                    "health": "HEALTHY"
                  },
                  "keeper": {
                    "employeeBadge": "EMP-01",
                    "fullName": "Олена Коваленко",
                    "hireDate": "2020-01-15"
                  },
                  "startDate": "2025-05-10",
                  "endDate": "2025-05-01",
                  "feedingsPerDay": 0
                }
                """;

        HttpRequest postReq = HttpRequest.newBuilder(URI.create(baseUrl + "/api/schedules"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(invalidScheduleJson, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = client.send(postReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(400, resp.statusCode());

        ApiError error = mapper.readValue(resp.body(), ApiError.class);
        assertEquals(400, error.status());
        assertTrue(error.violations().size() >= 2);
        assertTrue(error.violations().stream().anyMatch(v -> "<object>".equals(v.field())));
        assertEquals(initialSize, scheduleRepo.size());
    }

    @Test
    @DisplayName("POST duplicate entity should return 409 Conflict without changing repository size")
    void shouldReturn409OnDuplicatePost() throws Exception {
        int initialSize = animalRepo.size();
        Animal duplicate = new Animal("CHIP-01", "Дублікат", dog, LocalDate.of(2021, 3, 10), HealthStatus.HEALTHY);

        HttpRequest postReq = HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(duplicate), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = client.send(postReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(409, resp.statusCode());
        ApiError error = mapper.readValue(resp.body(), ApiError.class);
        assertEquals("Conflict", error.error());
        assertEquals(initialSize, animalRepo.size());
    }

    @Test
    @DisplayName("POST malformed JSON should return 400 Bad Request instead of 500")
    void shouldReturn400OnMalformedJson() throws Exception {
        HttpRequest postReq = HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{ \"chipNumber\": \"CHIP-99\", ", StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = client.send(postReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(400, resp.statusCode());
    }

    @Test
    @DisplayName("POST with text/plain Content-Type should return 415 Unsupported Media Type")
    void shouldReturn415OnUnsupportedContentType() throws Exception {
        HttpRequest postReq = HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals"))
                .header("Content-Type", "text/plain")
                .POST(HttpRequest.BodyPublishers.ofString("plain text payload", StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = client.send(postReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(415, resp.statusCode());
        ApiError error = mapper.readValue(resp.body(), ApiError.class);
        assertEquals("Unsupported Media Type", error.error());
    }

    @Test
    @DisplayName("PUT should update existing entity, return 404 for missing, and 400 for mismatched identity")
    void shouldHandlePutSuccessNotFoundAndIdMismatch() throws Exception {
        Animal updated = new Animal("CHIP-01", "Альфа Оновлена", dog, LocalDate.of(2021, 3, 10), HealthStatus.QUARANTINE);
        HttpResponse<String> okResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP-01"))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(updated), StandardCharsets.UTF_8))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(200, okResp.statusCode());

        HttpResponse<String> getResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP-01")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals("Альфа Оновлена", mapper.readValue(getResp.body(), Animal.class).getNickname());

        Animal missing = new Animal("CHIP-404", "Невідомий", dog, LocalDate.of(2021, 3, 10), HealthStatus.HEALTHY);
        HttpResponse<String> notFoundResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP-404"))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(missing), StandardCharsets.UTF_8))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(404, notFoundResp.statusCode());

        HttpResponse<String> mismatchResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP-01"))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(missing), StandardCharsets.UTF_8))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(400, mismatchResp.statusCode());
    }

    @Test
    @DisplayName("DELETE should return 204 and subsequent GET should return 404")
    void shouldDeleteEntityAndReturn404Afterwards() throws Exception {
        HttpResponse<Void> delResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP-02")).DELETE().build(),
                HttpResponse.BodyHandlers.discarding()
        );
        assertEquals(204, delResp.statusCode());

        HttpResponse<String> getResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP-02")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(404, getResp.statusCode());
    }

    @Test
    @DisplayName("Unsupported HTTP method should return 405 Method Not Allowed in ApiError format")
    void shouldReturn405OnUnsupportedMethod() throws Exception {
        HttpResponse<String> resp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals")).DELETE().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(405, resp.statusCode());
        ApiError error = mapper.readValue(resp.body(), ApiError.class);
        assertEquals(405, error.status());
        assertEquals("Method Not Allowed", error.error());
    }

    @Test
    @DisplayName("Sorting with ASC and DESC should produce reversed lists, and unknown sort should return 400")
    void shouldSortAscDescAndRejectUnknownSort() throws Exception {
        HttpResponse<String> ascResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals?sort=nickname&order=ASC")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        HttpResponse<String> descResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals?sort=nickname&order=DESC")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );

        assertEquals(200, ascResp.statusCode());
        assertEquals(200, descResp.statusCode());

        List<Animal> ascList = mapper.readValue(ascResp.body(), new TypeReference<>() {});
        List<Animal> descList = mapper.readValue(descResp.body(), new TypeReference<>() {});

        List<Animal> reversedDesc = new ArrayList<>(descList);
        Collections.reverse(reversedDesc);
        assertEquals(ascList, reversedDesc);

        HttpResponse<String> badSortResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals?sort=nonExistentField")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(400, badSortResp.statusCode());
    }

    @Test
    @DisplayName("Range filter and pagination should return expected subset")
    void shouldFilterByRangeAndPaginate() throws Exception {
        HttpResponse<String> resp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals?bornFrom=2022-01-01&bornTo=2023-12-31&limit=1&offset=1")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(200, resp.statusCode());

        List<Animal> subset = mapper.readValue(resp.body(), new TypeReference<>() {});
        assertEquals(1, subset.size());
        assertEquals("CHIP-03", subset.getFirst().getChipNumber());
    }

    @Test
    @DisplayName("Ukrainian Cyrillic text should round-trip through POST and GET unchanged")
    void shouldPreserveCyrillicTextOnPostAndGet() throws Exception {
        Animal cyrillicAnimal = new Animal(
                "CHIP-UA1",
                "Їжачок П'ятачок",
                new Species("ERI-01", "Їжак європейський", Diet.OMNIVORE),
                LocalDate.of(2023, 4, 12),
                HealthStatus.HEALTHY
        );

        HttpResponse<String> postResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals"))
                        .header("Content-Type", "application/json; charset=UTF-8")
                        .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(cyrillicAnimal), StandardCharsets.UTF_8))
                        .build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(201, postResp.statusCode());

        HttpResponse<String> getResp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP-UA1")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(200, getResp.statusCode());
        Animal loaded = mapper.readValue(getResp.body(), Animal.class);
        assertEquals("Їжачок П'ятачок", loaded.getNickname());
        assertEquals("Їжак європейський", loaded.getSpecies().commonName());
    }

    @Test
    @DisplayName("PathParser should preserve literal plus sign (+) in URI path segment instead of converting to space")
    void shouldPreserveLiteralPlusInPathIdentity() throws Exception {
        HttpResponse<String> resp = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals/CHIP+01")).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );
        assertEquals(404, resp.statusCode());
        ApiError error = mapper.readValue(resp.body(), ApiError.class);
        assertTrue(error.message().contains("CHIP+01"), "Expected literal + in message, got: " + error.message());
        assertFalse(error.message().contains("CHIP 01"));
    }

    @Test
    @DisplayName("Concurrent POST requests with same identity should yield exactly one 201 and rest 409")
    void shouldHandleConcurrentDuplicatePostsSafely() throws Exception {
        int threads = 8;
        int initialSize = animalRepo.size();
        Animal concurrentAnimal = new Animal("CHIP-RACE", "Швидкий", dog, LocalDate.of(2022, 8, 8), HealthStatus.HEALTHY);
        String payload = mapper.writeValueAsString(concurrentAnimal);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startLatch = new CountDownLatch(1);

        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            tasks.add(() -> {
                readyLatch.countDown();
                startLatch.await();
                HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/animals"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                        .build();
                return client.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
            });
        }

        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> task : tasks) {
            futures.add(pool.submit(task));
        }

        readyLatch.await();
        startLatch.countDown();

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : futures) {
            statuses.add(f.get());
        }
        pool.shutdown();

        long createdCount = statuses.stream().filter(s -> s == 201).count();
        long conflictCount = statuses.stream().filter(s -> s == 409).count();

        assertEquals(1, createdCount);
        assertEquals(threads - 1, conflictCount);
        assertEquals(initialSize + 1, animalRepo.size());
    }
}