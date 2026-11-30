package ua.shelter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.shelter.exception.InvalidDataException;
import ua.shelter.io.ShelterDataLoader;
import ua.shelter.model.Animal;
import ua.shelter.model.CareSchedule;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;
import ua.shelter.model.Keeper;
import ua.shelter.model.Species;
import ua.shelter.util.ShelterUtils;

import java.io.IOException;
import java.io.StringReader;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Laboratory Work #3: Domain, CSV Parsing, Exceptions, and Calculations")
class ShelterLab3Test {

    private final ShelterDataLoader loader = new ShelterDataLoader();

    @Test
    @DisplayName("Should create valid Species, Keeper, Animal, and CareSchedule objects")
    void shouldCreateValidDomainObjects() {
        Species species = new Species("FEL-01", "Domestic Cat", Diet.CARNIVORE);
        Keeper keeper = new Keeper("KPR-10", "Olena Kovalenko", LocalDate.of(2023, 5, 10));
        Animal animal = new Animal("CHIP-100", "Murchyk", species, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY);
        CareSchedule schedule = new CareSchedule(animal, keeper, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 11), 2);

        assertEquals("FEL-01", species.speciesCode());
        assertEquals("KPR-10", keeper.employeeBadge());
        assertEquals(HealthStatus.HEALTHY, animal.getHealth());
        assertEquals(2, schedule.getFeedingsPerDay());
    }

    @Test
    @DisplayName("Should throw InvalidDataException when Species CSV row has wrong column count")
    void shouldThrowInvalidDataExceptionOnMalformedColumns() {
        InvalidDataException ex = assertThrows(
                InvalidDataException.class,
                () -> loader.parseSpeciesLine("FEL-01,Only Two Columns", 4)
        );
        assertTrue(ex.getMessage().contains("Line 4"));
    }

    @Test
    @DisplayName("Should throw InvalidDataException when Species CSV row contains unknown Diet enum")
    void shouldThrowInvalidDataExceptionOnInvalidEnum() {
        InvalidDataException ex = assertThrows(
                InvalidDataException.class,
                () -> loader.parseSpeciesLine("FEL-02,Cat,UNKNOWN_DIET", 5)
        );
        assertTrue(ex.getMessage().contains("Line 5"));
        assertNotNull(ex.getCause());
    }

    @Test
    @DisplayName("Should throw InvalidDataException when Keeper CSV row contains invalid date")
    void shouldThrowInvalidDataExceptionOnInvalidDate() {
        InvalidDataException ex = assertThrows(
                InvalidDataException.class,
                () -> loader.parseKeeperLine("KPR-99,Ivan Petrenko,2024-99-99", 3)
        );
        assertTrue(ex.getMessage().contains("Line 3"));
        assertNotNull(ex.getCause());
    }

    @Test
    @DisplayName("Should skip invalid CSV rows and continue loading valid records from Reader")
    void shouldSkipInvalidRowsAndLoadValidOnes() throws IOException {
        String csvContent = """
                speciesCode,commonName,diet
                FEL-01,Cat,CARNIVORE
                BAD-ROW,MissingFields
                ,EmptyCode,OMNIVORE
                LEP-01,Rabbit,HERBIVORE
                """;

        List<Species> loaded = loader.loadSpecies(new StringReader(csvContent));
        assertEquals(2, loaded.size());
        assertEquals("FEL-01", loaded.get(0).speciesCode());
        assertEquals("LEP-01", loaded.get(1).speciesCode());
    }

    @Test
    @DisplayName("Should calculate careDays accurately for closed and ongoing schedules")
    void shouldCalculateCareDaysCorrectly() {
        Species species = new Species("CAN-01", "Dog", Diet.OMNIVORE);
        Keeper keeper = new Keeper("KPR-01", "Taras", LocalDate.of(2022, 1, 1));
        Animal animal = new Animal("CHIP-01", "Rex", species, LocalDate.of(2021, 5, 5), HealthStatus.HEALTHY);

        CareSchedule closed = new CareSchedule(animal, keeper, LocalDate.of(2025, 2, 1), LocalDate.of(2025, 2, 15), 2);
        CareSchedule ongoing = new CareSchedule(animal, keeper, LocalDate.of(2025, 2, 1), null, 2);

        assertEquals(14, ShelterUtils.careDays(closed));
        assertEquals(-1, ShelterUtils.careDays(ongoing));
    }

    @Test
    @DisplayName("Should normalize codes and names properly through ShelterUtils")
    void shouldNormalizeCodeAndName() {
        assertEquals("FEL-09", ShelterUtils.checkAndNormalizeCode("  fel-09  ", "Species code"));
        assertEquals("Red Fox", ShelterUtils.checkAndNormalizeName("  Red   Fox ", "Common name"));
    }
}