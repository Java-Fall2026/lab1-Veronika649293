package ua.shelter.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.common.BaseEntity;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Mutable domain entity representing a care schedule assigning a keeper to an animal.
 */
public class CareSchedule extends BaseEntity {

    private static final Logger log = LoggerFactory.getLogger(CareSchedule.class);
    private static final int MIN_FEEDINGS = 1;
    private static final int MAX_FEEDINGS = 6;

    private final Animal animal;
    private final Keeper keeper;
    private final LocalDate startDate;
    private LocalDate endDate;
    private int feedingsPerDay;

    public CareSchedule(Animal animal, Keeper keeper, LocalDate startDate, LocalDate endDate, int feedingsPerDay) {
        if (animal == null) {
            throw new IllegalArgumentException("Animal must not be null, got: null");
        }
        if (keeper == null) {
            throw new IllegalArgumentException("Keeper must not be null, got: null");
        }
        validateDates(animal, startDate, endDate);
        if (startDate.isBefore(keeper.hireDate())) {
            throw new IllegalArgumentException(
                    "Schedule start date must not be before keeper hire date (" + keeper.hireDate() + "), got: " + startDate
            );
        }
        validateFeedings(feedingsPerDay);

        this.animal = animal;
        this.keeper = keeper;
        this.startDate = startDate;
        this.endDate = endDate;
        this.feedingsPerDay = feedingsPerDay;

        log.info("Created CareSchedule: animal={}, keeper={}, startDate={}",
                animal.getChipId(), keeper.employeeBadge(), startDate);
    }

    private static void validateDates(Animal animal, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || startDate.isBefore(animal.getBirthDate())) {
            throw new IllegalArgumentException(
                    "Start date must not be before animal birth date (" + animal.getBirthDate() + "), got: " + startDate
            );
        }
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "End date must not be before start date (" + startDate + "), got: " + endDate
            );
        }
    }

    private static void validateFeedings(int feedingsPerDay) {
        if (feedingsPerDay < MIN_FEEDINGS || feedingsPerDay > MAX_FEEDINGS) {
            throw new IllegalArgumentException(
                    "Feedings per day must be between " + MIN_FEEDINGS + " and " + MAX_FEEDINGS + ", got: " + feedingsPerDay
            );
        }
    }

    public Animal getAnimal() {
        return animal;
    }

    public Keeper getKeeper() {
        return keeper;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        try {
            validateDates(this.animal, this.startDate, endDate);
            this.endDate = endDate;
            log.info("Updated endDate for animal {} schedule to {}", animal.getChipId(), endDate);
        } catch (IllegalArgumentException e) {
            log.error("Failed to update endDate for animal {}: {}", animal.getChipId(), e.getMessage());
            throw e;
        }
    }

    public int getFeedingsPerDay() {
        return feedingsPerDay;
    }

    public void setFeedingsPerDay(int feedingsPerDay) {
        try {
            validateFeedings(feedingsPerDay);
            this.feedingsPerDay = feedingsPerDay;
            log.info("Updated feedingsPerDay for animal {} schedule to {}", animal.getChipId(), feedingsPerDay);
        } catch (IllegalArgumentException e) {
            log.error("Failed to update feedingsPerDay for animal {}: {}", animal.getChipId(), e.getMessage());
            throw e;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CareSchedule that)) return false;
        return Objects.equals(animal, that.animal)
                && Objects.equals(keeper, that.keeper)
                && Objects.equals(startDate, that.startDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(animal, keeper, startDate);
    }

    @Override
    public String toString() {
        return "CareSchedule{" +
                "animal=" + animal.getChipId() +
                ", keeper=" + keeper.employeeBadge() +
                ", startDate=" + startDate +
                ", endDate=" + endDate +
                ", feedingsPerDay=" + feedingsPerDay +
                '}';
    }
}