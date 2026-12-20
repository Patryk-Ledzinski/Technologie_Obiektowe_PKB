package pl.edu.agh.pkb.csv;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CsvTransferSummaryTest {

    @Test
    void shouldSumRowsAcrossFilesAndExposeImmutableMap() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("people.csv", 3);
        counts.put("contracts.csv", 2);

        CsvTransferSummary summary = new CsvTransferSummary(Path.of("out"), counts);
        counts.put("extra.csv", 10);

        assertEquals(5, summary.totalRows());
        assertEquals(2, summary.rowCountsByFile().size());
        assertThrows(UnsupportedOperationException.class, () -> summary.rowCountsByFile().put("x.csv", 1));
    }
}