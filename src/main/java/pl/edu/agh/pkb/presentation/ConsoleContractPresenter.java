package pl.edu.agh.pkb.presentation;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Console-oriented presenter rendering contract summaries as aligned tables
 * and readable per-contract reports.
 */
@Component
public class ConsoleContractPresenter implements ContractPresenter {

    private static final String CURRENCY = "PLN";

    @Override
    public String formatSummaryTable(List<ContractSummaryView> contracts) {
        if (contracts.isEmpty()) {
            return "Brak wprowadzonych umów.";
        }

        List<String> headers = List.of(
                "Numer umowy",
                "Oferta",
                "Typ",
                "Klient",
                "Współpasażerowie",
                "Status",
                "Kwota");

        List<List<String>> rows = new ArrayList<>(contracts.size());
        for (ContractSummaryView contract : contracts) {
            rows.add(List.of(
                    contract.contractNumber(),
                    contract.holidayName(),
                    contract.holidayType() != null ? contract.holidayType().name() : "-",
                    contract.clientFullName(),
                    formatCoTravelers(contract.coTravelers()),
                    contract.cancelled() ? "ANULOWANA" : "AKTYWNA",
                    formatMoney(contract.totalAmount())));
        }

        int[] widths = new int[headers.size()];
        for (int i = 0; i < headers.size(); i++) {
            widths[i] = headers.get(i).length();
        }
        for (List<String> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                widths[i] = Math.max(widths[i], row.get(i).length());
            }
        }

        String border = buildBorder(widths);
        StringBuilder sb = new StringBuilder();
        sb.append(border).append('\n');
        sb.append(buildRow(headers, widths, false)).append('\n');
        sb.append(border).append('\n');
        for (List<String> row : rows) {
            sb.append(buildRow(row, widths, true)).append('\n');
        }
        sb.append(border).append('\n');

        BigDecimal totalActiveValue = contracts.stream()
                .filter(c -> !c.cancelled())
                .map(ContractSummaryView::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long activeCount = contracts.stream().filter(c -> !c.cancelled()).count();

        sb.append(String.format(
                "Podsumowanie: %d umów (aktywne: %d, anulowane: %d) | Łączna wartość aktywnych umów: %s",
                contracts.size(),
                activeCount,
                contracts.size() - activeCount,
                formatMoney(totalActiveValue)));

        return sb.toString();
    }

    @Override
    public String formatDetailedReport(List<ContractSummaryView> contracts) {
        if (contracts.isEmpty()) {
            return "Brak wprowadzonych umów.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("=== PODSUMOWANIE WPROWADZONYCH UMÓW ===\n\n");
        sb.append(formatSummaryTable(contracts)).append("\n\n");
        sb.append("=== SZCZEGÓŁY UMÓW ===\n");
        for (int i = 0; i < contracts.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(formatSingleContract(contracts.get(i)));
        }
        return sb.toString();
    }

    @Override
    public String formatSingleContract(ContractSummaryView contract) {
        StringBuilder sb = new StringBuilder();
        sb.append("Umowa: ").append(contract.contractNumber())
                .append(" [").append(contract.cancelled() ? "ANULOWANA" : "AKTYWNA").append("]\n");
        sb.append("  Biuro podróży    : ").append(contract.agencyName()).append('\n');
        sb.append("  Oferta           : ").append(contract.holidayName())
                .append(" (").append(contract.holidayType() != null ? contract.holidayType() : "-")
                .append(", ").append(contract.location() != null ? contract.location() : "-")
                .append(", start: ").append(contract.startDate() != null ? contract.startDate() : "-")
                .append(")\n");
        sb.append("  Klient           : ").append(contract.clientFullName()).append('\n');
        sb.append("  Współpasażerowie : ").append(formatCoTravelers(contract.coTravelers()))
                .append(" (łącznie osób: ").append(contract.totalTravelerCount()).append(")\n");
        sb.append("  Cena bazowa      : ").append(formatMoney(contract.holidayBasePrice())).append('\n');

        if (contract.extraItems().isEmpty()) {
            sb.append("  Usługi dodatkowe : brak\n");
        } else {
            sb.append("  Usługi dodatkowe :\n");
            for (ContractExtraItemView item : contract.extraItems()) {
                sb.append("    - ").append(item.serviceName())
                        .append(" [dostawca: ").append(item.providerName())
                        .append(", termin: ").append(item.serviceDate() != null ? item.serviceDate() : "-")
                        .append("] x").append(item.quantity())
                        .append(" (").append(formatMoney(item.unitPrice()))
                        .append(", ").append(item.pricingType()).append(") = ")
                        .append(formatMoney(item.lineTotal())).append('\n');
            }
        }

        sb.append("  Kwota całkowita  : ").append(formatMoney(contract.totalAmount())).append('\n');
        if (contract.hasWallet()) {
            sb.append("  Portfel pasażera : wykorzystano ")
                    .append(formatMoney(contract.walletUsed()))
                    .append(" | pozostałe saldo ")
                    .append(formatMoney(contract.walletBalance()))
                    .append('\n');
        }
        sb.append("  Rozliczenie      : wpłacono ")
                .append(formatMoney(contract.paidAmount()))
                .append(" | pozostało ")
                .append(formatMoney(contract.remainingAmount()))
                .append('\n');
        return sb.toString();
    }

    private static String formatCoTravelers(List<String> coTravelers) {
        return coTravelers.isEmpty() ? "brak" : String.join(", ", coTravelers);
    }

    private static String formatMoney(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString() + " " + CURRENCY;
    }

    private static String buildBorder(int[] widths) {
        StringBuilder sb = new StringBuilder("+");
        for (int width : widths) {
            sb.append("-".repeat(width + 2)).append('+');
        }
        return sb.toString();
    }

    private static String buildRow(List<String> cells, int[] widths, boolean rightAlignLast) {
        StringBuilder sb = new StringBuilder("|");
        for (int i = 0; i < cells.size(); i++) {
            String cell = cells.get(i);
            int padding = widths[i] - cell.length();
            sb.append(' ');
            if (rightAlignLast && i == cells.size() - 1) {
                sb.append(" ".repeat(padding)).append(cell);
            } else {
                sb.append(cell).append(" ".repeat(padding));
            }
            sb.append(" |");
        }
        return sb.toString();
    }
}