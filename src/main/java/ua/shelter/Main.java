package ua.shelter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.io.AppConfig;
import ua.shelter.io.DataLoader;
import ua.shelter.io.FileStorage;
import ua.shelter.io.LoadResult;
import ua.shelter.model.Animal;
import ua.shelter.model.CareSchedule;
import ua.shelter.repository.AnimalRepository;
import ua.shelter.repository.CareScheduleRepository;
import ua.shelter.web.ApiServer;

import java.nio.file.Path;

/**
 * Application entry point loading initial shelter data from files and starting the embedded REST API server.
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.fromClasspath("app.properties");
        int configuredPort = config.getRequiredInt("server.port");
        Path animalsPath = config.getRequiredPath("data.animals.file");
        Path schedulesPath = config.getRequiredPath("data.schedules.file");
        Path animalsExportPath = config.getRequiredPath("data.animals.exported");
        Path schedulesExportPath = config.getRequiredPath("data.schedules.exported");

        AnimalRepository animalRepo = new AnimalRepository();
        CareScheduleRepository scheduleRepo = new CareScheduleRepository();

        FileStorage<Animal> animalStorage = new FileStorage<>(Animal.class);
        FileStorage<CareSchedule> scheduleStorage = new FileStorage<>(CareSchedule.class);

        DataLoader<Animal> animalLoader = new DataLoader<>(animalStorage, DataLoader.createDefaultValidator());
        DataLoader<CareSchedule> scheduleLoader = new DataLoader<>(scheduleStorage, DataLoader.createDefaultValidator());

        LoadResult animalResult = animalLoader.loadInto(animalsPath, animalRepo);
        LoadResult scheduleResult = scheduleLoader.loadInto(schedulesPath, scheduleRepo);

        System.out.printf("Тварини (JSON) -> прочитано: %d, додано: %d, відкинуто: %d%n",
                animalResult.totalRead(), animalResult.addedCount(), animalResult.rejectedCount());
        System.out.printf("Розклади догляду (YAML) -> прочитано: %d, додано: %d, відкинуто: %d%n",
                scheduleResult.totalRead(), scheduleResult.addedCount(), scheduleResult.rejectedCount());

        ApiServer apiServer = new ApiServer(configuredPort, animalRepo, scheduleRepo);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                log.info("Shutting down REST API server and persisting repositories...");
                apiServer.stop();
                animalStorage.save(animalsExportPath, animalRepo.findAll());
                scheduleStorage.save(schedulesExportPath, scheduleRepo.findAll());
                log.info("Repositories saved to '{}' and '{}'", animalsExportPath, schedulesExportPath);
            } catch (Exception e) {
                log.error("Failed during graceful shutdown", e);
            }
        }, "shelter-shutdown-hook"));

        apiServer.start();
        System.out.printf("REST API сервер запущено: http://localhost:%d%n", apiServer.port());
        System.out.println("Натисніть Ctrl+C для зупинки сервера та збереження даних.");
        Thread.currentThread().join();
    }
}