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
    private static final int WARMUP_RUNS = 500;
    private static final int MEASURED_RUNS = 50;

    public static void main(String[] args) {
        IdentityExtractor<Species> extractor = Species::speciesCode;
        GenericRepository<Species> repository = new GenericRepository<>(Species.class, extractor);

        for (int i = 0; i < ITEM_COUNT; i++) {
            String code = String.format("SPC-%06d", i);
            repository.add(new Species(code, "Species " + i, Diet.values()[i % Diet.values().length]));
        }

        // Obtain the list once before measurements so copying is not benchmarked
        List<Species> listSnapshot = repository.findAll();

        String firstId = "SPC-000000";
        String lastId = String.format("SPC-%06d", ITEM_COUNT - 1);
        String missingId = "SPC-999999";

        // Warmup JVM JIT
        for (int i = 0; i < WARMUP_RUNS; i++) {
            repository.findByIdentity(lastId);
            linearSearch(listSnapshot, lastId, extractor);
        }

        System.out.println("=== Search Benchmark (100,000 elements, median of " + MEASURED_RUNS + " runs in ns) ===");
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
        List<Long> mapTimes = new ArrayList<>(MEASURED_RUNS);
        List<Long> listTimes = new ArrayList<>(MEASURED_RUNS);

        for (int i = 0; i < MEASURED_RUNS; i++) {
            long startMap = System.nanoTime();
            Optional<Species> foundMap = repository.findByIdentity(targetId);
            long endMap = System.nanoTime();
            mapTimes.add(endMap - startMap);

            long startList = System.nanoTime();
            Optional<Species> foundList = linearSearch(listSnapshot, targetId, extractor);
            long endList = System.nanoTime();
            listTimes.add(endList - startList);

            if (foundMap.isPresent() != foundList.isPresent()) {
                throw new IllegalStateException("Search mismatch for " + targetId);
            }
        }

        long medianMap = median(mapTimes);
        long medianList = median(listTimes);
        System.out.printf("%-32s | Map: %8d ns | List: %10d ns%n", label, medianMap, medianList);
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