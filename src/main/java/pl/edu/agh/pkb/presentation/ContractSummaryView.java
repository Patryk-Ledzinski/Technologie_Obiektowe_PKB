package pl.edu.agh.pkb.presentation;

import java.math.BigDecimal;
import java.util.List;

/**
 * Immutable presentation view representing a contract summary ready for rendering.
 */
public record ContractSummaryView(
        String contractNumber,
        String agencyName,
        String holidayName,
        String clientFullName,
        List<String> coTravelers,
        List<ContractExtraItemView> extraItems,
        BigDecimal holidayBasePrice,
        BigDecimal extrasTotal,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal remainingAmount,
        boolean cancelled) {

    public ContractSummaryView {
        coTravelers = List.copyOf(coTravelers);
        extraItems = List.copyOf(extraItems);
    }

    public int totalTravelerCount() {
        return 1 + coTravelers.size();
    }
}
