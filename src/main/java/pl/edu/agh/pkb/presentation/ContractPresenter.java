package pl.edu.agh.pkb.presentation;

import java.util.List;

/**
 * Formats contract summaries into human-readable output.
 */
public interface ContractPresenter {

    String formatSummaryTable(List<ContractSummaryView> contracts);

    String formatDetailedReport(List<ContractSummaryView> contracts);

    String formatSingleContract(ContractSummaryView contract);
}
