package ua.shelter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.io.ShelterDataLoader;
import ua.shelter.model.Animal;
import ua.shelter.model.CareSchedule;
import ua.shelter.model.HealthStatus;
import ua.shelter.model.Keeper;
import ua.shelter.model.Species;
import ua.shelter.util.ShelterUtils;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Demonstration entry point for Laboratory Work #3:
 * file loading, custom and standard exception handling, and SLF4J logging.
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("Starting Animal Shelter application (Lab 3)");
        ShelterDataLoader loader = new ShelterDataLoader();

        System.out.println("=== 1. Читання CSV-файлів з коректними та пошкодженими рядками ===");
        List<Species> speciesList = loader.loadSpecies(Path.of("data/species.csv"));
        List<Keeper> keepersList = loader.loadKeepers(Path.of("data/keepers.csv"));

        System.out.println("Успішно завантажено видів тварин: " + speciesList.size());
        speciesList.forEach(s -> System.out.println("  - " + s));

        System.out.println("Успішно завантажено наглядачів: " + keepersList.size());
        keepersList.forEach(k -> System.out.println("  - " + k));

        System.out.println("\n=== 2. Спроба прочитати відсутній файл (WARN) ===");
        List<Species> missingResult = loader.loadSpecies(Path.of("data/non_existent_file.csv"));
        System.out.println("Програма продовжила роботу після відсутнього файлу. Отримано записів: " + missingResult.size());

        System.out.println("\n=== 3. Спроба прочитати директорію замість файлу (ERROR зі стектрейсом) ===");
        List<Species> unreadableResult = loader.loadSpecies(Path.of("data"));
        System.out.println("Програма продовжила роботу після помилки читання. Отримано записів: " + unreadableResult.size());

        System.out.println("\n=== 4. Створення об'єктів та обробка помилки в сеттері (WARN) ===");
        if (!speciesList.isEmpty() && !keepersList.isEmpty()) {
            Animal animal = new Animal(
                    "CHIP-9001",
                    "Barsik",
                    speciesList.get(0),
                    LocalDate.now().minusYears(2),
                    HealthStatus.HEALTHY
            );

            CareSchedule schedule = new CareSchedule(
                    animal,
                    keepersList.get(0),
                    LocalDate.now().minusDays(10),
                    null,
                    3
            );

            System.out.println("Створено тварину: " + animal);
            System.out.println("Тривалість догляду (днів): " + ShelterUtils.careDays(schedule));

            try {
                System.out.println("Спроба передати null у сеттер здоров'я тварини...");
                animal.setHealth(null);
            } catch (IllegalArgumentException e) {
                log.warn("Domain validation rejected invalid health value: {}", e.getMessage());
                System.out.println("Перехоплено помилку домену: " + e.getMessage());
            }
        }

        log.info("Animal Shelter application finished successfully");
    }
}