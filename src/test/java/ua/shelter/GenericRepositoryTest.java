package ua.shelter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ua.shelter.exception.DuplicateIdentityException;
import ua.shelter.model.Animal;
import ua.shelter.model.Diet;
import ua.shelter.model.HealthStatus;
import ua.shelter.model.Keeper;
import ua.shelter.model.Species;
import ua.shelter.repository.GenericRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Laboratory Work #4: GenericRepository and IdentityExtractor tests")
class GenericRepositoryTest {

    @Test
    @DisplayName("add and findByIdentity should store and retrieve the entity")
    void shouldAddAndFindByIdentity() {
        GenericRepository<Species> repo = new GenericRepository<>("Species", Species::speciesCode);
        Species wolf = new Species("SPC-01", "Wolf", Diet.CARNIVORE);

        repo.add(wolf);
        Optional<Species> found = repo.findByIdentity("SPC-01");

        assertTrue(found.isPresent());
        assertEquals(wolf, found.get());
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("findByIdentity should return empty Optional when identity does not exist")
    void shouldReturnEmptyOptionalWhenNotFound() {
        GenericRepository<Species> repo = new GenericRepository<>("Species", Species::speciesCode);

        Optional<Species> found = repo.findByIdentity("NON-EXISTENT");

        assertTrue(found.isEmpty());
    }

    @Test
    @DisplayName("add should throw DuplicateIdentityException with repository name and identity when duplicate is added")
    void shouldThrowDuplicateIdentityExceptionOnDuplicateAdd() {
        GenericRepository<Species> repo = new GenericRepository<>("Species", Species::speciesCode);
        repo.add(new Species("SPC-01", "Wolf", Diet.CARNIVORE));

        DuplicateIdentityException ex = assertThrows(
                DuplicateIdentityException.class,
                () -> repo.add(new Species("SPC-01", "Duplicate Wolf", Diet.CARNIVORE))
        );

        assertTrue(ex.getMessage().contains("SPC-01"));
        assertTrue(ex.getMessage().contains("Species"));
    }

    @Test
    @DisplayName("addIfAbsent should return false and keep size unchanged for duplicate identity")
    void shouldReturnFalseOnAddIfAbsentForDuplicate() {
        GenericRepository<Species> repo = new GenericRepository<>("Species", Species::speciesCode);
        repo.add(new Species("SPC-01", "Wolf", Diet.CARNIVORE));

        boolean result = repo.addIfAbsent(new Species("SPC-01", "Duplicate Wolf", Diet.CARNIVORE));

        assertFalse(result);
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("removeByIdentity should return true for existing item and false for missing item")
    void shouldRemoveExistingAndReturnFalseForMissing() {
        GenericRepository<Keeper> repo = new GenericRepository<>("Keepers", Keeper::employeeBadge);
        repo.add(new Keeper("EMP-10", "Ivan Petrenko", LocalDate.of(2021, 3, 15)));

        assertTrue(repo.removeByIdentity("EMP-10"));
        assertEquals(0, repo.size());
        assertFalse(repo.removeByIdentity("EMP-10"));
    }

    @Test
    @DisplayName("Modifying list returned by findAll should throw UnsupportedOperationException and not affect repository")
    void shouldProtectInternalStateFromFindAllModification() {
        GenericRepository<Species> repo = new GenericRepository<>("Species", Species::speciesCode);
        Species fox = new Species("SPC-02", "Fox", Diet.OMNIVORE);
        repo.add(fox);

        List<Species> snapshot = repo.findAll();

        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(fox));
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
        assertEquals(1, repo.size());
    }

    @Test
    @DisplayName("Same GenericRepository class should work independently with records and mutable classes")
    void shouldWorkWithMultipleDifferentDomainTypes() {
        GenericRepository<Species> speciesRepo = new GenericRepository<>("Species", Species::speciesCode);
        GenericRepository<Animal> animalRepo = new GenericRepository<>("Animals", Animal::getChipNumber);

        Species cat = new Species("SPC-03", "Domestic Cat", Diet.CARNIVORE);
        Animal animal = new Animal("CHIP-777", "Murka", cat, LocalDate.now().minusYears(1), HealthStatus.HEALTHY);

        speciesRepo.add(cat);
        animalRepo.add(animal);

        animal.setHealth(HealthStatus.QUARANTINE);

        assertEquals(Optional.of(cat), speciesRepo.findByIdentity("SPC-03"));
        assertEquals(Optional.of(animal), animalRepo.findByIdentity("CHIP-777"));
        assertEquals(HealthStatus.QUARANTINE, animalRepo.findByIdentity("CHIP-777").orElseThrow().getHealth());
    }

    @Test
    @DisplayName("add and addIfAbsent should throw IllegalArgumentException for null item or blank/null extracted identity")
    void shouldRejectNullItemOrBlankIdentity() {
        GenericRepository<Species> repo = new GenericRepository<>("Species", Species::speciesCode);
        GenericRepository<Species> blankIdRepo = new GenericRepository<>("BlankIdRepo", s -> "   ");
        GenericRepository<Species> nullIdRepo = new GenericRepository<>("NullIdRepo", s -> null);

        Species validSpecies = new Species("SPC-04", "Lynx", Diet.CARNIVORE);

        assertThrows(IllegalArgumentException.class, () -> repo.add(null));
        assertThrows(IllegalArgumentException.class, () -> repo.addIfAbsent(null));
        assertThrows(IllegalArgumentException.class, () -> blankIdRepo.add(validSpecies));
        assertThrows(IllegalArgumentException.class, () -> blankIdRepo.addIfAbsent(validSpecies));
        assertThrows(IllegalArgumentException.class, () -> nullIdRepo.add(validSpecies));
    }
}