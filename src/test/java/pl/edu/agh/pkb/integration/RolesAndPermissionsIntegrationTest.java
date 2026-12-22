package pl.edu.agh.pkb.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.contract.Charge;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.presentation.ContractSummaryView;
import pl.edu.agh.pkb.presentation.ProviderOrderView;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;
import pl.edu.agh.pkb.security.AccessDeniedException;
import pl.edu.agh.pkb.security.AuthService;
import pl.edu.agh.pkb.security.AuthenticatedUser;
import pl.edu.agh.pkb.security.NotAuthenticatedException;
import pl.edu.agh.pkb.security.SecuredOrderService;
import pl.edu.agh.pkb.security.SecuritySeedRunner;
import pl.edu.agh.pkb.service.AccountingService;
import pl.edu.agh.pkb.service.PaymentStatus;
import pl.edu.agh.pkb.service.ServiceOrder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * M2 requirement: office edits everything, accounting only views (and registers payments),
 * providers see only their own orders. Runs against the seeded demo data.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:roles-it;DB_CLOSE_DELAY=-1",
        "spring.jpa.show-sql=false",
        "pkb.csv.demo.enabled=false",
        "pkb.security.demo.enabled=false"
})
@Transactional
class RolesAndPermissionsIntegrationTest {

    private static final String PASSWORD = SecuritySeedRunner.DEMO_PASSWORD;

    @Autowired
    private AuthService authService;
    @Autowired
    private SecuredOrderService orders;
    @Autowired
    private AccountingService accountingService;
    @Autowired
    private ContractRepository contractRepository;
    @Autowired
    private ServiceProviderRepository providerRepository;

    @BeforeEach
    void logOut() {
        authService.logout();
    }

    // ---- logging in and switching users ----

    @Test
    void loginWithCorrectPasswordSetsTheCurrentUser() {
        AuthenticatedUser user = authService.login("biuro", PASSWORD);

        assertEquals("OFFICE", user.roleName());
        assertEquals(user, authService.getCurrentUser().orElseThrow());
    }

    @Test
    void wrongPasswordAndUnknownUserAreRejectedAndDoNotLogAnyoneIn() {
        assertThrows(NotAuthenticatedException.class, () -> authService.login("biuro", "wrong"));
        assertThrows(NotAuthenticatedException.class, () -> authService.login("nobody", PASSWORD));
        assertTrue(authService.getCurrentUser().isEmpty());
    }

    @Test
    void failedLoginKeepsThePreviouslyLoggedInUser() {
        authService.login("biuro", PASSWORD);

        assertThrows(NotAuthenticatedException.class, () -> authService.login("ksiegowosc", "wrong"));

        assertEquals("biuro", authService.getCurrentUser().orElseThrow().username());
    }

    @Test
    void switchingUserChangesWhatIsAllowed() {
        authService.login("biuro", PASSWORD);
        assertEquals(2, orders.viewAllOrders().size());

        authService.switchUser("hotel");
        assertThrows(AccessDeniedException.class, () -> orders.viewAllOrders());

        authService.switchUser("ksiegowosc");
        assertEquals(2, orders.viewAllOrders().size());

        authService.logout();
        assertThrows(NotAuthenticatedException.class, () -> orders.viewAllOrders());
    }

    @Test
    void switchingToUnknownUserFails() {
        assertThrows(NotAuthenticatedException.class, () -> authService.switchUser("nobody"));
    }

    @Test
    void everyOperationRequiresALoggedInUser() {
        assertThrows(NotAuthenticatedException.class, () -> orders.viewAllOrders());
        assertThrows(NotAuthenticatedException.class, () -> orders.renderAccountingReport());
        assertThrows(NotAuthenticatedException.class, () -> orders.cancelOrder(1L));
        assertThrows(NotAuthenticatedException.class,
                () -> orders.recordPayment(1L, BigDecimal.ONE, LocalDate.now(), "CARD"));
        assertThrows(NotAuthenticatedException.class, () -> orders.viewMyProviderOrders());
    }

    // ---- office: sees and edits everything ----

    @Test
    void officeSeesAndEditsAllOrders() {
        authService.login("biuro", PASSWORD);
        Contract city = contractRepository.findByNumber("ST-2027-002").orElseThrow();

        assertEquals(2, orders.viewAllOrders().size());
        assertEquals("Jan Nowak", orders.viewOrder("ST-2027-002").clientFullName());

        ContractSummaryView renamed = orders.changeOrderNumber(city.getId(), "ST-2027-002-A");
        assertEquals("ST-2027-002-A", renamed.contractNumber());

        ContractSummaryView cancelled = orders.cancelOrder(city.getId());
        assertTrue(cancelled.cancelled());
        assertTrue(orders.viewOrder("ST-2027-002-A").cancelled());
    }

    @Test
    void officeDoesNotRegisterPayments() {
        authService.login("biuro", PASSWORD);
        Charge charge = firstChargeOf("ST-2027-002");

        assertThrows(AccessDeniedException.class,
                () -> orders.recordPayment(charge.getId(), BigDecimal.TEN, LocalDate.now(), "CARD"));
    }

    // ---- accounting: sees everything, edits no orders ----

    @Test
    void accountingSeesAllOrdersAndTheAccountingView() {
        authService.login("ksiegowosc", PASSWORD);

        assertEquals(2, orders.viewAllOrders().size());
        assertEquals(2, orders.viewAccountingSummaries().size());
        assertTrue(orders.renderAccountingReport().contains("NT-2027-001"));
    }

    @Test
    void accountingCannotEditOrders() {
        authService.login("ksiegowosc", PASSWORD);
        Contract city = contractRepository.findByNumber("ST-2027-002").orElseThrow();

        assertThrows(AccessDeniedException.class, () -> orders.cancelOrder(city.getId()));
        assertThrows(AccessDeniedException.class, () -> orders.changeOrderNumber(city.getId(), "X-1"));
        assertThrows(AccessDeniedException.class, () -> orders.addServiceToOrder(
                city.getId(), new ServiceOrder(1L, 1, LocalDate.now()), LocalDate.now()));
        assertThrows(AccessDeniedException.class, () -> orders.createOrder(
                "X-2", 1L, 1L, List.of(), List.of(), LocalDate.now()));

        assertFalse(contractRepository.findByNumber("ST-2027-002").orElseThrow().isCancelled());
        assertEquals("ST-2027-002", contractRepository.findById(city.getId()).orElseThrow().getNumber());
    }

    @Test
    void accountingRegistersPaymentsAndStatusFollows() {
        authService.login("ksiegowosc", PASSWORD);
        Charge charge = firstChargeOf("ST-2027-002");
        assertEquals(PaymentStatus.UNPAID, accountingService.getPaymentStatus(charge.getId()));

        assertEquals(PaymentStatus.PARTIALLY_PAID,
                orders.recordPayment(charge.getId(), new BigDecimal("1000.00"), LocalDate.now(), "TRANSFER"));
        assertEquals(PaymentStatus.PAID,
                orders.recordPayment(charge.getId(), new BigDecimal("920.00"), LocalDate.now(), "TRANSFER"));
        assertThrows(IllegalArgumentException.class,
                () -> orders.recordPayment(charge.getId(), new BigDecimal("0.01"), LocalDate.now(), "CARD"));
    }

    // ---- providers: only their own "who - what - when" list ----

    @Test
    void providerSeesOnlyOrdersOfItsOwnServices() {
        authService.login("lokalne", PASSWORD);
        List<ProviderOrderView> localOrders = orders.viewMyProviderOrders();

        assertEquals(2, localOrders.size());
        assertEquals(List.of("Museum pass", "Boat trip"),
                localOrders.stream().map(ProviderOrderView::serviceName).toList());
        assertEquals(LocalDate.of(2027, 5, 16), localOrders.get(0).serviceDate());
        assertEquals("Jan Nowak", localOrders.get(0).clientFullName());

        authService.switchUser("hotel");
        assertTrue(orders.viewMyProviderOrders().isEmpty());
    }

    @Test
    void providerCannotSeeOtherProvidersOrClientOrAccountingData() {
        Long localProviderId = providerRepository.findByNameIgnoreCase("Lokalne firmy").orElseThrow().getId();
        authService.login("hotel", PASSWORD);

        assertThrows(AccessDeniedException.class, () -> orders.viewProviderOrders(localProviderId));
        assertThrows(AccessDeniedException.class, () -> orders.renderProviderReport(localProviderId));
        assertThrows(AccessDeniedException.class, () -> orders.viewAllOrders());
        assertThrows(AccessDeniedException.class, () -> orders.viewOrder("NT-2027-001"));
        assertThrows(AccessDeniedException.class, () -> orders.renderAccountingReport());
        assertThrows(AccessDeniedException.class, () -> orders.cancelOrder(1L));
        assertThrows(AccessDeniedException.class,
                () -> orders.recordPayment(1L, BigDecimal.TEN, LocalDate.now(), "CARD"));
    }

    @Test
    void providerMayOpenItsOwnReportById() {
        Long localProviderId = providerRepository.findByNameIgnoreCase("Lokalne firmy").orElseThrow().getId();
        authService.login("lokalne", PASSWORD);

        assertEquals(2, orders.viewProviderOrders(localProviderId).size());
        assertTrue(orders.renderMyProviderReport().contains("Boat trip"));
    }

    @Test
    void staffMaySeeAnyProviderReport() {
        Long localProviderId = providerRepository.findByNameIgnoreCase("Lokalne firmy").orElseThrow().getId();

        authService.login("biuro", PASSWORD);
        assertEquals(2, orders.viewProviderOrders(localProviderId).size());

        authService.switchUser("ksiegowosc");
        assertEquals(2, orders.viewProviderOrders(localProviderId).size());
    }

    @Test
    void staffAccountsHaveNoOwnProviderReport() {
        authService.login("biuro", PASSWORD);

        assertThrows(AccessDeniedException.class, () -> orders.viewMyProviderOrders());
    }

    // ---- admin ----

    @Test
    void adminCanDoEverything() {
        authService.login("admin", PASSWORD);
        Charge charge = firstChargeOf("ST-2027-002");

        assertEquals(2, orders.viewAllOrders().size());
        assertEquals(PaymentStatus.PARTIALLY_PAID,
                orders.recordPayment(charge.getId(), BigDecimal.TEN, LocalDate.now(), "CARD"));
        assertTrue(orders.cancelOrder(charge.getContract().getId()).cancelled());
    }

    private Charge firstChargeOf(String contractNumber) {
        Contract contract = contractRepository.findByNumber(contractNumber).orElseThrow();
        return accountingService.getCharges(contract.getId()).get(0);
    }
}
