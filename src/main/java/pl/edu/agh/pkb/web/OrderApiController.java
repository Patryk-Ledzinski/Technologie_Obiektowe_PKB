package pl.edu.agh.pkb.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.edu.agh.pkb.csv.CsvTransferSummary;
import pl.edu.agh.pkb.csv.DatabaseCsvExporter;
import pl.edu.agh.pkb.csv.DatabaseCsvImporter;
import pl.edu.agh.pkb.model.auth.Permission;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayType;
import pl.edu.agh.pkb.model.catalog.OfferingType;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.catalog.ServiceProvider;
import pl.edu.agh.pkb.model.contract.Charge;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.presentation.AccountingSummaryView;
import pl.edu.agh.pkb.presentation.ContractSummaryView;
import pl.edu.agh.pkb.presentation.ProviderOrderView;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.repository.HolidayRepository;
import pl.edu.agh.pkb.repository.PersonRepository;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;
import pl.edu.agh.pkb.security.AuthorizationService;
import pl.edu.agh.pkb.security.SecuredOrderService;
import pl.edu.agh.pkb.service.AccountingService;
import pl.edu.agh.pkb.service.PaymentStatus;
import pl.edu.agh.pkb.service.ServiceOrder;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * REST API backing the M2 web dashboard. All order, accounting, provider, and CSV
 * endpoints go through {@link SecuredOrderService} / {@link AuthorizationService}.
 */
@RestController
@RequestMapping("/api")
public class OrderApiController {

    private final SecuredOrderService securedOrders;
    private final AuthorizationService authorization;
    private final AccountingService accountingService;
    private final ContractRepository contractRepository;
    private final HolidayRepository holidayRepository;
    private final PersonRepository personRepository;
    private final ServiceProviderRepository providerRepository;
    private final DatabaseCsvExporter csvExporter;
    private final DatabaseCsvImporter csvImporter;
    private final Path exportDirectory;

    public OrderApiController(
            SecuredOrderService securedOrders,
            AuthorizationService authorization,
            AccountingService accountingService,
            ContractRepository contractRepository,
            HolidayRepository holidayRepository,
            PersonRepository personRepository,
            ServiceProviderRepository providerRepository,
            DatabaseCsvExporter csvExporter,
            DatabaseCsvImporter csvImporter,
            @Value("${pkb.csv.export-dir:exports}") String exportDirectory) {
        this.securedOrders = securedOrders;
        this.authorization = authorization;
        this.accountingService = accountingService;
        this.contractRepository = contractRepository;
        this.holidayRepository = holidayRepository;
        this.personRepository = personRepository;
        this.providerRepository = providerRepository;
        this.csvExporter = csvExporter;
        this.csvImporter = csvImporter;
        this.exportDirectory = Path.of(exportDirectory);
    }

    // ---- Orders ----

    @GetMapping("/orders")
    @Transactional(readOnly = true)
    public List<OrderDto> listOrders() {
        List<ContractSummaryView> summaries = securedOrders.viewAllOrders();
        Map<String, Contract> byNumber = contractRepository.findAll().stream()
                .collect(Collectors.toMap(Contract::getNumber, Function.identity()));

        return summaries.stream()
                .map(summary -> {
                    Contract contract = byNumber.get(summary.contractNumber());
                    return new OrderDto(
                            contract != null ? contract.getId() : null,
                            contract != null ? contract.getHoliday().getId() : null,
                            summary);
                })
                .toList();
    }

    @PostMapping("/orders")
    public ContractSummaryView createOrder(@RequestBody CreateOrderRequest request) {
        List<Long> participants = request.participantIds() != null ? request.participantIds() : List.of();
        List<ServiceOrder> services = request.serviceOrders() != null ? request.serviceOrders() : List.of();
        return securedOrders.createOrder(
                request.number(),
                request.clientId(),
                request.holidayId(),
                participants,
                services,
                request.dueDate());
    }

    @PostMapping("/orders/{id}/services")
    public ContractSummaryView addService(@PathVariable Long id, @RequestBody AddServiceRequest request) {
        return securedOrders.addServiceToOrder(
                id,
                new ServiceOrder(request.serviceId(), request.quantity(), request.serviceDate()),
                request.dueDate());
    }

    @PatchMapping("/orders/{id}/number")
    public ContractSummaryView renameOrder(@PathVariable Long id, @RequestBody RenameOrderRequest request) {
        return securedOrders.changeOrderNumber(id, request.number());
    }

    @PostMapping("/orders/{id}/cancel")
    public ContractSummaryView cancelOrder(@PathVariable Long id) {
        return securedOrders.cancelOrder(id);
    }

    // ---- Accounting ----

    @GetMapping("/accounting")
    @Transactional(readOnly = true)
    public List<AccountingOrderDto> listAccounting() {
        List<AccountingSummaryView> summaries = securedOrders.viewAccountingSummaries();
        Map<String, Contract> byNumber = contractRepository.findAll().stream()
                .collect(Collectors.toMap(Contract::getNumber, Function.identity()));

        return summaries.stream()
                .map(summary -> {
                    Contract contract = byNumber.get(summary.contractNumber());
                    List<ChargeDto> charges = contract == null
                            ? List.of()
                            : accountingService.getCharges(contract.getId()).stream()
                                    .sorted(Comparator.comparing(Charge::getDueDate).thenComparing(Charge::getId))
                                    .map(ch -> new ChargeDto(
                                            ch.getId(),
                                            ch.getAmount(),
                                            ch.getDueDate(),
                                            accountingService.getPaidAmount(ch.getId()),
                                            accountingService.getRemainingAmount(ch.getId()),
                                            accountingService.getPaymentStatus(ch.getId())))
                                    .toList();
                    return new AccountingOrderDto(
                            contract != null ? contract.getId() : null,
                            summary,
                            charges);
                })
                .toList();
    }

    @PostMapping("/accounting/charges/{chargeId}/payments")
    public PaymentResultDto recordPayment(@PathVariable Long chargeId, @RequestBody RecordPaymentRequest request) {
        PaymentStatus status = securedOrders.recordPayment(
                chargeId,
                request.amount(),
                request.paymentDate() != null ? request.paymentDate() : LocalDate.now(),
                request.method());
        return new PaymentResultDto(chargeId, status);
    }

    // ---- Providers ----

    @GetMapping("/providers")
    @Transactional(readOnly = true)
    public List<ProviderOptionDto> listProviders() {
        authorization.requireAuthenticated();
        return providerRepository.findAll().stream()
                .sorted(Comparator.comparing(ServiceProvider::getName))
                .map(p -> new ProviderOptionDto(p.getId(), p.getName(), p.getDescription()))
                .toList();
    }

    @GetMapping("/providers/my/orders")
    public List<ProviderOrderView> myProviderOrders() {
        return securedOrders.viewMyProviderOrders();
    }

    @GetMapping("/providers/{providerId}/orders")
    public List<ProviderOrderView> providerOrders(@PathVariable Long providerId) {
        return securedOrders.viewProviderOrders(providerId);
    }

    // ---- Reference catalog for forms ----

    @GetMapping("/catalog")
    @Transactional(readOnly = true)
    public CatalogDto catalog() {
        authorization.requireAuthenticated();
        List<PersonOptionDto> people = personRepository.findAll().stream()
                .sorted(Comparator.comparing(Person::getLastName).thenComparing(Person::getFirstName))
                .map(p -> new PersonOptionDto(p.getId(), p.getFirstName() + " " + p.getLastName()))
                .toList();

        List<HolidayOptionDto> holidays = holidayRepository.findAll().stream()
                .sorted(Comparator.comparing(Holiday::getName))
                .map(h -> new HolidayOptionDto(
                        h.getId(),
                        h.getName(),
                        h.getType(),
                        h.getPlace(),
                        h.getStartDate(),
                        h.getBasePricePerPerson(),
                        h.getWalletLimitPerPerson(),
                        h.getAgency().getName(),
                        h.getOfferings().stream()
                                .sorted(Comparator.comparing(o -> o.getOfferedService().getName()))
                                .map(o -> new OfferingOptionDto(
                                        o.getOfferedService().getId(),
                                        o.getOfferedService().getName(),
                                        o.getOfferedService().getPrice(),
                                        o.getOfferedService().getPricingType(),
                                        o.getOfferingType(),
                                        o.getOfferedService().getProvider().getName()))
                                .toList()))
                .toList();

        return new CatalogDto(people, holidays);
    }

    // ---- CSV ----

    @PostMapping("/csv/export")
    public CsvResponseDto exportCsv() {
        authorization.require(Permission.VIEW_ALL_ORDERS);
        CsvTransferSummary summary = csvExporter.exportAll(exportDirectory);
        return new CsvResponseDto(summary.directory().toAbsolutePath().toString(),
                summary.totalRows(), summary.rowCountsByFile());
    }

    @PostMapping("/csv/import")
    public CsvResponseDto importCsv() {
        authorization.require(Permission.EDIT_ALL_ORDERS);
        CsvTransferSummary summary = csvImporter.importAll(exportDirectory);
        return new CsvResponseDto(summary.directory().toAbsolutePath().toString(),
                summary.totalRows(), summary.rowCountsByFile());
    }

    // ---- DTO records ----

    public record OrderDto(Long id, Long holidayId, ContractSummaryView summary) {}
    public record CreateOrderRequest(String number, Long clientId, Long holidayId,
                                     List<Long> participantIds, List<ServiceOrder> serviceOrders,
                                     LocalDate dueDate) {}
    public record AddServiceRequest(Long serviceId, int quantity, LocalDate serviceDate, LocalDate dueDate) {}
    public record RenameOrderRequest(String number) {}
    public record ChargeDto(Long id, BigDecimal amount, LocalDate dueDate,
                            BigDecimal paidAmount, BigDecimal remainingAmount, PaymentStatus status) {}
    public record AccountingOrderDto(Long contractId, AccountingSummaryView summary, List<ChargeDto> charges) {}
    public record RecordPaymentRequest(BigDecimal amount, LocalDate paymentDate, String method) {}
    public record PaymentResultDto(Long chargeId, PaymentStatus paymentStatus) {}
    public record ProviderOptionDto(Long id, String name, String description) {}
    public record PersonOptionDto(Long id, String fullName) {}
    public record OfferingOptionDto(Long serviceId, String name, BigDecimal price,
                                    PricingType pricingType, OfferingType offeringType, String providerName) {}
    public record HolidayOptionDto(Long id, String name, HolidayType type, String place,
                                   LocalDate startDate, BigDecimal basePricePerPerson,
                                   BigDecimal walletLimitPerPerson, String agencyName,
                                   List<OfferingOptionDto> offerings) {}
    public record CatalogDto(List<PersonOptionDto> people, List<HolidayOptionDto> holidays) {}
    public record CsvResponseDto(String directory, int totalRows, Map<String, Integer> files) {}
}
