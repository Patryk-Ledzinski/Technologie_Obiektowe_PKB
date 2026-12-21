package pl.edu.agh.pkb.presentation;

import pl.edu.agh.pkb.model.catalog.HolidayType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Immutable presentation view representing a contract summary ready for rendering.
 */
public record ContractSummaryView(
        String contractNumber,
        String agencyName,
        String holidayName,
        HolidayType holidayType,
        String location,
        LocalDate startDate,
        String clientFullName,
        List<String> coTravelers,
        List<ContractExtraItemView> extraItems,
        BigDecimal holidayBasePrice,
        BigDecimal extrasTotal,
        BigDecimal totalAmount,
        BigDecimal walletUsed,
        BigDecimal walletBalance,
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

    public boolean hasWallet() {
        return walletUsed != null && walletBalance != null;
    }
}