package ua.shelter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.io.AppConfig;
import ua.shelter.io.DataLoader;
import ua.shelter.io.FileStorage;
import ua.shelter.io.LoadResult;
import ua.shelter.model.Animal;
import ua.shelter.model.CareSchedule;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;
import ua.shelter.model.Species;
import ua.shelter.repository.AnimalRepository;
import ua.shelter.repository.CareScheduleRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Demonstration entry point for Laboratory Work #6:
 * JSON/YAML serialization via Jackson, Jakarta Bean Validation, Properties configuration, and resilient loading.
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("Starting Animal Shelter application (Lab 6)");

        System.out.println("=== 1. Читання конфігурації з app.properties ===");
        AppConfig config = AppConfig.fromClasspath("app.properties");
        Path animalsPath = config.getRequiredPath("data.animals.file");
        Path schedulesPath = config.getRequiredPath("data.schedules.file");
        Path brokenPath = config.getRequiredPath("data.broken.file");
        Path exportedAnimalsPath = config.getRequiredPath("data.animals.exported");
        System.out.println("Шляхи завантажено з конфігурації успішно.");

        System.out.println("\n=== 2. Завантаження JSON та YAML файлів із валідацією ===");
        AnimalRepository animalRepo = new AnimalRepository();
        CareScheduleRepository scheduleRepo = new CareScheduleRepository();

        DataLoader<Animal> animalLoader = new DataLoader<>(Animal.class);
        DataLoader<CareSchedule> scheduleLoader = new DataLoader<>(CareSchedule.class);

        LoadResult animalsResult = animalLoader.loadInto(animalsPath, animalRepo);
        LoadResult schedulesResult = scheduleLoader.loadInto(schedulesPath, scheduleRepo);

        printLoadSummary("Тварини (JSON)", animalsResult);
        printLoadSummary("Розклади догляду (YAML)", schedulesResult);

        System.out.println("\n=== 3. Деталі відкинутих записів ===");
        System.out.println("Відкинуті записи з файлу тварин:");
        animalsResult.rejectedRecords().forEach(r -> System.out.println("  - " + r));
        System.out.println("Відкинуті записи з файлу розкладів:");
        schedulesResult.rejectedRecords().forEach(r -> System.out.println("  - " + r));

        System.out.println("\n=== 4. Спроба завантажити синтаксично битий файл ===");
        LoadResult brokenResult = animalLoader.loadInto(brokenPath, animalRepo);
        printLoadSummary("Битий файл", brokenResult);
        brokenResult.rejectedRecords().forEach(r -> System.out.println("  - " + r));

        System.out.println("\n=== 5. Зміна вмісту репозиторію та збереження у новий файл ===");
        Animal newAnimal = new Animal(
                "CHIP-2050",
                "Zefir",
                new Species("FEL-02", "Scottish Fold", Diet.CARNIVORE),
                LocalDate.of(2024, 3, 15),
                HealthStatus.HEALTHY
        );
        animalRepo.add(newAnimal);
        animalRepo.removeByIdentity("CHIP-1002");

        List<Animal> animalsBeforeSave = animalRepo.findAll().stream()
                .sorted(Comparator.comparing(Animal::getChipNumber))
                .toList();

        FileStorage<Animal> animalStorage = new FileStorage<>(Animal.class);
        try {
            animalStorage.save(exportedAnimalsPath, animalsBeforeSave);
            System.out.println("Збережено " + animalsBeforeSave.size() + " тварин у новий файл.");
        } catch (IOException e) {
            log.error("Failed to save updated animals list: {}", e.getMessage());
        }

        System.out.println("\n=== 6. Повторне завантаження збереженого файлу ===");
        AnimalRepository reloadedRepo = new AnimalRepository();
        LoadResult reloadResult = animalLoader.loadInto(exportedAnimalsPath, reloadedRepo);
        printLoadSummary("Повторно завантажений файл", reloadResult);

        List<Animal> animalsAfterLoad = reloadedRepo.findAll().stream()
                .sorted(Comparator.comparing(Animal::getChipNumber))
                .toList();

        System.out.println("Кількість записів збігається з оригінальним репозиторієм: " +
                (animalsBeforeSave.size() == animalsAfterLoad.size()));
        System.out.println("Вміст списків до збереження й після завантаження збігається: " +
                animalsBeforeSave.equals(animalsAfterLoad));

        log.info("Animal Shelter application (Lab 6) finished");
    }

    private static void printLoadSummary(String label, LoadResult result) {
        System.out.printf("%s -> прочитано: %d, додано: %d, відкинуто: %d%n",
                label, result.totalRead(), result.addedCount(), result.rejectedCount());
    }
}