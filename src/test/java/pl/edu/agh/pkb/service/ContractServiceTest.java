
package pl.edu.agh.pkb.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayOffering;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.common.BaseEntity;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.service.ContractService;
import pl.edu.agh.pkb.service.HolidayService;
import pl.edu.agh.pkb.service.PersonService;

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

    @Mock
    private ContractRepository contractRepository;

    @Mock
    private PersonService personService;

    @Mock
    private HolidayService holidayService;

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

    @Test
    void createShouldSkipIncludedServicesCalculateTotalsAndCreateCharge() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska", "ID1");
        Person participant = new Person("Piotr", "Kowalski", "ID2");

        Holiday holiday = new Holiday("Greece", "Sun", new BigDecimal("2000.00"), 4, agency);
        setId(holiday, 10L);

        OfferedService includedService = new OfferedService("Breakfast", "Included", new BigDecimal("500.00"), PricingType.PER_UNIT);
        setId(includedService, 100L);

        OfferedService perPersonService = new OfferedService("Boat trip", "Extra", new BigDecimal("200.00"), PricingType.PER_PERSON);
        setId(perPersonService, 101L);

        OfferedService perUnitService = new OfferedService("Car", "Extra", new BigDecimal("300.00"), PricingType.PER_UNIT);
        setId(perUnitService, 102L);

        holiday.getOfferings().addAll(List.of(
                new HolidayOffering(holiday, includedService, true),
                new HolidayOffering(holiday, perPersonService, false),
                new HolidayOffering(holiday, perUnitService, false)
        ));

        when(personService.getById(1L)).thenReturn(client);
        when(personService.getById(2L)).thenReturn(participant);
        when(holidayService.getById(10L)).thenReturn(holiday);
        when(contractRepository.save(any(Contract.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LocalDate dueDate = LocalDate.of(2026, 7, 1);
        Contract contract = contractService.create(
                "C-001",
                1L,
                10L,
                List.of(2L),
                List.of(100L, 101L, 102L),
                dueDate
        );

        // 2 travelers * 200 (PER_PERSON) + 1 * 300 (PER_UNIT) + 2000 (holiday) = 2700
        assertNotNull(contract);
        assertEquals("C-001", contract.getNumber());
        assertEquals(1, contract.getParticipants().size());
        assertEquals(2, contract.getItems().size());
        assertEquals(1, contract.getCharges().size());
        assertEquals(0, new BigDecimal("2700.00").compareTo(contract.getCharges().get(0).getAmount()));
        assertEquals(dueDate, contract.getCharges().get(0).getDueDate());
        verify(contractRepository).save(contract);
    }

    @Test
    void createShouldThrowWhenServiceNotAvailableForHoliday() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska", "ID1");
        Holiday holiday = new Holiday("Greece", "Sun", new BigDecimal("2000.00"), 4, agency);

        when(personService.getById(1L)).thenReturn(client);
        when(holidayService.getById(10L)).thenReturn(holiday);

        assertThrows(
                IllegalArgumentException.class,
                () -> contractService.create("C-002", 1L, 10L, List.of(), List.of(999L), LocalDate.now())
        );
        verify(contractRepository, never()).save(any());
    }

    @Test
    void getByIdShouldThrowWhenNotFound() {
        when(contractRepository.findById(55L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> contractService.getById(55L));
    }

    @Test
    void updateShouldChangeContractNumberAndSave() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska", "ID1");
        Holiday holiday = new Holiday("Greece", "Sun", new BigDecimal("2000.00"), 4, agency);
        Contract contract = new Contract("OLD", agency, client, holiday);

        when(contractRepository.findById(5L)).thenReturn(Optional.of(contract));
        when(contractRepository.save(contract)).thenReturn(contract);

        Contract updated = contractService.update(5L, "NEW");

        assertEquals("NEW", updated.getNumber());
        verify(contractRepository).save(contract);
    }

    @Test
    void deleteShouldRemoveExistingContract() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska", "ID1");
        Holiday holiday = new Holiday("Greece", "Sun", new BigDecimal("2000.00"), 4, agency);
        Contract contract = new Contract("C-003", agency, client, holiday);

        when(contractRepository.findById(5L)).thenReturn(Optional.of(contract));

        contractService.delete(5L);

        verify(contractRepository).delete(contract);
    }
}
