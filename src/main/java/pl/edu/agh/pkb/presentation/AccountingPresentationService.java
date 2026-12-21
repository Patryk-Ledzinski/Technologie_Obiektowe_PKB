package pl.edu.agh.pkb.presentation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Builds and renders the accounting overview reusing contract summaries.
 */
@Service
public class AccountingPresentationService {

    private static final String CURRENCY = "PLN";

    private final ContractPresentationService contractPresentationService;

    public AccountingPresentationService(ContractPresentationService contractPresentationService) {
        this.contractPresentationService = contractPresentationService;
    }

    @Transactional(readOnly = true)
    public List<AccountingSummaryView> getAccountingSummaries() {
        return contractPresentationService.getAllContractSummaries().stream()
                .map(this::toAccountingView)
                .toList();
    }

    @Transactional(readOnly = true)
    public String renderAccountingReport() {
        List<AccountingSummaryView> rows = getAccountingSummaries();
        if (rows.isEmpty()) {
            return "=== WIDOK KSIĘGOWOŚCI ===\nBrak umów do rozliczenia.\n";
        }

        StringBuilder sb = new StringBuilder("=== WIDOK KSIĘGOWOŚCI ===\n");
        for (AccountingSummaryView row : rows) {
            sb.append(String.format(
                    "Umowa %-12s | Klient: %-20s | Wartość: %10s | Portfel: %10s | Należność: %10s | Wpłacono: %10s | Do zapłaty: %10s | %s%s\n",
                    row.contractNumber(),
                    row.clientFullName(),
                    formatMoney(row.totalContractValue()),
                    formatMoney(row.walletUsed()),
                    formatMoney(row.amountDueAfterWallet()),
                    formatMoney(row.paidAmount()),
                    formatMoney(row.remainingToPay()),
                    row.paymentStatus(),
                    row.cancelled() ? " [ANULOWANA]" : ""));
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public void printAccountingReport() {
        System.out.println(renderAccountingReport());
    }

    private AccountingSummaryView toAccountingView(ContractSummaryView summary) {
        BigDecimal walletUsed = summary.walletUsed() != null ? summary.walletUsed() : BigDecimal.ZERO;
        BigDecimal amountDue = summary.totalAmount().subtract(walletUsed).max(BigDecimal.ZERO);
        BigDecimal paid = summary.paidAmount();
        BigDecimal remaining = amountDue.subtract(paid).max(BigDecimal.ZERO);

        return new AccountingSummaryView(
                summary.contractNumber(),
                summary.clientFullName(),
                summary.totalAmount(),
                walletUsed,
                amountDue,
                paid,
                remaining,
                resolvePaymentStatus(amountDue, paid),
                summary.cancelled());
    }

    // TODO: docelowo dać do jakiegoś AccountingService
    private static String resolvePaymentStatus(BigDecimal amountDue, BigDecimal paidAmount) {
        if (amountDue.compareTo(BigDecimal.ZERO) == 0 || paidAmount.compareTo(amountDue) >= 0) {
            return "OPŁACONA";
        }
        if (paidAmount.compareTo(BigDecimal.ZERO) == 0) {
            return "NIEOPŁACONA";
        }
        return "CZĘŚCIOWO OPŁACONA";
    }

    private static String formatMoney(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString() + " " + CURRENCY;
    }
}