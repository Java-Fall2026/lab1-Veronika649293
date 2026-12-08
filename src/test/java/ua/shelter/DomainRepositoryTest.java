package ua.shelter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.shelter.model.Animal;
import ua.shelter.model.CareSchedule;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;
import ua.shelter.model.Keeper;
import ua.shelter.model.Species;
import ua.shelter.repository.AnimalRepository;
import ua.shelter.repository.CareScheduleRepository;
import ua.shelter.repository.SortOrder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Laboratory Work #5: Comparable, Comparator, Domain Repositories, and Stream API tests")
class DomainRepositoryTest {

    private final Species cat = new Species("FEL-01", "Domestic Cat", Diet.CARNIVORE);       // 2.5 kg
    private final Species raccoon = new Species("PRO-01", "Common Raccoon", Diet.OMNIVORE); // 1.8 kg
    private final Species rabbit = new Species("LEP-01", "European Rabbit", Diet.HERBIVORE); // 4.0 kg

    @Test
    @DisplayName("Natural order (Comparable) with Collections.sort should order Animals by chipNumber")
    void shouldSortAnimalsByNaturalOrder() {
        Animal a3 = new Animal("CHIP-300", "Charlie", cat, LocalDate.of(2023, 1, 1), HealthStatus.HEALTHY);
        Animal a1 = new Animal("CHIP-100", "Alpha", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY);
        Animal a2 = new Animal("CHIP-200", "Bravo", cat, LocalDate.of(2021, 1, 1), HealthStatus.HEALTHY);

        List<Animal> list = new ArrayList<>(List.of(a3, a1, a2));
        Collections.sort(list);

        assertEquals(List.of(a1, a2, a3), list);
    }

    @Test
    @DisplayName("Multi-level comparator should sort by primary key and break ties with reversed secondary key")
    void shouldSortWithMultiLevelComparator() {
        AnimalRepository repo = new AnimalRepository();
        Animal alphaCat = new Animal("CHIP-01", "Alpha", cat, LocalDate.of(2022, 5, 1), HealthStatus.HEALTHY);
        Animal zoeCat = new Animal("CHIP-02", "Zoe", cat, LocalDate.of(2022, 5, 1), HealthStatus.HEALTHY);
        Animal rabbitAnimal = new Animal("CHIP-03", "Bunny", rabbit, LocalDate.of(2023, 5, 1), HealthStatus.HEALTHY);
        repo.addAll(List.of(alphaCat, zoeCat, rabbitAnimal));

        // Primary: daily food ASC (2.5 before 4.0); Secondary: nickname DESC ("Zoe" before "Alpha")
        List<Animal> sorted = repo.sortByDailyFoodAscThenNicknameDesc();

        assertEquals(List.of(zoeCat, alphaCat, rabbitAnimal), sorted);
    }

    @Test
    @DisplayName("Multi-level CareSchedule comparator with nullsLast should place open-ended schedules at the end")
    void shouldSortSchedulesWithNullsLast() {
        Animal animal = new Animal("CHIP-01", "Barsik", cat, LocalDate.of(2020, 1, 1), HealthStatus.HEALTHY);
        Keeper keeper = new Keeper("EMP-01", "Olena Kovalenko", LocalDate.of(2020, 1, 1));

        CareSchedule openEnded = new CareSchedule(animal, keeper, LocalDate.of(2025, 1, 1), null, 4);
        CareSchedule earlyEnd = new CareSchedule(animal, keeper, LocalDate.of(2025, 2, 1), LocalDate.of(2025, 3, 1), 2);
        CareSchedule lateEnd = new CareSchedule(animal, keeper, LocalDate.of(2025, 4, 1), LocalDate.of(2025, 5, 1), 3);

        CareScheduleRepository repo = new CareScheduleRepository();
        repo.addAll(List.of(openEnded, lateEnd, earlyEnd));

        List<CareSchedule> sorted = repo.sortByEndDateNullsLastThenFeedingsDesc();

        assertEquals(List.of(earlyEnd, lateEnd, openEnded), sorted);
    }

    @Test
    @DisplayName("findAllSortedByIdentity in ASC and DESC should produce mutually reversed lists")
    void shouldSortByIdentityAscAndDesc() {
        AnimalRepository repo = new AnimalRepository();
        Animal a1 = new Animal("CHIP-01", "One", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY);
        Animal a2 = new Animal("CHIP-02", "Two", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY);
        Animal a3 = new Animal("CHIP-03", "Three", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY);
        repo.addAll(List.of(a2, a3, a1));

        List<Animal> asc = repo.findAllSortedByIdentity(SortOrder.ASC);
        List<Animal> desc = repo.findAllSortedByIdentity(SortOrder.DESC);

        assertEquals(List.of(a1, a2, a3), asc);
        assertEquals(asc.reversed(), desc);
    }

    @Test
    @DisplayName("Fractional values differing by less than 1.0 should be ordered accurately without integer truncation")
    void shouldCompareFractionalDailyFoodAccurately() {
        AnimalRepository repo = new AnimalRepository();
        Animal omnivore = new Animal("CHIP-01", "Raccoon", raccoon, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY); // 1.8 kg
        Animal carnivore = new Animal("CHIP-02", "Cat", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY);       // 2.5 kg
        repo.addAll(List.of(carnivore, omnivore));

        // Difference is 2.5 - 1.8 = 0.7 (< 1.0)
        List<Animal> sorted = repo.sortByDailyFoodAscThenNicknameDesc();

        assertEquals(List.of(omnivore, carnivore), sorted);
    }

    @Test
    @DisplayName("TreeSet with comparator inconsistent with equals should treat equal-by-comparator items as duplicates")
    void shouldDeduplicateInTreeSetBasedOnComparator() {
        Animal firstHealthy = new Animal("CHIP-01", "Barsik", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY);
        Animal secondHealthy = new Animal("CHIP-02", "Murka", cat, LocalDate.of(2023, 1, 1), HealthStatus.HEALTHY);
        assertNotEquals(firstHealthy, secondHealthy);

        Set<Animal> treeSet = new TreeSet<>(Comparator.comparing(Animal::getHealth));
        treeSet.add(firstHealthy);
        boolean addedSecond = treeSet.add(secondHealthy);

        assertFalse(addedSecond);
        assertEquals(1, treeSet.size());
    }

    @Test
    @DisplayName("Stream search methods should strictly respect range boundaries and compound predicates")
    void shouldFilterByRangeAndCompoundConditionsAccurately() {
        AnimalRepository repo = new AnimalRepository();
        Animal outOfRangeEarly = new Animal("CHIP-01", "Old", cat, LocalDate.of(2020, 12, 31), HealthStatus.HEALTHY);
        Animal inRangeMatchBoth = new Animal("CHIP-02", "Target", cat, LocalDate.of(2022, 6, 15), HealthStatus.HEALTHY);
        Animal inRangeWrongHealth = new Animal("CHIP-03", "SickCat", cat, LocalDate.of(2022, 8, 1), HealthStatus.QUARANTINE);
        Animal inRangeWrongDiet = new Animal("CHIP-04", "HealthyBunny", rabbit, LocalDate.of(2023, 1, 1), HealthStatus.HEALTHY);
        repo.addAll(List.of(outOfRangeEarly, inRangeMatchBoth, inRangeWrongHealth, inRangeWrongDiet));

        List<Animal> byDateRange = repo.findByBirthDateBetween(LocalDate.of(2021, 1, 1), LocalDate.of(2023, 1, 1));
        assertEquals(List.of(inRangeMatchBoth, inRangeWrongHealth, inRangeWrongDiet), byDateRange);

        List<Animal> byTwoConditions = repo.findByHealthAndDiet(HealthStatus.HEALTHY, Diet.CARNIVORE);
        assertEquals(List.of(outOfRangeEarly, inRangeMatchBoth), byTwoConditions);
    }

    @Test
    @DisplayName("Single-element Stream search should return Optional.empty() when no match exists")
    void shouldReturnEmptyOptionalWhenSingleSearchHasNoMatches() {
        AnimalRepository repo = new AnimalRepository();
        repo.add(new Animal("CHIP-01", "Barsik", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY));

        Optional<Animal> result = repo.findFirstBySpeciesCode("NON-EXISTENT");

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("groupingBy should return expected group count and group sizes")
    void shouldGroupEntitiesCorrectly() {
        AnimalRepository repo = new AnimalRepository();
        repo.add(new Animal("CHIP-01", "Barsik", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY));
        repo.add(new Animal("CHIP-02", "Murka", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY));
        repo.add(new Animal("CHIP-03", "Bunny", rabbit, LocalDate.of(2022, 1, 1), HealthStatus.QUARANTINE));

        Map<HealthStatus, List<Animal>> grouped = repo.groupByHealthStatus();

        assertEquals(2, grouped.size());
        assertEquals(2, grouped.get(HealthStatus.HEALTHY).size());
        assertEquals(1, grouped.get(HealthStatus.QUARANTINE).size());
    }

    @Test
    @DisplayName("Aggregation on an empty repository should not fail and should return meaningful zero values")
    void shouldHandleAggregationOnEmptyRepositoryGracefully() {
        AnimalRepository emptyAnimals = new AnimalRepository();
        CareScheduleRepository emptySchedules = new CareScheduleRepository();

        assertEquals(0.0, emptyAnimals.calculateTotalDailyFoodKg(), 0.0001);
        assertEquals(0L, emptyAnimals.getDailyFoodStatistics().getCount());
        assertEquals(0, emptySchedules.sumTotalDailyFeedings());
    }

    @Test
    @DisplayName("Reusing an already consumed Stream from repository should throw IllegalStateException")
    void shouldThrowIllegalStateExceptionWhenReusingConsumedStream() {
        AnimalRepository repo = new AnimalRepository();
        repo.add(new Animal("CHIP-01", "Barsik", cat, LocalDate.of(2022, 1, 1), HealthStatus.HEALTHY));

        Stream<Animal> stream = repo.stream();
        assertEquals(1L, stream.count());

        assertThrows(IllegalStateException.class, stream::toList);
    }
}