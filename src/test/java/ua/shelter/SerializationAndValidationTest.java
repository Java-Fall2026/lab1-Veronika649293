package ua.shelter;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ua.shelter.io.AppConfig;
import ua.shelter.io.DataLoader;
import ua.shelter.io.FileStorage;
import ua.shelter.io.LoadResult;
import ua.shelter.io.RejectedRecord;
import ua.shelter.model.Animal;
import ua.shelter.model.CareSchedule;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;
import ua.shelter.model.Keeper;
import ua.shelter.model.Species;
import ua.shelter.repository.AnimalRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Laboratory Work #6: JSON/YAML FileStorage, Jakarta Validation, and Resilient DataLoader tests")
class SerializationAndValidationTest {

    private final Validator validator = DataLoader.createDefaultValidator();
    private final Species cat = new Species("FEL-01", "Domestic Cat", Diet.CARNIVORE);
    private final Keeper keeper = new Keeper("EMP-01", "Olena Kovalenko", LocalDate.of(2020, 1, 1));

    @Test
    @DisplayName("JSON save and load should restore an equal list of entities")
    void shouldSaveAndLoadJsonCorrectly(@TempDir Path tempDir) throws IOException {
        FileStorage<Animal> storage = new FileStorage<>(Animal.class);
        Path jsonFile = tempDir.resolve("animals.json");
        List<Animal> original = List.of(
                new Animal("CHIP-01", "Barsik", cat, LocalDate.of(2022, 5, 10), HealthStatus.HEALTHY),
                new Animal("CHIP-02", "Murka", cat, LocalDate.of(2023, 8, 20), HealthStatus.QUARANTINE)
        );

        storage.save(jsonFile, original);
        List<Animal> loaded = storage.load(jsonFile);

        assertEquals(original, loaded);
    }

    @Test
    @DisplayName("YAML save and load should restore an equal list of entities")
    void shouldSaveAndLoadYamlCorrectly(@TempDir Path tempDir) throws IOException {
        FileStorage<CareSchedule> storage = new FileStorage<>(CareSchedule.class);
        Path yamlFile = tempDir.resolve("schedules.yaml");
        Animal animal = new Animal("CHIP-01", "Barsik", cat, LocalDate.of(2022, 5, 10), HealthStatus.HEALTHY);
        List<CareSchedule> original = List.of(
                new CareSchedule(animal, keeper, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 1), 2),
                new CareSchedule(animal, keeper, LocalDate.of(2025, 7, 1), null, 3)
        );

        storage.save(yamlFile, original);
        List<CareSchedule> loaded = storage.load(yamlFile);

        assertEquals(original, loaded);
    }

    @Test
    @DisplayName("Saved JSON/YAML file should serialize LocalDate as ISO-8601 string")
    void shouldSerializeDatesAsIsoStrings(@TempDir Path tempDir) throws IOException {
        FileStorage<Animal> storage = new FileStorage<>(Animal.class);
        Path jsonFile = tempDir.resolve("dates.json");
        Animal animal = new Animal("CHIP-01", "Barsik", cat, LocalDate.of(2026, 11, 2), HealthStatus.HEALTHY);

        storage.save(jsonFile, List.of(animal));
        String content = Files.readString(jsonFile);

        assertTrue(content.contains("\"2026-11-02\""), "Expected ISO-8601 date string in file content");
    }

    @Test
    @DisplayName("Unknown file extension should throw IllegalArgumentException")
    void shouldThrowExceptionForUnknownFileExtension(@TempDir Path tempDir) {
        FileStorage<Animal> storage = new FileStorage<>(Animal.class);
        Path xmlFile = tempDir.resolve("animals.xml");

        assertThrows(IllegalArgumentException.class, () -> storage.load(xmlFile));
    }

    @ParameterizedTest(name = "{0} -> expected violation on field ''{1}''")
    @MethodSource("invalidAnimalsProvider")
    @DisplayName("Standard Jakarta Validation annotations should catch invalid fields")
    void shouldCatchStandardAnnotationViolations(String caseName, String expectedField, Animal invalidAnimal) {
        Set<ConstraintViolation<Animal>> violations = validator.validate(invalidAnimal);

        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals(expectedField)),
                "Expected violation on field '" + expectedField + "', got: " + violations);
    }

    static Stream<Arguments> invalidAnimalsProvider() {
        Species validSpecies = new Species("FEL-01", "Domestic Cat", Diet.CARNIVORE);
        return Stream.of(
                Arguments.of("@NotBlank/@Pattern on chipNumber", "chipNumber",
                        new Animal("", "Barsik", validSpecies, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY)),
                Arguments.of("@Size on nickname", "nickname",
                        new Animal("CHIP-01", "A", validSpecies, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY)),
                Arguments.of("@NotNull on species", "species",
                        new Animal("CHIP-01", "Barsik", null, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY)),
                Arguments.of("@Past on birthDate", "birthDate",
                        new Animal("CHIP-01", "Barsik", validSpecies, LocalDate.now().plusYears(2), HealthStatus.HEALTHY)),
                Arguments.of("@NotNull on health", "health",
                        new Animal("CHIP-01", "Barsik", validSpecies, LocalDate.of(2022, 1, 1), null))
        );
    }

    @Test
    @DisplayName("Custom @ValidSchedulePeriod annotation should bind violation to endDate field")
    void shouldValidateCustomCrossFieldAnnotation() {
        Animal animal = new Animal("CHIP-01", "Barsik", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY);

        CareSchedule valid = new CareSchedule(animal, keeper, LocalDate.of(2025, 5, 1), LocalDate.of(2025, 6, 1), 2);
        CareSchedule invalid = new CareSchedule(animal, keeper, LocalDate.of(2025, 5, 10), LocalDate.of(2025, 5, 1), 2);

        assertTrue(validator.validate(valid).isEmpty());

        Set<ConstraintViolation<CareSchedule>> violations = validator.validate(invalid);
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals("endDate")),
                "Expected violation bound to 'endDate', got: " + violations);
    }

    @Test
    @DisplayName("DataLoader should load only valid entities and record structured RejectedRecord entries")
    void shouldRejectInvalidItemsAndLoadValidOnes(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("mixed.json");
        Files.writeString(file, """
                [
                  { "chipNumber": "CHIP-01", "nickname": "Barsik", "species": { "speciesCode": "FEL-01", "commonName": "Cat", "diet": "CARNIVORE" }, "birthDate": "2022-01-01", "health": "HEALTHY" },
                  { "chipNumber": "CHIP-02", "nickname": "X", "species": { "speciesCode": "FEL-01", "commonName": "Cat", "diet": "CARNIVORE" }, "birthDate": "2022-01-01", "health": "HEALTHY" }
                ]
                """);

        AnimalRepository repo = new AnimalRepository();
        DataLoader<Animal> loader = new DataLoader<>(Animal.class);
        LoadResult result = loader.loadInto(file, repo);

        assertEquals(2, result.totalRead());
        assertEquals(1, result.addedCount());
        assertEquals(1, result.rejectedCount());
        assertEquals(1, repo.size());

        RejectedRecord rejected = result.rejectedRecords().getFirst();
        assertEquals(2, rejected.recordNumber());
        assertEquals("nickname", rejected.field());
    }

    @Test
    @DisplayName("DataLoader should place duplicate identity records into rejected list without throwing")
    void shouldRejectDuplicateIdentityGracefully(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("duplicates.json");
        Files.writeString(file, """
                [
                  { "chipNumber": "CHIP-01", "nickname": "Barsik", "species": { "speciesCode": "FEL-01", "commonName": "Cat", "diet": "CARNIVORE" }, "birthDate": "2022-01-01", "health": "HEALTHY" },
                  { "chipNumber": "CHIP-01", "nickname": "Barsik2", "species": { "speciesCode": "FEL-01", "commonName": "Cat", "diet": "CARNIVORE" }, "birthDate": "2022-01-01", "health": "HEALTHY" }
                ]
                """);

        AnimalRepository repo = new AnimalRepository();
        DataLoader<Animal> loader = new DataLoader<>(Animal.class);
        LoadResult result = loader.loadInto(file, repo);

        assertEquals(2, result.totalRead());
        assertEquals(1, result.addedCount());
        assertEquals(1, result.rejectedCount());

        RejectedRecord rejected = result.rejectedRecords().getFirst();
        assertEquals(2, rejected.recordNumber());
        assertEquals("identity", rejected.field());
        assertTrue(rejected.message().contains("CHIP-01"));
    }

    @Test
    @DisplayName("Syntactically broken and non-existent files should not crash DataLoader")
    void shouldHandleBrokenAndMissingFilesGracefully(@TempDir Path tempDir) throws IOException {
        Path brokenFile = tempDir.resolve("broken.json");
        Files.writeString(brokenFile, "{ broken json [");
        Path missingFile = tempDir.resolve("does-not-exist.yaml");

        AnimalRepository repo = new AnimalRepository();
        DataLoader<Animal> loader = new DataLoader<>(Animal.class);

        LoadResult brokenResult = loader.loadInto(brokenFile, repo);
        LoadResult missingResult = loader.loadInto(missingFile, repo);

        assertEquals(0, brokenResult.addedCount());
        assertEquals(1, brokenResult.rejectedCount());
        assertEquals(0, brokenResult.rejectedRecords().getFirst().recordNumber());
        assertEquals(0, missingResult.addedCount());
        assertEquals(1, missingResult.rejectedCount());
    }

    @Test
    @DisplayName("Missing key in AppConfig should throw exception containing the key name")
    void shouldThrowExceptionWithKeyNameWhenPropertyMissing() {
        AppConfig config = new AppConfig(new Properties());
        String missingKey = "data.nonexistent.path";

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> config.getRequiredPath(missingKey));
        assertTrue(ex.getMessage().contains(missingKey));
    }
}