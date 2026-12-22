package pl.edu.agh.pkb.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import pl.edu.agh.pkb.csv.CsvException;
import pl.edu.agh.pkb.csv.CsvFileNames;
import pl.edu.agh.pkb.csv.CsvTransferSummary;
import pl.edu.agh.pkb.csv.DatabaseCsvExporter;
import pl.edu.agh.pkb.csv.DatabaseCsvImporter;
import pl.edu.agh.pkb.presentation.AccountingPresentationService;
import pl.edu.agh.pkb.presentation.ContractPresentationService;
import pl.edu.agh.pkb.presentation.ContractSummaryView;
import pl.edu.agh.pkb.presentation.ProviderOrderView;
import pl.edu.agh.pkb.security.AuthService;
import pl.edu.agh.pkb.security.SecuredOrderService;
import pl.edu.agh.pkb.security.SecuritySeedRunner;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CSV export/import (M1 section 3) against the extended M2 model, including the interaction
 * with user accounts: roles and users are not part of the snapshot and must survive an import.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:csv-it;DB_CLOSE_DELAY=-1",
        "spring.jpa.show-sql=false",
        "pkb.csv.demo.enabled=false",
        "pkb.security.demo.enabled=false"
})
class CsvRoundTripIntegrationTest {

    @Autowired private DatabaseCsvExporter exporter;
    @Autowired private DatabaseCsvImporter importer;
    @Autowired private ContractPresentationService contractPresentationService;
    @Autowired private AccountingPresentationService accountingPresentationService;
    @Autowired private AuthService authService;
    @Autowired private SecuredOrderService orders;

    @Test
    void exportThenImportRestoresContractsAccountingAndProviderLinks(@TempDir Path dir) {
        List<ContractSummaryView> contractsBefore = contractPresentationService.getAllContractSummaries();
        String accountingBefore = accountingPresentationService.renderAccountingReport();
        authService.login("lokalne", SecuritySeedRunner.DEMO_PASSWORD);
        List<ProviderOrderView> providerOrdersBefore = orders.viewMyProviderOrders();
        assertEquals(2, providerOrdersBefore.size());

        CsvTransferSummary exported = exporter.exportAll(dir);
        assertEquals(13, exported.rowCountsByFile().size());
        CsvTransferSummary imported = importer.importAll(dir);
        assertEquals(exported.rowCountsByFile(), imported.rowCountsByFile());

        assertEquals(contractsBefore, contractPresentationService.getAllContractSummaries());
        assertEquals(accountingBefore, accountingPresentationService.renderAccountingReport());

        // Provider ids change during an import, so the user logs in again (new snapshot)
        // and the account must still be linked to its provider.
        authService.login("lokalne", SecuritySeedRunner.DEMO_PASSWORD);
        assertEquals(providerOrdersBefore, orders.viewMyProviderOrders());

        authService.login("biuro", SecuritySeedRunner.DEMO_PASSWORD);
        assertEquals(2, orders.viewAllOrders().size());
    }

    @Test
    void importOfCorruptedSnapshotLeavesTheDatabaseUntouched(@TempDir Path dir) throws Exception {
        List<ContractSummaryView> contractsBefore = contractPresentationService.getAllContractSummaries();
        exporter.exportAll(dir);
        Files.writeString(dir.resolve(CsvFileNames.CONTRACTS),
                "id,number\n1,BROKEN\n");

        assertThrows(CsvException.class, () -> importer.importAll(dir));

        assertEquals(contractsBefore, contractPresentationService.getAllContractSummaries());
    }
}
