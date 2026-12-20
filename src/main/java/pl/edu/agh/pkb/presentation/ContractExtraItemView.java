package pl.edu.agh.pkb.presentation;

import pl.edu.agh.pkb.model.catalog.PricingType;

import java.math.BigDecimal;

/**
 * Immutable presentation view of a single optional service item selected on a contract.
 */
public record ContractExtraItemView(
        String serviceName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        PricingType pricingType) {
}
