package pl.edu.agh.pkb.presentation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.catalog.ServiceProvider;
import pl.edu.agh.pkb.model.contract.ContractItem;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractItemRepository;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;

import java.util.Comparator;
import java.util.List;

/**
 * Generates readable order reports for external service providers.
 */
@Service
public class ProviderReportService {

    private final ServiceProviderRepository serviceProviderRepository;
    private final ContractItemRepository contractItemRepository;

    public ProviderReportService(
            ServiceProviderRepository serviceProviderRepository,
            ContractItemRepository contractItemRepository) {
        this.serviceProviderRepository = serviceProviderRepository;
        this.contractItemRepository = contractItemRepository;
    }

    @Transactional(readOnly = true)
    public List<ProviderOrderView> getOrdersForProvider(Long providerId) {
        return contractItemRepository.findByOfferedService_Provider_IdOrderByServiceDateAsc(providerId).stream()
                .map(ProviderReportService::toOrderView)
                .toList();
    }

    @Transactional(readOnly = true)
    public String renderReportForProvider(ServiceProvider provider) {
        List<ProviderOrderView> orders = getOrdersForProvider(provider.getId());
        StringBuilder sb = new StringBuilder();
        sb.append("Dostawca: ").append(provider.getName()).append('\n');

        if (orders.isEmpty()) {
            sb.append("  Brak zamówień dla tego dostawcy.\n");
            return sb.toString();
        }

        for (ProviderOrderView order : orders) {
            sb.append("  - ")
                    .append(order.serviceDate() != null ? order.serviceDate() : "-")
                    .append(" | ").append(order.serviceName())
                    .append(" x").append(order.quantity())
                    .append(" (").append(order.pricingType()).append(")")
                    .append(" | klient: ").append(order.clientFullName())
                    .append(" [umowa: ").append(order.contractNumber())
                    .append(order.contractCancelled() ? ", ANULOWANA" : "")
                    .append("]\n");
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public String renderAllProviderReports() {
        List<ServiceProvider> providers = serviceProviderRepository.findAll().stream()
                .sorted(Comparator.comparing(ServiceProvider::getName))
                .toList();

        if (providers.isEmpty()) {
            return "=== RAPORTY DLA DOSTAWCÓW ===\nBrak zarejestrowanych dostawców.\n";
        }

        StringBuilder sb = new StringBuilder("=== RAPORTY ZAMÓWIEŃ DLA DOSTAWCÓW ===\n\n");
        for (int i = 0; i < providers.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(renderReportForProvider(providers.get(i)));
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public void printAllProviderReports() {
        System.out.println(renderAllProviderReports());
    }

    private static ProviderOrderView toOrderView(ContractItem item) {
        Person client = item.getContract().getClient();
        return new ProviderOrderView(
                item.getContract().getNumber(),
                client.getFirstName() + " " + client.getLastName(),
                item.getOfferedService().getName(),
                item.getQuantity(),
                item.getPricingType(),
                item.getServiceDate(),
                item.getContract().isCancelled());
    }
}