package ua.shelter.io;

import java.util.List;

/**
 * Immutable summary of loading entities from a file into a repository.
 *
 * @param sourceFile      source file path description
 * @param totalRead       number of raw records read from the file
 * @param addedCount      number of valid unique records stored in the repository
 * @param rejectedRecords detailed descriptions of all rejected records or file-level errors
 */
public record LoadResult(
        String sourceFile,
        int totalRead,
        int addedCount,
        List<String> rejectedRecords
) {
    public LoadResult {
        rejectedRecords = rejectedRecords != null ? List.copyOf(rejectedRecords) : List.of();
    }

    public int rejectedCount() {
        return rejectedRecords.size();
    }
}