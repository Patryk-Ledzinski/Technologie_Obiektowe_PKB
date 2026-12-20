package pl.edu.agh.pkb.presentation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.contract.Charge;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.contract.ContractItem;
import pl.edu.agh.pkb.model.contract.Payment;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractRepository;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Loads contracts within a read-only transaction, maps them to immutable
 * presentation views, and delegates formatting to {@link ContractPresenter}.
 */
@Service
public class ContractPresentationService {

    private final ContractRepository contractRepository;
    private final ContractPresenter contractPresenter;

    public ContractPresentationService(
            ContractRepository contractRepository,
            ContractPresenter contractPresenter) {
        this.contractRepository = contractRepository;
        this.contractPresenter = contractPresenter;
    }

    @Transactional(readOnly = true)
    public List<ContractSummaryView> getAllContractSummaries() {
        return contractRepository.findAll().stream()
                .sorted(Comparator.comparing(Contract::getNumber))
                .map(this::toSummaryView)
                .toList();
    }

    @Transactional(readOnly = true)
    public ContractSummaryView getContractSummaryByNumber(String contractNumber) {
        Contract contract = contractRepository.findByNumber(contractNumber)
                .orElseThrow(() -> new NoSuchElementException("Contract not found: " + contractNumber));
        return toSummaryView(contract);
    }

    @Transactional(readOnly = true)
    public String renderSummaryTable() {
        return contractPresenter.formatSummaryTable(getAllContractSummaries());
    }

    @Transactional(readOnly = true)
    public String renderDetailedReport() {
        return contractPresenter.formatDetailedReport(getAllContractSummaries());
    }

    @Transactional(readOnly = true)
    public void printContractsSummary() {
        System.out.println(renderDetailedReport());
    }

    private ContractSummaryView toSummaryView(Contract contract) {
        String clientFullName = formatPersonName(contract.getClient());

        List<String> coTravelers = contract.getParticipants().stream()
                .sorted(Comparator.comparing(Person::getLastName).thenComparing(Person::getFirstName))
                .map(ContractPresentationService::formatPersonName)
                .toList();

        List<ContractExtraItemView> extraItems = contract.getItems().stream()
                .sorted(Comparator.comparing(item -> item.getOfferedService().getName()))
                .map(item -> new ContractExtraItemView(
                        item.getOfferedService().getName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getTotalPrice(),
                        item.getPricingType()))
                .toList();

        BigDecimal basePrice = contract.getHolidayTotalPrice();
        BigDecimal extrasTotal = contract.getItems().stream()
                .map(ContractItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAmount = basePrice.add(extrasTotal);

        BigDecimal paidAmount = contract.getCharges().stream()
                .flatMap(charge -> charge.getPayments().stream())
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remainingAmount = totalAmount.subtract(paidAmount).max(BigDecimal.ZERO);

        return new ContractSummaryView(
                contract.getNumber(),
                contract.getAgency().getName(),
                contract.getHoliday().getName(),
                clientFullName,
                coTravelers,
                extraItems,
                basePrice,
                extrasTotal,
                totalAmount,
                paidAmount,
                remainingAmount,
                contract.isCancelled());
    }

    private static String formatPersonName(Person person) {
        return person.getFirstName() + " " + person.getLastName();
    }
}
