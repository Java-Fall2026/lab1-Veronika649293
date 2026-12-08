package ua.shelter.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ua.common.BaseEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Mutable entity representing an animal in the shelter.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Animal extends BaseEntity implements Comparable<Animal> {

    @NotBlank(message = "Номер чипа не може бути порожнім")
    @Pattern(regexp = "^[A-Z0-9-]{4,20}$", message = "Номер чипа повинен містити від 4 до 20 великих латинських літер, цифр або дефісів")
    private final String chipNumber;

    @NotBlank(message = "Кличка тварини не може бути порожньою")
    @Size(min = 2, max = 50, message = "Кличка тварини повинна містити від 2 до 50 символів")
    private final String nickname;

    @NotNull(message = "Вид тварини не може бути null")
    private final Species species;

    @NotNull(message = "Дата народження не може бути null")
    @Past(message = "Дата народження тварини повинна бути в минулому")
    private final LocalDate birthDate;

    @NotNull(message = "Стан здоров'я не може бути null")
    private HealthStatus health;

    @JsonCreator
    public Animal(
            @JsonProperty("chipNumber") String chipNumber,
            @JsonProperty("nickname") String nickname,
            @JsonProperty("species") Species species,
            @JsonProperty("birthDate") LocalDate birthDate,
            @JsonProperty("health") HealthStatus health) {
        super();
        this.chipNumber = chipNumber != null ? chipNumber.trim().toUpperCase() : null;
        this.nickname = nickname != null ? nickname.trim() : null;
        this.species = species;
        this.birthDate = birthDate;
        this.health = health;
    }

    public String getChipNumber() {
        return chipNumber;
    }

    public String getNickname() {
        return nickname;
    }

    public Species getSpecies() {
        return species;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public HealthStatus getHealth() {
        return health;
    }

    public final void setHealth(HealthStatus health) {
        this.health = health;
    }

    @Override
    @JsonIgnore
    public LocalDateTime getCreatedAt() {
        return super.getCreatedAt();
    }

    @Override
    public int compareTo(Animal other) {
        Objects.requireNonNull(other, "Cannot compare Animal with null");
        return this.chipNumber.compareTo(other.chipNumber);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Animal animal = (Animal) o;
        return Objects.equals(chipNumber, animal.chipNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(chipNumber);
    }

    @Override
    public String toString() {
        return "Animal{" +
                "chipNumber='" + chipNumber + '\'' +
                ", nickname='" + nickname + '\'' +
                ", species=" + (species != null ? species.speciesCode() : "null") +
                ", birthDate=" + birthDate +
                ", health=" + health +
                '}';
    }
}