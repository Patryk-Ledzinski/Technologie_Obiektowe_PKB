package pl.edu.agh.pkb.presentation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.contract.Charge;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.contract.ContractItem;
import pl.edu.agh.pkb.model.contract.Payment;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContractPresentationServiceTest {

    @Mock
    private ContractRepository contractRepository;

    @Mock
    private ContractPresenter contractPresenter;

    @InjectMocks
    private ContractPresentationService contractPresentationService;

    @Test
    void getContractSummaryByNumberShouldMapTotalsParticipantsAndPayments() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska", "ID1");
        Person p1 = new Person("Piotr", "Kowalski", "ID2");
        Person p2 = new Person("Maja", "Kowalska", "ID3");
        Holiday holiday = new Holiday("Greece by the Sea", "Sun", new BigDecimal("8400.00"), 4, agency);
        OfferedService boatTrip = new OfferedService("Boat trip", "Trip", new BigDecimal("350.00"), PricingType.PER_PERSON);

        Contract contract = new Contract("NT-2027-001", agency, client, holiday);
        contract.getParticipants().addAll(List.of(p1, p2));
        contract.getItems().add(new ContractItem(contract, boatTrip, new BigDecimal("350.00"), PricingType.PER_PERSON, 3));

        Charge deposit = new Charge(contract, new BigDecimal("3000.00"), LocalDate.of(2026, 12, 20));
        deposit.getPayments().add(new Payment(deposit, new BigDecimal("1500.00"), LocalDate.of(2026, 12, 5), "CARD"));
        contract.getCharges().add(deposit);

        when(contractRepository.findByNumber("NT-2027-001")).thenReturn(Optional.of(contract));

        ContractSummaryView view = contractPresentationService.getContractSummaryByNumber("NT-2027-001");

        assertEquals("NT-2027-001", view.contractNumber());
        assertEquals("North Travel", view.agencyName());
        assertEquals("Greece by the Sea", view.holidayName());
        assertEquals("Anna Kowalska", view.clientFullName());
        assertEquals(List.of("Maja Kowalska", "Piotr Kowalski"), view.coTravelers());
        assertEquals(3, view.totalTravelerCount());
        assertEquals(1, view.extraItems().size());
        assertEquals(0, new BigDecimal("8400.00").compareTo(view.holidayBasePrice()));
        assertEquals(0, new BigDecimal("1050.00").compareTo(view.extrasTotal()));
        assertEquals(0, new BigDecimal("9450.00").compareTo(view.totalAmount()));
        assertEquals(0, new BigDecimal("1500.00").compareTo(view.paidAmount()));
        assertEquals(0, new BigDecimal("7950.00").compareTo(view.remainingAmount()));
        assertFalse(view.cancelled());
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
        Person client = new Person("Anna", "Kowalska", "ID1");
        Holiday holiday = new Holiday("Greece", "Sun", new BigDecimal("2000.00"), 4, agency);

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