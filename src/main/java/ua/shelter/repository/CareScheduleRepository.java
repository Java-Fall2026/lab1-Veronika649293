package ua.shelter.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.model.CareSchedule;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Domain repository for {@link CareSchedule} entities with Stream-based sorting, filtering, and aggregation.
 */
public class CareScheduleRepository extends GenericRepository<CareSchedule> {

    private static final Logger log = LoggerFactory.getLogger(CareScheduleRepository.class);

    public CareScheduleRepository() {
        super("schedules", CareSchedule::getScheduleKey);
    }

    // --- Domain sorting methods ---

    public List<CareSchedule> sortByEndDateNullsLastThenFeedingsDesc() {
        log.info("[{}] Sorting by endDate ASC (nulls last), then feedingsPerDay DESC", getName());
        Comparator<CareSchedule> comparator = Comparator
                .comparing(CareSchedule::getEndDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Comparator.comparingInt(CareSchedule::getFeedingsPerDay).reversed());
        return findAllSorted(comparator);
    }

    public List<CareSchedule> sortByFeedingsPerDayAscThenStartDate() {
        log.info("[{}] Sorting by feedingsPerDay ASC, then startDate ASC", getName());
        Comparator<CareSchedule> comparator = Comparator
                .comparingInt(CareSchedule::getFeedingsPerDay)
                .thenComparing(CareSchedule::getStartDate);
        return findAllSorted(comparator);
    }

    // --- Stream search methods ---

    public List<CareSchedule> findByKeeperNameContaining(String nameFragment) {
        if (nameFragment == null || nameFragment.isBlank()) {
            log.warn("[{}] Search by keeper name requested with blank fragment", getName());
            return List.of();
        }
        String normalized = nameFragment.trim().toLowerCase();
        List<CareSchedule> result = stream()
                .filter(s -> s.getKeeper().fullName().toLowerCase().contains(normalized))
                .sorted()
                .toList();
        logSearchResult("keeper name contains '" + nameFragment + "'", result.size());
        return result;
    }

    public List<CareSchedule> findByFeedingsPerDayRange(int minFeedings, int maxFeedings) {
        List<CareSchedule> result = stream()
                .filter(s -> s.getFeedingsPerDay() >= minFeedings && s.getFeedingsPerDay() <= maxFeedings)
                .sorted(Comparator.comparingInt(CareSchedule::getFeedingsPerDay))
                .toList();
        logSearchResult("feedingsPerDay in [" + minFeedings + ", " + maxFeedings + "]", result.size());
        return result;
    }

    public List<CareSchedule> findActiveSchedulesWithMinFeedings(LocalDate onDate, int minFeedings) {
        Objects.requireNonNull(onDate, "onDate must not be null");
        List<CareSchedule> result = stream()
                .filter(s -> !s.getStartDate().isAfter(onDate)
                        && (s.getEndDate() == null || !s.getEndDate().isBefore(onDate)))
                .filter(s -> s.getFeedingsPerDay() >= minFeedings)
                .sorted()
                .toList();
        logSearchResult("active on " + onDate + " AND feedingsPerDay >= " + minFeedings, result.size());
        return result;
    }

    public Optional<CareSchedule> findFirstOpenEndedSchedule() {
        Optional<CareSchedule> found = stream()
                .filter(s -> s.getEndDate() == null)
                .sorted()
                .findFirst();
        logSearchResult("first open-ended schedule (endDate == null)", found.isPresent() ? 1 : 0);
        return found;
    }

    // --- Grouping & aggregation methods ---

    public Map<String, List<CareSchedule>> groupByKeeperBadge() {
        Map<String, List<CareSchedule>> grouped = stream()
                .collect(Collectors.groupingBy(s -> s.getKeeper().employeeBadge()));
        log.info("[{}] Grouped schedules by keeper badge into {} groups", getName(), grouped.size());
        return grouped;
    }

    public Map<String, Double> averageFeedingsByKeeperBadge() {
        Map<String, Double> averages = stream()
                .collect(Collectors.groupingBy(
                        s -> s.getKeeper().employeeBadge(),
                        Collectors.averagingDouble(CareSchedule::getFeedingsPerDay)
                ));
        log.info("[{}] Computed average feedings per day across {} keepers", getName(), averages.size());
        return averages;
    }

    public int sumTotalDailyFeedings() {
        int sum = stream()
                .mapToInt(CareSchedule::getFeedingsPerDay)
                .sum();
        log.info("[{}] Calculated sum of daily feedings: {}", getName(), sum);
        return sum;
    }

    private void logSearchResult(String criterion, int count) {
        if (count == 0) {
            log.warn("[{}] Search by [{}] returned 0 results", getName(), criterion);
        } else {
            log.info("[{}] Search by [{}] found {} result(s)", getName(), criterion, count);
        }
    }
}