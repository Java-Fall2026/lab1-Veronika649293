package ua.shelter.repository;

import ua.shelter.model.Diet;
import ua.shelter.model.Species;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Compares O(1) Map-based lookup in {@link GenericRepository} against O(n) linear search in {@link List}.
 */
public class SearchBenchmark {

    private static final int ITEM_COUNT = 100_000;
    private static final int BATCH_SIZE = 1_000;
    private static final int WARMUP_BATCHES = 10;
    private static final int MEASURED_BATCHES = 30;

    static {
        // Use dedicated Logback config with root level OFF before any logger is initialized
        System.setProperty("logback.configurationFile", "logback-benchmark.xml");
    }

    public static void main(String[] args) {
        IdentityExtractor<Species> extractor = Species::speciesCode;
        GenericRepository<Species> repository = new GenericRepository<>("BenchmarkSpecies", extractor);

        for (int i = 0; i < ITEM_COUNT; i++) {
            String code = String.format("SPC-%06d", i);
            repository.add(new Species(code, "Species " + i, Diet.values()[i % Diet.values().length]));
        }

        // Obtain the list once before measurements so copying is not benchmarked
        List<Species> listSnapshot = repository.findAll();

        String firstId = "SPC-000000";
        String lastId = String.format("SPC-%06d", ITEM_COUNT - 1);
        String missingId = "SPC-999999";

        System.out.println("=== Search Benchmark (100,000 elements, batch=" + BATCH_SIZE + ", median of " + MEASURED_BATCHES + " batches, ns per lookup) ===");
        runScenario("First element (" + firstId + ")", repository, listSnapshot, firstId, extractor);
        runScenario("Last element (" + lastId + ")", repository, listSnapshot, lastId, extractor);
        runScenario("Missing element (" + missingId + ")", repository, listSnapshot, missingId, extractor);
    }

    private static void runScenario(
            String label,
            GenericRepository<Species> repository,
            List<Species> listSnapshot,
            String targetId,
            IdentityExtractor<Species> extractor
    ) {
        // Warmup JVM JIT for this specific scenario
        for (int w = 0; w < WARMUP_BATCHES; w++) {
            for (int j = 0; j < BATCH_SIZE; j++) {
                repository.findByIdentity(targetId);
                linearSearch(listSnapshot, targetId, extractor);
            }
        }

        List<Long> mapBatchTimes = new ArrayList<>(MEASURED_BATCHES);
        List<Long> listBatchTimes = new ArrayList<>(MEASURED_BATCHES);

        for (int b = 0; b < MEASURED_BATCHES; b++) {
            long startMap = System.nanoTime();
            for (int j = 0; j < BATCH_SIZE; j++) {
                Optional<Species> foundMap = repository.findByIdentity(targetId);
                if (foundMap == null) {
                    throw new IllegalStateException("Unexpected null result");
                }
            }
            long endMap = System.nanoTime();
            mapBatchTimes.add(endMap - startMap);

            long startList = System.nanoTime();
            for (int j = 0; j < BATCH_SIZE; j++) {
                Optional<Species> foundList = linearSearch(listSnapshot, targetId, extractor);
                if (foundList == null) {
                    throw new IllegalStateException("Unexpected null result");
                }
            }
            long endList = System.nanoTime();
            listBatchTimes.add(endList - startList);
        }

        long medianMapPerOp = median(mapBatchTimes) / BATCH_SIZE;
        long medianListPerOp = median(listBatchTimes) / BATCH_SIZE;
        System.out.printf("%-32s | Map: %8d ns | List: %10d ns%n", label, medianMapPerOp, medianListPerOp);
    }

    private static long median(List<Long> values) {
        Collections.sort(values);
        return values.get(values.size() / 2);
    }

    private static <E> Optional<E> linearSearch(
            List<E> items, String identity, IdentityExtractor<E> extractor) {
        for (E item : items) {
            if (identity.equals(extractor.identityOf(item))) {
                return Optional.of(item);
            }
        }
        return Optional.empty();
    }
}