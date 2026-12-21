package pl.edu.agh.pkb.presentation;

import java.math.BigDecimal;

/**
 * Immutable financial summary view of a contract for accounting purposes.
 */
public record AccountingSummaryView(
        String contractNumber,
        String clientFullName,
        BigDecimal totalContractValue,
        BigDecimal walletUsed,
        BigDecimal amountDueAfterWallet,
        BigDecimal paidAmount,
        BigDecimal remainingToPay,
        String paymentStatus,
        boolean cancelled) {
}