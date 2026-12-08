package pl.edu.agh.pkb.csv;

import java.nio.file.Path;

/**
 * Exports all persisted domain tables to CSV files.
 */
public interface DatabaseCsvExporter {

    CsvTransferSummary exportAll(Path directory);
}
