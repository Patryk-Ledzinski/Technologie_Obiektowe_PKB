package pl.edu.agh.pkb.csv;

import java.nio.file.Path;

/**
 * Imports all domain tables from CSV files into the database.
 */
public interface DatabaseCsvImporter {

    CsvTransferSummary importAll(Path directory);
}
