package pl.edu.agh.pkb.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.*;
import pl.edu.agh.pkb.model.common.BaseEntity;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractRepository;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContractServiceTest {

    private static final LocalDate START = LocalDate.of(2027, 6, 1);

    @Mock
    private ContractRepository contractRepository;
    @Mock
    private PersonService personService;
    @Mock
    private HolidayService holidayService;
    @Mock
    private WalletService walletService;

    @InjectMocks
    private ContractService contractService;

    private static void setId(BaseEntity entity, Long id) {
        try {
            Field idField = BaseEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set id on entity", e);
        }
    }

    private Holiday holiday(TravelAgency agency, HolidayType type) {
        Holiday holiday = new Holiday("Greece", "Sun", START, "Crete", type, new BigDecimal("1000.00"), agency);
        setId(holiday, 10L);
        return holiday;
    }

    private OfferedService service(Long id, String price, PricingType pricingType) {
        OfferedService s = new OfferedService("S" + id, "d", new BigDecimal(price), pricingType,
                new ServiceProvider("Provider", "d"));
        setId(s, id);
        return s;
    }

    @Test
    void createShouldSkipIncludedRejectItAsOrderedAndCreateChargeMinusWallet() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska");
        Person participant = new Person("Piotr", "Kowalski");
        Holiday holiday = holiday(agency, HolidayType.OTHER);
        OfferedService perPerson = service(101L, "200.00", PricingType.PER_PERSON);
        OfferedService perUnit = service(102L, "300.00", PricingType.PER_UNIT);
        holiday.getOfferings().addAll(List.of(
                new HolidayOffering(holiday, perPerson, OfferingType.OPTIONAL_PAID),
                new HolidayOffering(holiday, perUnit, OfferingType.SELECTABLE)));

        when(personService.getById(1L)).thenReturn(client);
        when(personService.getById(2L)).thenReturn(participant);
        when(holidayService.getById(10L)).thenReturn(holiday);
        when(contractRepository.saveAndFlush(any(Contract.class))).thenAnswer(i -> i.getArgument(0));
        when(contractRepository.save(any(Contract.class))).thenAnswer(i -> i.getArgument(0));
        // wallet covers 100 of the optional paid service, nothing of the selectable one
        when(walletService.applyToItem(any(), eq(OfferingType.OPTIONAL_PAID))).thenReturn(new BigDecimal("100.00"));
        when(walletService.applyToItem(any(), eq(OfferingType.SELECTABLE))).thenReturn(BigDecimal.ZERO);

        LocalDate dueDate = LocalDate.of(2027, 1, 1);
        LocalDate serviceDate = LocalDate.of(2027, 6, 3);
        Contract contract = contractService.create("C-001", 1L, 10L, List.of(2L),
                List.of(new ServiceOrder(101L, 2, serviceDate), new ServiceOrder(102L, 1, serviceDate)), dueDate);

        // 2 * 1000 + 2 * 200 + 1 * 300 = 2700, minus 100 from wallet
        assertEquals("C-001", contract.getNumber());
        assertEquals(1, contract.getParticipants().size());
        assertEquals(2, contract.getItems().size());
        assertEquals(serviceDate, contract.getItems().get(0).getServiceDate());
        assertEquals(0, new BigDecimal("2700.00").compareTo(contract.getTotalPrice()));
        assertEquals(1, contract.getCharges().size());
        assertEquals(0, new BigDecimal("2600.00").compareTo(contract.getCharges().get(0).getAmount()));
        assertEquals(dueDate, contract.getCharges().get(0).getDueDate());
        verify(walletService).initializeWallet(contract);
    }

    @Test
    void createShouldRejectOrderingIncludedService() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = holiday(agency, HolidayType.OTHER);
        OfferedService included = service(100L, "500.00", PricingType.PER_UNIT);
        holiday.getOfferings().add(new HolidayOffering(holiday, included, OfferingType.INCLUDED));
        when(personService.getById(1L)).thenReturn(new Person("Anna", "Kowalska"));
        when(holidayService.getById(10L)).thenReturn(holiday);

        assertThrows(IllegalArgumentException.class, () -> contractService.create(
                "C-1", 1L, 10L, List.of(), List.of(new ServiceOrder(100L, 1, START)), LocalDate.now()));
        verify(contractRepository, never()).saveAndFlush(any());
    }

    @Test
    void createShouldRejectPerPersonQuantityAboveTravelerCount() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = holiday(agency, HolidayType.OTHER);
        OfferedService s = service(101L, "200.00", PricingType.PER_PERSON);
        holiday.getOfferings().add(new HolidayOffering(holiday, s, OfferingType.OPTIONAL_PAID));
        when(personService.getById(1L)).thenReturn(new Person("Anna", "Kowalska"));
        when(holidayService.getById(10L)).thenReturn(holiday);

        assertThrows(IllegalArgumentException.class, () -> contractService.create(
                "C-1", 1L, 10L, List.of(), List.of(new ServiceOrder(101L, 2, START)), LocalDate.now()));
        verify(contractRepository, never()).saveAndFlush(any());
    }

    @Test
    void createShouldRequireSelectableServiceForDynamicHoliday() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = holiday(agency, HolidayType.DYNAMIC);
        when(personService.getById(1L)).thenReturn(new Person("Anna", "Kowalska"));
        when(holidayService.getById(10L)).thenReturn(holiday);

        assertThrows(IllegalArgumentException.class, () -> contractService.create(
                "C-1", 1L, 10L, List.of(), List.of(), LocalDate.now()));
        verify(contractRepository, never()).saveAndFlush(any());
    }

    @Test
    void createShouldRejectDuplicateParticipant() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = holiday(agency, HolidayType.OTHER);
        when(personService.getById(1L)).thenReturn(new Person("Anna", "Kowalska"));
        when(holidayService.getById(10L)).thenReturn(holiday);

        assertThrows(IllegalArgumentException.class, () -> contractService.create(
                "C-1", 1L, 10L, List.of(1L), List.of(), LocalDate.now()));
    }

    @Test
    void createShouldThrowWhenServiceNotAvailableForHoliday() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = holiday(agency, HolidayType.OTHER);
        when(personService.getById(1L)).thenReturn(new Person("Anna", "Kowalska"));
        when(holidayService.getById(10L)).thenReturn(holiday);

        assertThrows(IllegalArgumentException.class, () -> contractService.create(
                "C-002", 1L, 10L, List.of(), List.of(new ServiceOrder(999L, 1, START)), LocalDate.now()));
        verify(contractRepository, never()).saveAndFlush(any());
        verify(contractRepository, never()).save(any());
    }

    @Test
    void createShouldValidateRequiredArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> contractService.create(" ", 1L, 10L, List.of(), List.of(), LocalDate.now()));
        assertThrows(IllegalArgumentException.class,
                () -> contractService.create("C", 1L, 10L, List.of(), List.of(), null));
        assertThrows(IllegalArgumentException.class,
                () -> contractService.create("C", 1L, 10L, null, List.of(), LocalDate.now()));
    }

    @Test
    void addServiceShouldAddChargeForAmountNotCoveredByWallet() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = holiday(agency, HolidayType.OTHER);
        OfferedService s = service(101L, "200.00", PricingType.PER_UNIT);
        holiday.getOfferings().add(new HolidayOffering(holiday, s, OfferingType.OPTIONAL_PAID));
        Contract contract = new Contract("C-1", agency, new Person("Anna", "Kowalska"), holiday);

        when(contractRepository.findById(5L)).thenReturn(Optional.of(contract));
        when(contractRepository.saveAndFlush(contract)).thenReturn(contract);
        when(contractRepository.save(contract)).thenReturn(contract);
        when(walletService.applyToItem(any(), eq(OfferingType.OPTIONAL_PAID))).thenReturn(new BigDecimal("50.00"));

        LocalDate due = LocalDate.of(2027, 2, 1);
        Contract result = contractService.addService(5L, new ServiceOrder(101L, 1, START), due);

        assertEquals(1, result.getItems().size());
        assertEquals(1, result.getCharges().size());
        assertEquals(0, new BigDecimal("150.00").compareTo(result.getCharges().get(0).getAmount()));
        assertEquals(due, result.getCharges().get(0).getDueDate());
    }

    @Test
    void addServiceShouldNotCreateChargeWhenWalletCoversEverythingAndRejectCancelled() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = holiday(agency, HolidayType.OTHER);
        OfferedService s = service(101L, "200.00", PricingType.PER_UNIT);
        holiday.getOfferings().add(new HolidayOffering(holiday, s, OfferingType.OPTIONAL_PAID));
        Contract contract = new Contract("C-1", agency, new Person("Anna", "Kowalska"), holiday);
        when(contractRepository.findById(5L)).thenReturn(Optional.of(contract));
        when(contractRepository.saveAndFlush(contract)).thenReturn(contract);
        when(contractRepository.save(contract)).thenReturn(contract);
        when(walletService.applyToItem(any(), eq(OfferingType.OPTIONAL_PAID))).thenReturn(new BigDecimal("200.00"));

        Contract result = contractService.addService(5L, new ServiceOrder(101L, 1, START), LocalDate.now());
        assertTrue(result.getCharges().isEmpty());

        contract.setCancelled(true);
        assertThrows(IllegalStateException.class,
                () -> contractService.addService(5L, new ServiceOrder(101L, 1, START), LocalDate.now()));
    }

    @Test
    void getByIdShouldThrowWhenNotFound() {
        when(contractRepository.findById(55L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> contractService.getById(55L));
    }

    @Test
    void updateShouldChangeContractNumberAndSave() {
        TravelAgency agency = new TravelAgency("North Travel");
        Contract contract = new Contract("OLD", agency, new Person("Anna", "Kowalska"), holiday(agency, HolidayType.OTHER));
        when(contractRepository.findById(5L)).thenReturn(Optional.of(contract));
        when(contractRepository.save(contract)).thenReturn(contract);

        Contract updated = contractService.update(5L, "NEW");

        assertEquals("NEW", updated.getNumber());
        verify(contractRepository).save(contract);
    }

    @Test
    void deleteShouldCancelContractInsteadOfRemovingIt() {
        TravelAgency agency = new TravelAgency("North Travel");
        Contract contract = new Contract("C-003", agency, new Person("Anna", "Kowalska"), holiday(agency, HolidayType.OTHER));
        when(contractRepository.findById(5L)).thenReturn(Optional.of(contract));
        when(contractRepository.save(contract)).thenReturn(contract);

        contractService.delete(5L);

        assertTrue(contract.isCancelled());
        verify(contractRepository).save(contract);
        verify(contractRepository, never()).delete(any());
    }
}
