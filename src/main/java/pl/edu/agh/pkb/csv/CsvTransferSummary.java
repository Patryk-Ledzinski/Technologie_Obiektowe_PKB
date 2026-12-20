package pl.edu.agh.pkb.csv;

import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Summary of a full database export or import operation across all CSV files.
 */
public record CsvTransferSummary(Path directory, Map<String, Integer> rowCountsByFile) {

    public CsvTransferSummary {
        rowCountsByFile = Collections.unmodifiableMap(new LinkedHashMap<>(rowCountsByFile));
    }

    public int totalRows() {
        return rowCountsByFile.values().stream()
                .mapToInt(Integer::intValue)
                .sum();
    }
}
