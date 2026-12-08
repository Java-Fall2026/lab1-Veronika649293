package ua.shelter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.io.ShelterDataLoader;
import ua.shelter.model.Animal;
import ua.shelter.model.CareSchedule;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;
import ua.shelter.model.Keeper;
import ua.shelter.model.Species;
import ua.shelter.repository.AnimalRepository;
import ua.shelter.repository.CareScheduleRepository;
import ua.shelter.repository.SortOrder;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Demonstration entry point for Laboratory Work #5:
 * Domain repositories, Comparable, Comparator, Stream API, and SLF4J logging.
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("Starting Animal Shelter application (Lab 5)");

        System.out.println("=== 1. Наповнення двох доменних репозиторіїв ===");
        ShelterDataLoader loader = new ShelterDataLoader();
        List<Species> loadedSpecies = loader.loadSpecies(Path.of("data/species.csv"));

        Species catSpecies = loadedSpecies.stream()
                .filter(s -> s.diet() == Diet.CARNIVORE)
                .findFirst()
                .orElseGet(() -> new Species("FEL-01", "Domestic Cat", Diet.CARNIVORE));
        Species rabbitSpecies = loadedSpecies.stream()
                .filter(s -> s.diet() == Diet.HERBIVORE)
                .findFirst()
                .orElseGet(() -> new Species("LEP-01", "European Rabbit", Diet.HERBIVORE));
        Species raccoonSpecies = new Species("PRO-01", "Common Raccoon", Diet.OMNIVORE);

        AnimalRepository animalRepo = new AnimalRepository();
        Animal a1 = new Animal("CHIP-103", "Murka", catSpecies, LocalDate.of(2023, 4, 12), HealthStatus.HEALTHY);
        Animal a2 = new Animal("CHIP-101", "Barsik", catSpecies, LocalDate.of(2021, 9, 5), HealthStatus.UNDER_TREATMENT);
        Animal a3 = new Animal("CHIP-104", "Snowball", rabbitSpecies, LocalDate.of(2024, 1, 20), HealthStatus.HEALTHY);
        Animal a4 = new Animal("CHIP-102", "Bandit", raccoonSpecies, LocalDate.of(2022, 7, 15), HealthStatus.QUARANTINE);
        animalRepo.addAll(List.of(a1, a2, a3, a4));

        Keeper k1 = new Keeper("EMP-01", "Olena Kovalenko", LocalDate.of(2021, 3, 1));
        Keeper k2 = new Keeper("EMP-02", "Taras Melnyk", LocalDate.of(2022, 6, 15));

        CareScheduleRepository scheduleRepo = new CareScheduleRepository();
        CareSchedule s1 = new CareSchedule(a1, k1, LocalDate.of(2025, 1, 10), LocalDate.of(2025, 6, 30), 2);
        CareSchedule s2 = new CareSchedule(a2, k1, LocalDate.of(2025, 2, 1), null, 4);
        CareSchedule s3 = new CareSchedule(a3, k2, LocalDate.of(2025, 3, 15), LocalDate.of(2025, 5, 1), 3);
        CareSchedule s4 = new CareSchedule(a4, k2, LocalDate.of(2025, 1, 20), null, 2);
        scheduleRepo.addAll(List.of(s1, s2, s3, s4));

        System.out.println("Тварин у репозиторії: " + animalRepo.size() + ", розкладів догляду: " + scheduleRepo.size());

        System.out.println("\n=== 2. Природний порядок (Comparable) та доменні компаратори ===");
        List<Animal> naturalSorted = new ArrayList<>(animalRepo.findAll());
        Collections.sort(naturalSorted);
        System.out.println("Природний порядок Animal (за chipNumber): " +
                naturalSorted.stream().map(Animal::getChipNumber).toList());

        System.out.println("Багаторівневе сортування Animal (норма корму ASC -> кличка DESC): " +
                animalRepo.sortByDailyFoodAscThenNicknameDesc().stream()
                        .map(a -> a.getNickname() + " (" + a.getSpecies().diet().getBaseFoodKgPerDay() + " кг)")
                        .toList());

        System.out.println("Багаторівневе сортування CareSchedule (endDate ASC nullsLast -> годувань DESC): " +
                scheduleRepo.sortByEndDateNullsLastThenFeedingsDesc().stream()
                        .map(s -> s.getScheduleKey() + " [end=" + s.getEndDate() + ", feedings=" + s.getFeedingsPerDay() + "]")
                        .toList());

        System.out.println("\n=== 3. Сортування за ключем репозиторію (SortOrder.ASC та SortOrder.DESC) ===");
        System.out.println("ASC:  " + animalRepo.findAllSortedByIdentity(SortOrder.ASC).stream().map(Animal::getChipNumber).toList());
        System.out.println("DESC: " + animalRepo.findAllSortedByIdentity(SortOrder.DESC).stream().map(Animal::getChipNumber).toList());

        System.out.println("\n=== 4. TreeSet із компаратором, не узгодженим з equals ===");
        Comparator<Animal> byHealthOnly = Comparator.comparing(Animal::getHealth);
        Set<Animal> uniqueByHealth = new TreeSet<>(byHealthOnly);
        uniqueByHealth.add(a1); // HEALTHY
        uniqueByHealth.add(a3); // інша тварина, але теж HEALTHY -> TreeSet вважає дублікатом
        System.out.println("Додано 2 різні тварини зі статусом HEALTHY, розмір TreeSet: " + uniqueByHealth.size());

        System.out.println("\n=== 5. Пошук через Stream API ===");
        System.out.println("Пошук за частиною клички 'ar': " +
                animalRepo.findByNicknameContaining("ar").stream().map(Animal::getNickname).toList());
        System.out.println("Пошук за датою народження (2022-01-01 .. 2023-12-31): " +
                animalRepo.findByBirthDateBetween(LocalDate.of(2022, 1, 1), LocalDate.of(2023, 12, 31))
                        .stream().map(Animal::getNickname).toList());
        System.out.println("Пошук за двома умовами (HEALTHY + CARNIVORE): " +
                animalRepo.findByHealthAndDiet(HealthStatus.HEALTHY, Diet.CARNIVORE)
                        .stream().map(Animal::getNickname).toList());
        System.out.println("Унікальні назви видів (limit 2): " + animalRepo.findDistinctSpeciesNamesLimited(2));
        System.out.println("Активні розклади на 2025-04-01 з >= 3 годуваннями: " +
                scheduleRepo.findActiveSchedulesWithMinFeedings(LocalDate.of(2025, 4, 1), 3).size());

        System.out.println("\n=== 6. Робота з Optional без isPresent() + get() ===");
        String missingResult = animalRepo.findFirstBySpeciesCode("UNKNOWN-99")
                .map(Animal::getNickname)
                .orElse("Тварину за вказаним кодом виду не знайдено");
        System.out.println("Результат відсутнього пошуку: " + missingResult);

        scheduleRepo.findFirstOpenEndedSchedule()
                .ifPresentOrElse(
                        s -> System.out.println("Перший безстроковий розклад: " + s.getScheduleKey()),
                        () -> System.out.println("Безстрокових розкладів немає")
                );

        System.out.println("\n=== 7. Групування та агрегація ===");
        System.out.println("Групування тварин за статусом здоров'я: " + animalRepo.groupByHealthStatus().keySet());
        System.out.println("Кількість тварин за типом раціону: " + animalRepo.countByDiet());
        System.out.println("Середня кількість годувань на день по наглядачах: " + scheduleRepo.averageFeedingsByKeeperBadge());
        System.out.println("Загальна добова потреба в кормі (reduce): " + animalRepo.calculateTotalDailyFoodKg() + " кг");
        System.out.println("Сумарна кількість годувань на день (sum): " + scheduleRepo.sumTotalDailyFeedings());

        System.out.println("\n=== 8. Демонстрація одноразовості Stream ===");
        Stream<Animal> animalStream = animalRepo.stream();
        long firstPassCount = animalStream.count();
        System.out.println("Перший прохід стріму успішний, елементів: " + firstPassCount);
        try {
            long secondPassCount = animalStream.count();
            System.out.println("Другий прохід: " + secondPassCount);
        } catch (IllegalStateException e) {
            log.warn("Attempted to reuse an already consumed stream: {}", e.getMessage());
            System.out.println("Перехоплено очікуване виключення при повторному використанні стріму: " + e.getClass().getSimpleName());
        }

        System.out.println("\n=== 9. Демонстрація рівня ERROR ===");
        loader.loadSpecies(Path.of("data"));

        log.info("Animal Shelter application (Lab 5) finished");
    }
}