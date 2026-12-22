package pl.edu.agh.pkb.security;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.auth.Permission;
import pl.edu.agh.pkb.model.catalog.ServiceProvider;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.presentation.AccountingPresentationService;
import pl.edu.agh.pkb.presentation.AccountingSummaryView;
import pl.edu.agh.pkb.presentation.ContractPresentationService;
import pl.edu.agh.pkb.presentation.ContractSummaryView;
import pl.edu.agh.pkb.presentation.ProviderOrderView;
import pl.edu.agh.pkb.presentation.ProviderReportService;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;
import pl.edu.agh.pkb.service.AccountingService;
import pl.edu.agh.pkb.service.ContractService;
import pl.edu.agh.pkb.service.PaymentStatus;
import pl.edu.agh.pkb.service.ServiceOrder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Permission-checked entry point to the order related functionality of M1 and M2.
 * Every method first checks the current user's permissions and then delegates to the
 * existing services, so the business logic itself stays unaware of roles.
 *
 * <ul>
 *   <li>office ({@link Permission#VIEW_ALL_ORDERS} + {@link Permission#EDIT_ALL_ORDERS}):
 *       sees and edits every order;</li>
 *   <li>accounting ({@link Permission#VIEW_ALL_ORDERS} + {@link Permission#MANAGE_PAYMENTS}):
 *       sees every order, cannot edit orders, registers payments;</li>
 *   <li>provider ({@link Permission#VIEW_PROVIDER_ORDERS}): sees only the simple
 *       "who - what - when" list of orders concerning its own services.</li>
 * </ul>
 */
@Service
public class SecuredOrderService {

    private final AuthorizationService authorization;
    private final ContractService contractService;
    private final ContractPresentationService contractPresentationService;
    private final AccountingPresentationService accountingPresentationService;
    private final AccountingService accountingService;
    private final ProviderReportService providerReportService;
    private final ServiceProviderRepository serviceProviderRepository;

    public SecuredOrderService(
            AuthorizationService authorization,
            ContractService contractService,
            ContractPresentationService contractPresentationService,
            AccountingPresentationService accountingPresentationService,
            AccountingService accountingService,
            ProviderReportService providerReportService,
            ServiceProviderRepository serviceProviderRepository) {
        this.authorization = authorization;
        this.contractService = contractService;
        this.contractPresentationService = contractPresentationService;
        this.accountingPresentationService = accountingPresentationService;
        this.accountingService = accountingService;
        this.providerReportService = providerReportService;
        this.serviceProviderRepository = serviceProviderRepository;
    }

    // ---- reading orders: office, accounting ----

    @Transactional(readOnly = true)
    public List<ContractSummaryView> viewAllOrders() {
        authorization.require(Permission.VIEW_ALL_ORDERS);
        return contractPresentationService.getAllContractSummaries();
    }

    @Transactional(readOnly = true)
    public ContractSummaryView viewOrder(String contractNumber) {
        authorization.require(Permission.VIEW_ALL_ORDERS);
        return contractPresentationService.getContractSummaryByNumber(contractNumber);
    }

    @Transactional(readOnly = true)
    public List<AccountingSummaryView> viewAccountingSummaries() {
        authorization.require(Permission.VIEW_ALL_ORDERS);
        return accountingPresentationService.getAccountingSummaries();
    }

    @Transactional(readOnly = true)
    public String renderAccountingReport() {
        authorization.require(Permission.VIEW_ALL_ORDERS);
        return accountingPresentationService.renderAccountingReport();
    }

    // ---- editing orders: office only ----

    @Transactional
    public ContractSummaryView createOrder(
            String number, Long clientId, Long holidayId,
            List<Long> participantIds, List<ServiceOrder> serviceOrders,
            LocalDate dueDate) {
        authorization.require(Permission.EDIT_ALL_ORDERS);
        Contract contract = contractService.create(
                number, clientId, holidayId, participantIds, serviceOrders, dueDate);
        return contractPresentationService.getContractSummaryByNumber(contract.getNumber());
    }

    @Transactional
    public ContractSummaryView addServiceToOrder(Long contractId, ServiceOrder order, LocalDate dueDate) {
        authorization.require(Permission.EDIT_ALL_ORDERS);
        Contract contract = contractService.addService(contractId, order, dueDate);
        return contractPresentationService.getContractSummaryByNumber(contract.getNumber());
    }

    @Transactional
    public ContractSummaryView changeOrderNumber(Long contractId, String newNumber) {
        authorization.require(Permission.EDIT_ALL_ORDERS);
        Contract contract = contractService.update(contractId, newNumber);
        return contractPresentationService.getContractSummaryByNumber(contract.getNumber());
    }

    @Transactional
    public ContractSummaryView cancelOrder(Long contractId) {
        authorization.require(Permission.EDIT_ALL_ORDERS);
        Contract contract = contractService.cancel(contractId);
        return contractPresentationService.getContractSummaryByNumber(contract.getNumber());
    }

    // ---- payments: accounting ----

    @Transactional
    public PaymentStatus recordPayment(
            Long chargeId, BigDecimal amount, LocalDate paymentDate, String method) {
        authorization.require(Permission.MANAGE_PAYMENTS);
        accountingService.recordPayment(chargeId, amount, paymentDate, method);
        return accountingService.getPaymentStatus(chargeId);
    }

    // ---- provider reports: providers (own data only) and office/accounting (any provider) ----

    /** Orders of the provider the current user works for. */
    @Transactional(readOnly = true)
    public List<ProviderOrderView> viewMyProviderOrders() {
        AuthenticatedUser user = authorization.require(Permission.VIEW_PROVIDER_ORDERS);
        return providerReportService.getOrdersForProvider(requireOwnProvider(user));
    }

    @Transactional(readOnly = true)
    public String renderMyProviderReport() {
        AuthenticatedUser user = authorization.require(Permission.VIEW_PROVIDER_ORDERS);
        return renderProviderReport(requireOwnProvider(user));
    }

    /** Orders of an arbitrary provider: allowed for staff who see all orders, or for that provider itself. */
    @Transactional(readOnly = true)
    public List<ProviderOrderView> viewProviderOrders(Long providerId) {
        checkProviderAccess(providerId);
        return providerReportService.getOrdersForProvider(providerId);
    }

    @Transactional(readOnly = true)
    public String renderProviderReport(Long providerId) {
        checkProviderAccess(providerId);
        ServiceProvider provider = serviceProviderRepository.findById(providerId)
                .orElseThrow(() -> new NoSuchElementException("Service provider not found: " + providerId));
        return providerReportService.renderReportForProvider(provider);
    }

    private void checkProviderAccess(Long providerId) {
        AuthenticatedUser user = authorization.requireAuthenticated();
        if (authorization.hasPermission(Permission.VIEW_ALL_ORDERS)) {
            return;
        }
        if (authorization.hasPermission(Permission.VIEW_PROVIDER_ORDERS)
                && providerId != null && providerId.equals(user.providerId())) {
            return;
        }
        throw new AccessDeniedException("User '" + user.username()
                + "' may not view orders of provider " + providerId);
    }

    private static Long requireOwnProvider(AuthenticatedUser user) {
        if (user.providerId() == null) {
            throw new AccessDeniedException("User '" + user.username()
                    + "' is not assigned to any service provider");
        }
        return user.providerId();
    }
}
