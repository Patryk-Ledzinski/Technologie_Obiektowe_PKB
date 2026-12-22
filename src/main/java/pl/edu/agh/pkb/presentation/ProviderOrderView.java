package pl.edu.agh.pkb.presentation;

import pl.edu.agh.pkb.model.catalog.PricingType;

import java.time.LocalDate;

/**
 * Immutable presentation view of a single service order assigned to a provider
 * ("who ordered what and for when").
 */
public record ProviderOrderView(
        String contractNumber,
        String clientFullName,
        String serviceName,
        int quantity,
        PricingType pricingType,
        LocalDate serviceDate,
        boolean contractCancelled) {
}