package ua.shelter.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.model.Animal;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Domain repository for {@link Animal} entities with Stream-based sorting, filtering, and aggregation.
 */
public class AnimalRepository extends GenericRepository<Animal> {

    private static final Logger log = LoggerFactory.getLogger(AnimalRepository.class);

    public AnimalRepository() {
        super("animals", Animal::getChipNumber);
    }

    // --- Domain sorting methods ---

    public List<Animal> sortByNickname() {
        log.info("[{}] Sorting by nickname", getName());
        return findAllSorted(Comparator.comparing(Animal::getNickname, String.CASE_INSENSITIVE_ORDER));
    }

    public List<Animal> sortByDailyFoodAscThenNicknameDesc() {
        log.info("[{}] Sorting by daily food consumption ASC, then nickname DESC", getName());
        Comparator<Animal> comparator = Comparator
                .comparingDouble((Animal a) -> a.getSpecies().diet().getBaseFoodKgPerDay())
                .thenComparing(Comparator.comparing(Animal::getNickname, String.CASE_INSENSITIVE_ORDER).reversed());
        return findAllSorted(comparator);
    }

    public List<Animal> sortByHealthThenBirthDateNewestFirst() {
        log.info("[{}] Sorting by health status ASC, then birthDate DESC", getName());
        Comparator<Animal> comparator = Comparator
                .comparing(Animal::getHealth)
                .thenComparing(Comparator.comparing(Animal::getBirthDate).reversed());
        return findAllSorted(comparator);
    }

    // --- Stream search methods ---

    public List<Animal> findByNicknameContaining(String fragment) {
        if (fragment == null || fragment.isBlank()) {
            log.warn("[{}] Search by nickname requested with blank fragment", getName());
            return List.of();
        }
        String normalized = fragment.trim().toLowerCase();
        List<Animal> result = stream()
                .filter(a -> a.getNickname().toLowerCase().contains(normalized))
                .sorted(Comparator.comparing(Animal::getNickname))
                .toList();
        logSearchResult("nickname contains '" + fragment + "'", result.size());
        return result;
    }

    public List<Animal> findByBirthDateBetween(LocalDate fromInclusive, LocalDate toInclusive) {
        Objects.requireNonNull(fromInclusive, "fromInclusive must not be null");
        Objects.requireNonNull(toInclusive, "toInclusive must not be null");
        List<Animal> result = stream()
                .filter(a -> !a.getBirthDate().isBefore(fromInclusive) && !a.getBirthDate().isAfter(toInclusive))
                .sorted(Comparator.comparing(Animal::getBirthDate))
                .toList();
        logSearchResult("birthDate between " + fromInclusive + " and " + toInclusive, result.size());
        return result;
    }

    public List<Animal> findByHealthAndDiet(HealthStatus status, Diet diet) {
        Objects.requireNonNull(status, "HealthStatus must not be null");
        Objects.requireNonNull(diet, "Diet must not be null");
        List<Animal> result = stream()
                .filter(a -> a.getHealth() == status && a.getSpecies().diet() == diet)
                .sorted()
                .toList();
        logSearchResult("health=" + status + " AND diet=" + diet, result.size());
        return result;
    }

    public Optional<Animal> findFirstBySpeciesCode(String speciesCode) {
        if (speciesCode == null || speciesCode.isBlank()) {
            log.warn("[{}] Search by speciesCode requested with blank code", getName());
            return Optional.empty();
        }
        Optional<Animal> found = stream()
                .filter(a -> a.getSpecies().speciesCode().equalsIgnoreCase(speciesCode.trim()))
                .sorted()
                .findFirst();
        logSearchResult("first animal of species '" + speciesCode + "'", found.isPresent() ? 1 : 0);
        return found;
    }

    public List<String> findDistinctSpeciesNamesLimited(int maxCount) {
        if (maxCount <= 0) {
            log.warn("[{}] Distinct species names requested with non-positive limit {}", getName(), maxCount);
            return List.of();
        }
        List<String> names = stream()
                .map(a -> a.getSpecies().commonName())
                .distinct()
                .sorted()
                .limit(maxCount)
                .toList();
        logSearchResult("distinct species names (limit=" + maxCount + ")", names.size());
        return names;
    }

    // --- Grouping & aggregation methods ---

    public Map<HealthStatus, List<Animal>> groupByHealthStatus() {
        Map<HealthStatus, List<Animal>> grouped = stream()
                .collect(Collectors.groupingBy(Animal::getHealth));
        log.info("[{}] Grouped animals by health status into {} groups", getName(), grouped.size());
        return grouped;
    }

    public Map<Diet, Long> countByDiet() {
        Map<Diet, Long> counts = stream()
                .collect(Collectors.groupingBy(a -> a.getSpecies().diet(), Collectors.counting()));
        log.info("[{}] Counted animals by diet across {} groups", getName(), counts.size());
        return counts;
    }

    public double calculateTotalDailyFoodKg() {
        double total = stream()
                .map(a -> a.getSpecies().diet().getBaseFoodKgPerDay())
                .reduce(0.0, Double::sum);
        log.info("[{}] Calculated total daily food requirement: {} kg", getName(), total);
        return total;
    }

    public DoubleSummaryStatistics getDailyFoodStatistics() {
        DoubleSummaryStatistics stats = stream()
                .mapToDouble(a -> a.getSpecies().diet().getBaseFoodKgPerDay())
                .summaryStatistics();
        log.info("[{}] Computed daily food summary statistics for {} animals", getName(), stats.getCount());
        return stats;
    }

    private void logSearchResult(String criterion, int count) {
        if (count == 0) {
            log.warn("[{}] Search by [{}] returned 0 results", getName(), criterion);
        } else {
            log.info("[{}] Search by [{}] found {} result(s)", getName(), criterion, count);
        }
    }
}