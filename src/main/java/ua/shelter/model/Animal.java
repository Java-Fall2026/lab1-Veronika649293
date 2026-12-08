package ua.shelter.model;

import ua.common.BaseEntity;
import ua.shelter.util.ShelterUtils;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Mutable entity representing an animal in the shelter.
 */
public class Animal extends BaseEntity implements Comparable<Animal> {

    private final String chipNumber;
    private final String nickname;
    private final Species species;
    private final LocalDate birthDate;
    private HealthStatus health;

    public Animal(String chipNumber, String nickname, Species species, LocalDate birthDate, HealthStatus health) {
        super();
        this.chipNumber = ShelterUtils.checkAndNormalizeCode(chipNumber, "Chip number");
        this.nickname = ShelterUtils.checkAndNormalizeName(nickname, "Nickname");

        if (species == null) {
            throw new IllegalArgumentException("Species must not be null, got: null");
        }
        this.species = species;

        ShelterUtils.validateBirthDate(birthDate);
        this.birthDate = birthDate;

        setHealth(health);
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
        if (health == null) {
            throw new IllegalArgumentException("Health status must not be null, got: null");
        }
        this.health = health;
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
                ", species=" + species.speciesCode() +
                ", birthDate=" + birthDate +
                ", health=" + health +
                ", createdAt=" + createdAt +
                '}';
    }
}