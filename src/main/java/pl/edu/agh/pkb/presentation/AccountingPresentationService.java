package pl.edu.agh.pkb.presentation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.service.AccountingService;
import pl.edu.agh.pkb.service.PaymentStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * Builds and renders the accounting overview using {@link AccountingService}
 * and {@link ContractPresentationService}.
 */
@Service
public class AccountingPresentationService {

    private static final String CURRENCY = "PLN";

    private final ContractRepository contractRepository;
    private final ContractPresentationService contractPresentationService;
    private final AccountingService accountingService;

    public AccountingPresentationService(
            ContractRepository contractRepository,
            ContractPresentationService contractPresentationService,
            AccountingService accountingService) {
        this.contractRepository = contractRepository;
        this.contractPresentationService = contractPresentationService;
        this.accountingService = accountingService;
    }

    @Transactional(readOnly = true)
    public List<AccountingSummaryView> getAccountingSummaries() {
        return contractRepository.findAll().stream()
                .sorted(Comparator.comparing(Contract::getNumber))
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

    private AccountingSummaryView toAccountingView(Contract contract) {
        ContractSummaryView contractSummary = contractPresentationService.getContractSummaryByNumber(contract.getNumber());
        AccountingService.AccountingSummary accountingSummary = accountingService.getContractSummary(contract.getId());

        BigDecimal walletUsed = contractSummary.walletUsed() != null ? contractSummary.walletUsed() : BigDecimal.ZERO;

        return new AccountingSummaryView(
                contractSummary.contractNumber(),
                contractSummary.clientFullName(),
                contractSummary.totalAmount(),
                walletUsed,
                accountingSummary.amountDue(),
                accountingSummary.paidAmount(),
                accountingSummary.remainingAmount(),
                formatPaymentStatus(accountingSummary.paymentStatus()),
                contractSummary.cancelled());
    }

    private static String formatPaymentStatus(PaymentStatus status) {
        return switch (status) {
            case PAID -> "OPŁACONA";
            case UNPAID -> "NIEOPŁACONA";
            case PARTIALLY_PAID -> "CZĘŚCIOWO OPŁACONA";
        };
    }

    private static String formatMoney(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString() + " " + CURRENCY;
    }
}