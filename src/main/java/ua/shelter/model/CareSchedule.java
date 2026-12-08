package ua.shelter.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import ua.common.BaseEntity;
import ua.shelter.validation.ValidSchedulePeriod;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Objects;

/**
 * Mutable entity representing a care schedule for an animal.
 */
@ValidSchedulePeriod
@JsonIgnoreProperties(ignoreUnknown = true)
public class CareSchedule extends BaseEntity implements Comparable<CareSchedule> {

    private static final Comparator<CareSchedule> NATURAL_ORDER = Comparator
            .comparing((CareSchedule s) -> s.animal)
            .thenComparing(s -> s.keeper.employeeBadge())
            .thenComparing(CareSchedule::getStartDate);

    @NotNull(message = "Тварина в розкладі не може бути null")
    private final Animal animal;

    @NotNull(message = "Наглядач у розкладі не може бути null")
    private final Keeper keeper;

    @NotNull(message = "Дата початку розкладу не може бути null")
    private final LocalDate startDate;

    private LocalDate endDate;

    @Positive(message = "Кількість годувань на день повинна бути додатною")
    @Min(value = 1, message = "Мінімальна кількість годувань на день — 1")
    @Max(value = 12, message = "Максимальна кількість годувань на день — 12")
    private int feedingsPerDay;

    @JsonCreator
    public CareSchedule(
            @JsonProperty("animal") Animal animal,
            @JsonProperty("keeper") Keeper keeper,
            @JsonProperty("startDate") LocalDate startDate,
            @JsonProperty("endDate") LocalDate endDate,
            @JsonProperty("feedingsPerDay") int feedingsPerDay) {
        super();
        this.animal = animal;
        this.keeper = keeper;
        this.startDate = startDate;
        this.endDate = endDate;
        this.feedingsPerDay = feedingsPerDay;
    }

    @JsonIgnore
    public String getScheduleKey() {
        String chip = animal != null ? animal.getChipNumber() : "UNKNOWN";
        String badge = keeper != null ? keeper.employeeBadge() : "UNKNOWN";
        return chip + ":" + badge + ":" + startDate;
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

    public final void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public int getFeedingsPerDay() {
        return feedingsPerDay;
    }

    public final void setFeedingsPerDay(int feedingsPerDay) {
        this.feedingsPerDay = feedingsPerDay;
    }

    @Override
    @JsonIgnore
    public LocalDateTime getCreatedAt() {
        return super.getCreatedAt();
    }

    @Override
    public int compareTo(CareSchedule other) {
        Objects.requireNonNull(other, "Cannot compare CareSchedule with null");
        return NATURAL_ORDER.compare(this, other);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CareSchedule schedule = (CareSchedule) o;
        return Objects.equals(animal, schedule.animal) &&
                Objects.equals(keeper, schedule.keeper) &&
                Objects.equals(startDate, schedule.startDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(animal, keeper, startDate);
    }

    @Override
    public String toString() {
        return "CareSchedule{" +
                "animal=" + (animal != null ? animal.getChipNumber() : "null") +
                ", keeper=" + (keeper != null ? keeper.employeeBadge() : "null") +
                ", startDate=" + startDate +
                ", endDate=" + endDate +
                ", feedingsPerDay=" + feedingsPerDay +
                '}';
    }
}