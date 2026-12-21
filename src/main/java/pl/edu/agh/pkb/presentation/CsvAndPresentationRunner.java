package pl.edu.agh.pkb.presentation;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import pl.edu.agh.pkb.csv.CsvTransferSummary;
import pl.edu.agh.pkb.csv.DatabaseCsvExporter;
import pl.edu.agh.pkb.csv.DatabaseCsvImporter;

import java.nio.file.Path;

/**
 * Startup runner demonstrating Section 3 features: readable contract summary
 * output, provider order reports, accounting view, exporting all database
 * tables to CSV files, and optionally importing a database snapshot from CSV
 * when {@code pkb.csv.import-dir} is specified.
 */
@Component
@Order(3)
public class CsvAndPresentationRunner implements CommandLineRunner {

    private final ContractPresentationService contractPresentationService;
    private final ProviderReportService providerReportService;
    private final AccountingPresentationService accountingPresentationService;
    private final DatabaseCsvExporter databaseCsvExporter;
    private final DatabaseCsvImporter databaseCsvImporter;
    private final boolean enabled;
    private final Path exportDirectory;
    private final String importDirectory;

    public CsvAndPresentationRunner(
            ContractPresentationService contractPresentationService,
            ProviderReportService providerReportService,
            AccountingPresentationService accountingPresentationService,
            DatabaseCsvExporter databaseCsvExporter,
            DatabaseCsvImporter databaseCsvImporter,
            @Value("${pkb.csv.demo.enabled:true}") boolean enabled,
            @Value("${pkb.csv.export-dir:exports}") String exportDirectory,
            @Value("${pkb.csv.import-dir:}") String importDirectory) {
        this.contractPresentationService = contractPresentationService;
        this.providerReportService = providerReportService;
        this.accountingPresentationService = accountingPresentationService;
        this.databaseCsvExporter = databaseCsvExporter;
        this.databaseCsvImporter = databaseCsvImporter;
        this.enabled = enabled;
        this.exportDirectory = Path.of(exportDirectory);
        this.importDirectory = importDirectory;
    }

    @Override
    public void run(String... args) {
        if (!enabled) {
            return;
        }

        System.out.println();

        if (importDirectory != null && !importDirectory.isBlank()) {
            CsvTransferSummary importSummary = databaseCsvImporter.importAll(Path.of(importDirectory));
            printTransferSummary("IMPORT BAZY DANYCH Z CSV", "zaimportowano", importSummary);
        }

        contractPresentationService.printContractsSummary();
        accountingPresentationService.printAccountingReport();
        providerReportService.printAllProviderReports();

        CsvTransferSummary exportSummary = databaseCsvExporter.exportAll(exportDirectory);
        printTransferSummary("EKSPORT BAZY DANYCH DO CSV", "wyeksportowano", exportSummary);
    }

    private static void printTransferSummary(String title, String verb, CsvTransferSummary summary) {
        System.out.println("=== " + title + " ===");
        System.out.println("Katalog: " + summary.directory().toAbsolutePath());
        summary.rowCountsByFile().forEach((fileName, rowCount) ->
                System.out.println("  - " + fileName + ": " + rowCount + " rekordów"));
        System.out.println("Łącznie " + verb + ": " + summary.totalRows() + " rekordów\n");
    }
}