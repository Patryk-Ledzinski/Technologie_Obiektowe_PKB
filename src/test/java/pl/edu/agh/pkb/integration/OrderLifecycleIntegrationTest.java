package pl.edu.agh.pkb.integration;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.auth.Role;
import pl.edu.agh.pkb.model.auth.User;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayType;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.OfferingType;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.catalog.ServiceProvider;
import pl.edu.agh.pkb.model.contract.Charge;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.presentation.AccountingSummaryView;
import pl.edu.agh.pkb.presentation.ContractSummaryView;
import pl.edu.agh.pkb.presentation.ProviderOrderView;
import pl.edu.agh.pkb.repository.RoleRepository;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;
import pl.edu.agh.pkb.repository.TravelAgencyRepository;
import pl.edu.agh.pkb.repository.UserRepository;
import pl.edu.agh.pkb.security.AuthService;
import pl.edu.agh.pkb.security.PasswordHasher;
import pl.edu.agh.pkb.security.SecuredOrderService;
import pl.edu.agh.pkb.security.SecuritySeedRunner;
import pl.edu.agh.pkb.service.AccountingService;
import pl.edu.agh.pkb.service.ContractService;
import pl.edu.agh.pkb.service.HolidayService;
import pl.edu.agh.pkb.service.OfferedServiceService;
import pl.edu.agh.pkb.service.PaymentStatus;
import pl.edu.agh.pkb.service.PersonService;
import pl.edu.agh.pkb.service.ServiceOrder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end scenarios across services, wallet, accounting, presentation and permissions
 * (M1 contract rules plus the M2 extensions).
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:lifecycle-it;DB_CLOSE_DELAY=-1",
        "spring.jpa.show-sql=false",
        "pkb.csv.demo.enabled=false",
        "pkb.security.demo.enabled=false"
})
@Transactional
class OrderLifecycleIntegrationTest {

    private static final LocalDate DUE = LocalDate.of(2027, 1, 31);
    private static final LocalDate TRIP_START = LocalDate.of(2027, 8, 1);

    @Autowired private AuthService authService;
    @Autowired private SecuredOrderService orders;
    @Autowired private ContractService contractService;
    @Autowired private HolidayService holidayService;
    @Autowired private OfferedServiceService offeredServiceService;
    @Autowired private PersonService personService;
    @Autowired private AccountingService accountingService;
    @Autowired private TravelAgencyRepository agencyRepository;
    @Autowired private ServiceProviderRepository providerRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EntityManager entityManager;

    private TravelAgency agency;
    private Person client;
    private Person companion;

    @BeforeEach
    void setUp() {
        authService.logout();
        agency = agencyRepository.findByNameIgnoreCase("North Travel").orElseThrow();
        client = personService.create(new Person("Ewa", "Lis"));
        companion = personService.create(new Person("Adam", "Lis"));
    }

    // ---- M1: the original sample contract still works ----

    @Test
    void m1SampleContractStillHasItsOriginalTotalsAndTravelers() {
        authService.login("biuro", SecuritySeedRunner.DEMO_PASSWORD);

        ContractSummaryView family = orders.viewOrder("NT-2027-001");

        assertEquals(3, family.totalTravelerCount());
        assertEquals(List.of("Maja Kowalska", "Piotr Kowalski"), family.coTravelers());
        assertEquals(0, new BigDecimal("8400.00").compareTo(family.holidayBasePrice()));
        assertEquals(0, new BigDecimal("1050.00").compareTo(family.extrasTotal()));
        assertEquals(0, new BigDecimal("9450.00").compareTo(family.totalAmount()));
        assertEquals(0, new BigDecimal("1500.00").compareTo(family.paidAmount()));
    }

    // ---- M2: cruise with a passenger wallet ----

    @Test
    void cruiseOrderUsesThePassengerWalletAndTheAccountingViewMatches() {
        Holiday cruise = holidayService.create("IT Cruise", "Cruise", TRIP_START, "Baltic Sea",
                HolidayType.CRUISE, new BigDecimal("1000.00"), new BigDecimal("400.00"), agency.getId());
        OfferedService massage = offering(cruise, "IT Massage", "SPA-IT", "300.00",
                PricingType.PER_PERSON, OfferingType.OPTIONAL_PAID);
        OfferedService excursion = offering(cruise, "IT Excursion", "Tours-IT", "500.00",
                PricingType.PER_PERSON, OfferingType.OPTIONAL_PAID);
        resetPersistenceContext();

        authService.login("biuro", SecuritySeedRunner.DEMO_PASSWORD);
        ContractSummaryView created = orders.createOrder("IT-001", client.getId(), cruise.getId(),
                List.of(companion.getId()),
                List.of(new ServiceOrder(massage.getId(), 2, TRIP_START.plusDays(1))), DUE);

        // 2 travelers: base 2 x 1000, massage 2 x 300 = 600, wallet 2 x 400 = 800 (600 used)
        assertEquals(0, new BigDecimal("2600.00").compareTo(created.totalAmount()));
        assertEquals(0, new BigDecimal("600.00").compareTo(created.walletUsed()));
        assertEquals(0, new BigDecimal("200.00").compareTo(created.walletBalance()));

        ContractSummaryView extended = orders.addServiceToOrder(contractId("IT-001"),
                new ServiceOrder(excursion.getId(), 2, TRIP_START.plusDays(2)), DUE);

        // excursion 2 x 500 = 1000: the remaining 200 comes from the wallet, 800 is paid extra
        assertEquals(0, new BigDecimal("3600.00").compareTo(extended.totalAmount()));
        assertEquals(0, new BigDecimal("800.00").compareTo(extended.walletUsed()));
        assertEquals(0, BigDecimal.ZERO.compareTo(extended.walletBalance()));

        List<Charge> charges = accountingService.getCharges(contractId("IT-001"));
        assertEquals(2, charges.size());
        assertEquals(0, new BigDecimal("2000.00").compareTo(charges.get(0).getAmount()));
        assertEquals(0, new BigDecimal("800.00").compareTo(charges.get(1).getAmount()));

        authService.switchUser("ksiegowosc");
        AccountingSummaryView accounting = orders.viewAccountingSummaries().stream()
                .filter(row -> row.contractNumber().equals("IT-001")).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("3600.00").compareTo(accounting.totalContractValue()));
        assertEquals(0, new BigDecimal("2800.00").compareTo(accounting.amountDueAfterWallet()));
        assertEquals(0, new BigDecimal("2800.00").compareTo(accounting.remainingToPay()));
        assertEquals("NIEOPŁACONA", accounting.paymentStatus());

        Charge first = charges.get(0);
        assertEquals(PaymentStatus.PARTIALLY_PAID,
                orders.recordPayment(first.getId(), new BigDecimal("500.00"), LocalDate.now(), "CARD"));
        assertEquals(PaymentStatus.PAID,
                orders.recordPayment(first.getId(), new BigDecimal("1500.00"), LocalDate.now(), "CARD"));
        assertEquals(0, new BigDecimal("800.00").compareTo(
                orders.viewOrder("IT-001").remainingAmount()));
    }

    @Test
    void eachProviderSeesOnlyItsOwnPartOfTheOrder() {
        Holiday cruise = holidayService.create("IT Cruise 2", "Cruise", TRIP_START, "Baltic Sea",
                HolidayType.CRUISE, new BigDecimal("1000.00"), new BigDecimal("400.00"), agency.getId());
        OfferedService massage = offering(cruise, "IT Massage 2", "SPA-IT", "300.00",
                PricingType.PER_PERSON, OfferingType.OPTIONAL_PAID);
        OfferedService excursion = offering(cruise, "IT Excursion 2", "Tours-IT", "500.00",
                PricingType.PER_PERSON, OfferingType.OPTIONAL_PAID);
        providerAccount("spa-it", "SPA-IT");
        providerAccount("tours-it", "Tours-IT");
        resetPersistenceContext();

        authService.login("biuro", SecuritySeedRunner.DEMO_PASSWORD);
        orders.createOrder("IT-002", client.getId(), cruise.getId(), List.of(),
                List.of(new ServiceOrder(massage.getId(), 1, TRIP_START.plusDays(1)),
                        new ServiceOrder(excursion.getId(), 1, TRIP_START.plusDays(3))), DUE);

        authService.login("spa-it", SecuritySeedRunner.DEMO_PASSWORD);
        List<ProviderOrderView> spa = orders.viewMyProviderOrders();
        assertEquals(1, spa.size());
        assertEquals("IT Massage 2", spa.get(0).serviceName());
        assertEquals("Ewa Lis", spa.get(0).clientFullName());
        assertEquals("IT-002", spa.get(0).contractNumber());
        assertEquals(TRIP_START.plusDays(1), spa.get(0).serviceDate());

        authService.login("tours-it", SecuritySeedRunner.DEMO_PASSWORD);
        List<ProviderOrderView> tours = orders.viewMyProviderOrders();
        assertEquals(1, tours.size());
        assertEquals("IT Excursion 2", tours.get(0).serviceName());
    }

    // ---- M2: dynamic packaging and cancelled orders ----

    @Test
    void dynamicHolidayNeedsAtLeastOneSelectableService() {
        Holiday dynamic = holidayService.create("IT Dynamic", "Own package", TRIP_START, "Rome",
                HolidayType.DYNAMIC, new BigDecimal("600.00"), agency.getId());
        OfferedService flight = offering(dynamic, "IT Flight", "Airline-IT", "450.00",
                PricingType.PER_PERSON, OfferingType.SELECTABLE);
        resetPersistenceContext();

        authService.login("biuro", SecuritySeedRunner.DEMO_PASSWORD);
        assertThrows(IllegalArgumentException.class, () -> orders.createOrder(
                "IT-003", client.getId(), dynamic.getId(), List.of(), List.of(), DUE));

        ContractSummaryView created = orders.createOrder("IT-003", client.getId(), dynamic.getId(),
                List.of(), List.of(new ServiceOrder(flight.getId(), 1, TRIP_START)), DUE);

        assertEquals(HolidayType.DYNAMIC, created.holidayType());
        assertEquals(0, new BigDecimal("1050.00").compareTo(created.totalAmount()));
    }

    @Test
    void cancelledOrderStaysVisibleButCannotBePaidOrExtended() {
        authService.login("biuro", SecuritySeedRunner.DEMO_PASSWORD);
        Long contractId = contractId("ST-2027-002");
        Long chargeId = accountingService.getCharges(contractId).get(0).getId();

        assertTrue(orders.cancelOrder(contractId).cancelled());

        authService.switchUser("ksiegowosc");
        assertTrue(orders.viewOrder("ST-2027-002").cancelled());
        assertThrows(IllegalStateException.class,
                () -> orders.recordPayment(chargeId, BigDecimal.TEN, LocalDate.now(), "CARD"));

        authService.switchUser("biuro");
        assertThrows(IllegalStateException.class, () -> orders.addServiceToOrder(
                contractId, new ServiceOrder(1L, 1, LocalDate.now()), DUE));

        authService.switchUser("lokalne");
        assertTrue(orders.viewMyProviderOrders().stream()
                .anyMatch(o -> o.contractNumber().equals("ST-2027-002") && o.contractCancelled()));
    }

    // ---- helpers ----

    private OfferedService offering(Holiday holiday, String serviceName, String providerName,
                                    String price, PricingType pricingType, OfferingType type) {
        ServiceProvider provider = providerRepository.findByNameIgnoreCase(providerName)
                .orElseGet(() -> providerRepository.save(new ServiceProvider(providerName, "IT provider")));
        OfferedService service = offeredServiceService.create(
                new OfferedService(serviceName, "IT service", new BigDecimal(price), pricingType, provider));
        holidayService.assignService(holiday.getId(), service.getId(), type);
        return service;
    }

    private void providerAccount(String username, String providerName) {
        Role role = roleRepository.findByNameIgnoreCase(SecuritySeedRunner.ROLE_PROVIDER).orElseThrow();
        ServiceProvider provider = providerRepository.findByNameIgnoreCase(providerName).orElseThrow();
        userRepository.save(new User(username, PasswordHasher.hash(SecuritySeedRunner.DEMO_PASSWORD), role, provider));
    }

    private Long contractId(String number) {
        return contractService.getAll().stream()
                .filter(c -> c.getNumber().equals(number))
                .findFirst().orElseThrow().getId();
    }

    /** Offerings are loaded lazily from the holiday, so make the persistence context re-read them. */
    private void resetPersistenceContext() {
        entityManager.flush();
        entityManager.clear();
    }
}
