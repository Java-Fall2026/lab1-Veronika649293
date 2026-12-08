package ua.shelter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.exception.DuplicateIdentityException;
import ua.shelter.io.ShelterDataLoader;
import ua.shelter.model.Animal;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;
import ua.shelter.model.Keeper;
import ua.shelter.model.Species;
import ua.shelter.repository.GenericRepository;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Demonstration entry point for Laboratory Work #4:
 * GenericRepository, lambda IdentityExtractors, duplicate handling, and SLF4J logging.
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        log.info("Starting Animal Shelter application (Lab 4)");

        GenericRepository<Species> speciesRepo = new GenericRepository<>("Species", Species::speciesCode);
        GenericRepository<Keeper> keeperRepo = new GenericRepository<>("Keepers", Keeper::employeeBadge);
        GenericRepository<Animal> animalRepo = new GenericRepository<>("Animals", Animal::getChipNumber);

        System.out.println("=== 1. Наповнення репозиторію видів із CSV-файла (з дублікатом у файлі) ===");
        ShelterDataLoader loader = new ShelterDataLoader();
        List<Species> loadedSpecies = loader.loadSpecies(Path.of("data/species.csv"));
        int rejectedCount = 0;
        for (Species species : loadedSpecies) {
            if (!speciesRepo.addIfAbsent(species)) {
                rejectedCount++;
                System.out.println("  Відхилено дублікат із CSV: код=" + species.speciesCode()
                        + ", назва='" + species.commonName() + "'");
            }
        }
        System.out.println("Прочитано валідних рядків із CSV: " + loadedSpecies.size()
                + ", відхилено дублікатів: " + rejectedCount
                + ", унікальних видів у репозиторії: " + speciesRepo.size());

        System.out.println("\n=== 2. Робота з репозиторіями Keeper (record) та Animal (mutable class) ===");
        Keeper keeper1 = new Keeper("EMP-01", "Olena Kovalenko", LocalDate.of(2022, 5, 10));
        Keeper keeper2 = new Keeper("EMP-02", "Taras Melnyk", LocalDate.of(2023, 8, 1));
        keeperRepo.addAll(List.of(keeper1, keeper2));

        Species baseSpecies = speciesRepo.findAll().isEmpty()
                ? new Species("SPC-999", "Default Cat", Diet.CARNIVORE)
                : speciesRepo.findAll().get(0);

        Animal animal1 = new Animal("CHIP-1001", "Barsik", baseSpecies, LocalDate.now().minusYears(2), HealthStatus.HEALTHY);
        Animal animal2 = new Animal("CHIP-1002", "Rex", baseSpecies, LocalDate.now().minusYears(3), HealthStatus.UNDER_TREATMENT);
        animalRepo.add(animal1);
        animalRepo.add(animal2);

        System.out.println("Пошук наявної тварини CHIP-1001: " + animalRepo.findByIdentity("CHIP-1001").orElse(null));
        System.out.println("Пошук відсутньої тварини CHIP-9999: " + animalRepo.findByIdentity("CHIP-9999").isPresent());

        System.out.println("\n=== 3. Порівняння add() та addIfAbsent() при дублікатах ===");
        Animal duplicateAnimal = new Animal("CHIP-1001", "Another Name", baseSpecies, LocalDate.now().minusYears(1), HealthStatus.HEALTHY);

        boolean addedIfAbsent = animalRepo.addIfAbsent(duplicateAnimal);
        System.out.println("Результат addIfAbsent: " + addedIfAbsent + ", розмір репозиторію: " + animalRepo.size());

        try {
            animalRepo.add(duplicateAnimal);
        } catch (DuplicateIdentityException e) {
            System.out.println("Перехоплено виключення: " + e.getMessage());
        }

        System.out.println("\n=== 4. Видалення наявного та відсутнього елемента ===");
        System.out.println("Видалення наявного EMP-01: " + keeperRepo.removeByIdentity("EMP-01"));
        System.out.println("Видалення відсутнього EMP-99: " + keeperRepo.removeByIdentity("EMP-99"));
        System.out.println("Залишилось наглядачів: " + keeperRepo.size());

        System.out.println("\n=== 5. Демонстрація рівня ERROR (помилка читання директорії як файла) ===");
        loader.loadSpecies(Path.of("data"));

        log.info("Animal Shelter application (Lab 4) finished");
    }
}