package pl.edu.agh.pkb.presentation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.*;
import pl.edu.agh.pkb.model.common.BaseEntity;
import pl.edu.agh.pkb.model.contract.*;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.repository.ContractWalletRepository;
import pl.edu.agh.pkb.repository.WalletTransactionRepository;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContractPresentationServiceTest {

    private static final LocalDate START = LocalDate.of(2027, 6, 1);

    @Mock
    private ContractRepository contractRepository;
    @Mock
    private ContractWalletRepository contractWalletRepository;
    @Mock
    private WalletTransactionRepository walletTransactionRepository;
    @Mock
    private ContractPresenter contractPresenter;

    @InjectMocks
    private ContractPresentationService contractPresentationService;

    private static void setId(BaseEntity entity, Long id) {
        try {
            Field idField = BaseEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set id", e);
        }
    }

    private Holiday holiday(TravelAgency agency, String name, String price) {
        return new Holiday(name, "Sun", START, "Crete", HolidayType.ALL_INCLUSIVE, new BigDecimal(price), agency);
    }

    private Contract sampleContract() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska");
        Person p1 = new Person("Piotr", "Kowalski");
        Person p2 = new Person("Maja", "Kowalska");
        Holiday holiday = holiday(agency, "Greece by the Sea", "2800.00");
        OfferedService boatTrip = new OfferedService("Boat trip", "Trip", new BigDecimal("350.00"),
                PricingType.PER_PERSON, new ServiceProvider("Blue Boats", "d"));
        Contract contract = new Contract("NT-2027-001", agency, client, holiday);
        setId(contract, 1L);
        contract.getParticipants().addAll(List.of(p1, p2));
        contract.getItems().add(new ContractItem(contract, boatTrip, new BigDecimal("350.00"),
                PricingType.PER_PERSON, 3, LocalDate.of(2027, 6, 3)));
        Charge deposit = new Charge(contract, new BigDecimal("3000.00"), LocalDate.of(2026, 12, 20));
        deposit.getPayments().add(new Payment(deposit, new BigDecimal("1500.00"), LocalDate.of(2026, 12, 5), "CARD"));
        contract.getCharges().add(deposit);
        return contract;
    }

    @Test
    void getContractSummaryByNumberShouldMapTotalsParticipantsAndPayments() {
        Contract contract = sampleContract();
        when(contractRepository.findByNumber("NT-2027-001")).thenReturn(Optional.of(contract));
        when(contractWalletRepository.findByContractId(1L)).thenReturn(Optional.empty());

        ContractSummaryView view = contractPresentationService.getContractSummaryByNumber("NT-2027-001");

        assertEquals("NT-2027-001", view.contractNumber());
        assertEquals("North Travel", view.agencyName());
        assertEquals("Greece by the Sea", view.holidayName());
        assertEquals(HolidayType.ALL_INCLUSIVE, view.holidayType());
        assertEquals("Crete", view.location());
        assertEquals(START, view.startDate());
        assertEquals("Anna Kowalska", view.clientFullName());
        assertEquals(List.of("Maja Kowalska", "Piotr Kowalski"), view.coTravelers());
        assertEquals(3, view.totalTravelerCount());
        assertEquals(1, view.extraItems().size());
        ContractExtraItemView item = view.extraItems().get(0);
        assertEquals("Boat trip", item.serviceName());
        assertEquals("Blue Boats", item.providerName());
        assertEquals(LocalDate.of(2027, 6, 3), item.serviceDate());
        assertEquals(3, item.quantity());
        assertEquals(0, new BigDecimal("1050.00").compareTo(item.lineTotal()));
        // 3 travelers * 2800 = 8400
        assertEquals(0, new BigDecimal("8400.00").compareTo(view.holidayBasePrice()));
        assertEquals(0, new BigDecimal("1050.00").compareTo(view.extrasTotal()));
        assertEquals(0, new BigDecimal("9450.00").compareTo(view.totalAmount()));
        assertEquals(0, new BigDecimal("1500.00").compareTo(view.paidAmount()));
        assertEquals(0, new BigDecimal("7950.00").compareTo(view.remainingAmount()));
        assertEquals(0, BigDecimal.ZERO.compareTo(view.walletUsed()));
        assertNull(view.walletBalance());
        assertFalse(view.hasWallet());
        assertFalse(view.cancelled());
    }

    @Test
    void summaryShouldSubtractWalletUsageFromRemainingAmount() {
        Contract contract = sampleContract();
        ContractWallet wallet = new ContractWallet(contract, new BigDecimal("900.00"));
        setId(wallet, 4L);
        WalletTransaction tx = new WalletTransaction(wallet, contract.getItems().get(0), new BigDecimal("400.00"), START);
        when(contractRepository.findByNumber("NT-2027-001")).thenReturn(Optional.of(contract));
        when(contractWalletRepository.findByContractId(1L)).thenReturn(Optional.of(wallet));
        when(walletTransactionRepository.findByWalletIdOrderByTransactionDateAsc(4L)).thenReturn(List.of(tx));

        ContractSummaryView view = contractPresentationService.getContractSummaryByNumber("NT-2027-001");

        assertTrue(view.hasWallet());
        assertEquals(0, new BigDecimal("400.00").compareTo(view.walletUsed()));
        assertEquals(0, wallet.getBalance().compareTo(view.walletBalance()));
        // 9450 - 400 (wallet) - 1500 (paid)
        assertEquals(0, new BigDecimal("7550.00").compareTo(view.remainingAmount()));
    }

    @Test
    void getContractSummaryByNumberShouldThrowWhenMissing() {
        when(contractRepository.findByNumber("MISSING")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> contractPresentationService.getContractSummaryByNumber("MISSING"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void renderMethodsShouldSortContractsAndDelegateToPresenter() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska");
        Holiday holiday = holiday(agency, "Greece", "2000.00");

        Contract c2 = new Contract("B-002", agency, client, holiday);
        Contract c1 = new Contract("A-001", agency, client, holiday);

        when(contractRepository.findAll()).thenReturn(List.of(c2, c1));
        when(contractPresenter.formatSummaryTable(anyList())).thenReturn("TABLE_OUTPUT");
        when(contractPresenter.formatDetailedReport(anyList())).thenReturn("REPORT_OUTPUT");

        assertEquals("TABLE_OUTPUT", contractPresentationService.renderSummaryTable());
        assertEquals("REPORT_OUTPUT", contractPresentationService.renderDetailedReport());

        ArgumentCaptor<List<ContractSummaryView>> captor = ArgumentCaptor.forClass(List.class);
        verify(contractPresenter).formatSummaryTable(captor.capture());
        assertEquals(List.of("A-001", "B-002"),
                captor.getValue().stream().map(ContractSummaryView::contractNumber).toList());
    }
}
