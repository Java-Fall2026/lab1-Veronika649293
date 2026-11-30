package ua.shelter.io;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.shelter.exception.InvalidDataException;
import ua.shelter.model.Diet;
import ua.shelter.model.Keeper;
import ua.shelter.model.Species;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads immutable domain entities ({@link Species} and {@link Keeper}) from CSV sources.
 */
public class ShelterDataLoader {

    private static final Logger log = LoggerFactory.getLogger(ShelterDataLoader.class);

    public List<Species> loadSpecies(Path filePath) {
        if (filePath == null || !Files.exists(filePath)) {
            log.error("Species file not found: {}", filePath);
            return List.of();
        }
        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            return loadSpecies(reader);
        } catch (IOException e) {
            log.error("Failed to read species file '{}': {}", filePath, e.getMessage());
            return List.of();
        }
    }

    public List<Species> loadSpecies(Reader source) throws IOException {
        List<Species> result = new ArrayList<>();
        int lineNumber = 0;
        int skippedCount = 0;

        try (BufferedReader reader = new BufferedReader(source)) {
            String header = reader.readLine();
            lineNumber++;
            if (header == null) {
                log.warn("Species CSV input is empty");
                return result;
            }

            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    Species species = parseSpeciesLine(line, lineNumber);
                    result.add(species);
                    log.info("Loaded species at line {}: {}", lineNumber, species.speciesCode());
                } catch (InvalidDataException e) {
                    skippedCount++;
                    log.warn("Skipping invalid species row: {}", e.getMessage());
                }
            }
        } finally {
            log.info("Finished reading species stream: loaded={}, skipped={}", result.size(), skippedCount);
        }
        return result;
    }

    public Species parseSpeciesLine(String line, int lineNumber) throws InvalidDataException {
        String[] parts = line.split(",", -1);
        if (parts.length != 3) {
            throw new InvalidDataException(
                    "Line " + lineNumber + ": expected 3 columns for Species, got " + parts.length
            );
        }
        try {
            String speciesCode = parts[0].trim();
            String commonName = parts[1].trim();
            Diet diet = Diet.valueOf(parts[2].trim().toUpperCase());

            return new Species(speciesCode, commonName, diet);
        } catch (IllegalArgumentException e) {
            throw new InvalidDataException(
                    "Line " + lineNumber + ": invalid Species data (" + e.getMessage() + ")", e
            );
        }
    }

    public List<Keeper> loadKeepers(Path filePath) {
        if (filePath == null || !Files.exists(filePath)) {
            log.error("Keepers file not found: {}", filePath);
            return List.of();
        }
        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            return loadKeepers(reader);
        } catch (IOException e) {
            log.error("Failed to read keepers file '{}': {}", filePath, e.getMessage());
            return List.of();
        }
    }

    public List<Keeper> loadKeepers(Reader source) throws IOException {
        List<Keeper> result = new ArrayList<>();
        int lineNumber = 0;
        int skippedCount = 0;

        try (BufferedReader reader = new BufferedReader(source)) {
            String header = reader.readLine();
            lineNumber++;
            if (header == null) {
                log.warn("Keepers CSV input is empty");
                return result;
            }

            String line;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    Keeper keeper = parseKeeperLine(line, lineNumber);
                    result.add(keeper);
                    log.info("Loaded keeper at line {}: {}", lineNumber, keeper.employeeBadge());
                } catch (InvalidDataException e) {
                    skippedCount++;
                    log.warn("Skipping invalid keeper row: {}", e.getMessage());
                }
            }
        } finally {
            log.info("Finished reading keepers stream: loaded={}, skipped={}", result.size(), skippedCount);
        }
        return result;
    }

    public Keeper parseKeeperLine(String line, int lineNumber) throws InvalidDataException {
        String[] parts = line.split(",", -1);
        if (parts.length != 3) {
            throw new InvalidDataException(
                    "Line " + lineNumber + ": expected 3 columns for Keeper, got " + parts.length
            );
        }
        try {
            String employeeBadge = parts[0].trim();
            String fullName = parts[1].trim();
            LocalDate hireDate = LocalDate.parse(parts[2].trim());

            return new Keeper(employeeBadge, fullName, hireDate);
        } catch (DateTimeParseException | IllegalArgumentException e) {
            throw new InvalidDataException(
                    "Line " + lineNumber + ": invalid Keeper data (" + e.getMessage() + ")", e
            );
        }
    }
}