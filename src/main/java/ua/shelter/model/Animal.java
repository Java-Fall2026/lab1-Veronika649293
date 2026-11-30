package ua.shelter.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.common.BaseEntity;
import ua.shelter.util.ShelterUtils;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Mutable domain entity representing an animal in the shelter.
 */
public class Animal extends BaseEntity {

    private static final Logger log = LoggerFactory.getLogger(Animal.class);
    private static final LocalDate MIN_DATE = LocalDate.of(2000, 1, 1);

    private final String chipId;
    private final String name;
    private final Species species;
    private final LocalDate birthDate;
    private HealthStatus health;

    public Animal(String chipId, String name, Species species, LocalDate birthDate, HealthStatus health) {
        this.chipId = ShelterUtils.checkAndNormalizeCode(chipId, "Chip ID");
        this.name = ShelterUtils.checkAndNormalizeName(name, "Animal name");
        if (species == null) {
            throw new IllegalArgumentException("Species must not be null, got: null");
        }
        LocalDate today = LocalDate.now();
        if (birthDate == null || birthDate.isBefore(MIN_DATE) || birthDate.isAfter(today)) {
            throw new IllegalArgumentException(
                    "Birth date must be between " + MIN_DATE + " and " + today + ", got: " + birthDate
            );
        }
        if (health == null) {
            throw new IllegalArgumentException("Health status must not be null, got: null");
        }

        this.species = species;
        this.birthDate = birthDate;
        this.health = health;

        log.info("Created Animal: chipId={}, name='{}', health={}", this.chipId, this.name, this.health);
    }

    public String getChipId() {
        return chipId;
    }

    public String getName() {
        return name;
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

    public void setHealth(HealthStatus health) {
        try {
            if (health == null) {
                throw new IllegalArgumentException("Health status must not be null, got: null");
            }
            HealthStatus oldHealth = this.health;
            this.health = health;
            log.info("Updated health for animal {}: {} -> {}", chipId, oldHealth, health);
        } catch (IllegalArgumentException e) {
            log.error("Failed to update health for animal {}: {}", chipId, e.getMessage());
            throw e;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Animal animal)) return false;
        return Objects.equals(chipId, animal.chipId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(chipId);
    }

    @Override
    public String toString() {
        return "Animal{" +
                "chipId='" + chipId + '\'' +
                ", name='" + name + '\'' +
                ", species=" + species.speciesCode() +
                ", birthDate=" + birthDate +
                ", health=" + health +
                '}';
    }
}