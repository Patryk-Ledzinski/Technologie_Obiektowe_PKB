package pl.edu.agh.pkb.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.*;
import pl.edu.agh.pkb.model.common.BaseEntity;
import pl.edu.agh.pkb.repository.HolidayOfferingRepository;
import pl.edu.agh.pkb.repository.HolidayRepository;
import pl.edu.agh.pkb.repository.OfferedServiceRepository;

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
class HolidayServiceTest {

    private static final LocalDate START = LocalDate.of(2027, 6, 1);

    @Mock
    private HolidayRepository holidayRepository;
    @Mock
    private TravelAgencyService travelAgencyService;
    @Mock
    private HolidayOfferingRepository holidayOfferingRepository;
    @Mock
    private OfferedServiceRepository offeredServiceRepository;

    @InjectMocks
    private HolidayService holidayService;

    private static void setId(BaseEntity entity, Long id) {
        try {
            Field idField = BaseEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set id", e);
        }
    }

    private Holiday holiday(String name, String price, TravelAgency agency) {
        return new Holiday(name, "Desc", START, "Crete", HolidayType.OTHER, new BigDecimal(price), agency);
    }

    @Test
    void createShouldFetchAgencyAndSaveHoliday() {
        TravelAgency agency = new TravelAgency("North Travel");
        when(travelAgencyService.getById(1L)).thenReturn(agency);
        when(holidayRepository.save(any(Holiday.class))).thenAnswer(i -> i.getArgument(0));

        Holiday created = holidayService.create("Greece Trip", "Sunny week", START, "Crete",
                HolidayType.ALL_INCLUSIVE, new BigDecimal("2500.00"), new BigDecimal("300.00"), 1L);

        assertEquals("Greece Trip", created.getName());
        assertEquals("Sunny week", created.getDescription());
        assertEquals(START, created.getStartDate());
        assertEquals("Crete", created.getPlace());
        assertEquals(HolidayType.ALL_INCLUSIVE, created.getType());
        assertEquals(new BigDecimal("2500.00"), created.getBasePricePerPerson());
        assertEquals(new BigDecimal("300.00"), created.getWalletLimitPerPerson());
        assertEquals(agency, created.getAgency());
        verify(holidayRepository).save(any(Holiday.class));
    }

    @Test
    void createWithoutWalletLimitShouldLeaveLimitNull() {
        when(travelAgencyService.getById(1L)).thenReturn(new TravelAgency("A"));
        when(holidayRepository.save(any(Holiday.class))).thenAnswer(i -> i.getArgument(0));

        Holiday created = holidayService.create("Trip", "d", START, "Rome", HolidayType.CRUISE,
                new BigDecimal("100.00"), 1L);

        assertNull(created.getWalletLimitPerPerson());
    }

    @Test
    void createShouldRejectInvalidData() {
        BigDecimal ok = new BigDecimal("10.00");
        assertThrows(IllegalArgumentException.class,
                () -> holidayService.create(" ", "d", START, "P", HolidayType.OTHER, ok, 1L));
        assertThrows(IllegalArgumentException.class,
                () -> holidayService.create("N", "d", null, "P", HolidayType.OTHER, ok, 1L));
        assertThrows(IllegalArgumentException.class,
                () -> holidayService.create("N", "d", START, "", HolidayType.OTHER, ok, 1L));
        assertThrows(IllegalArgumentException.class,
                () -> holidayService.create("N", "d", START, "P", null, ok, 1L));
        assertThrows(IllegalArgumentException.class,
                () -> holidayService.create("N", "d", START, "P", HolidayType.OTHER, new BigDecimal("-1"), 1L));
        assertThrows(IllegalArgumentException.class,
                () -> holidayService.create("N", "d", START, "P", HolidayType.OTHER, ok, new BigDecimal("-1"), 1L));
        verify(holidayRepository, never()).save(any());
    }

    @Test
    void getByIdShouldThrowWhenNotFound() {
        when(holidayRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> holidayService.getById(99L));
    }

    @Test
    void getAllShouldReturnHolidaysFromRepository() {
        when(holidayRepository.findAll()).thenReturn(List.of(
                holiday("Trip A", "1000.00", new TravelAgency("Agency A")),
                holiday("Trip B", "2000.00", new TravelAgency("Agency B"))));

        assertEquals(2, holidayService.getAll().size());
        verify(holidayRepository).findAll();
    }

    @Test
    void updateShouldModifyExistingHolidayAndKeepWalletLimit() {
        TravelAgency oldAgency = new TravelAgency("Old Agency");
        TravelAgency newAgency = new TravelAgency("New Agency");
        Holiday existing = holiday("Old Name", "1500.00", oldAgency);
        existing.setWalletLimitPerPerson(new BigDecimal("100.00"));
        when(holidayRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(travelAgencyService.getById(2L)).thenReturn(newAgency);
        when(holidayRepository.save(existing)).thenReturn(existing);

        LocalDate newStart = LocalDate.of(2027, 8, 1);
        Holiday updated = holidayService.update(10L, "Updated Name", "Updated Desc", newStart, "Rhodes",
                HolidayType.CRUISE, new BigDecimal("3200.00"), 2L);

        assertEquals("Updated Name", updated.getName());
        assertEquals("Updated Desc", updated.getDescription());
        assertEquals(newStart, updated.getStartDate());
        assertEquals("Rhodes", updated.getPlace());
        assertEquals(HolidayType.CRUISE, updated.getType());
        assertEquals(new BigDecimal("3200.00"), updated.getBasePricePerPerson());
        assertEquals(new BigDecimal("100.00"), updated.getWalletLimitPerPerson());
        assertEquals(newAgency, updated.getAgency());
        verify(holidayRepository).save(existing);
    }

    @Test
    void updateWalletLimitShouldValidateAndSave() {
        Holiday existing = holiday("Trip", "1500.00", new TravelAgency("Agency"));
        when(holidayRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(holidayRepository.save(existing)).thenReturn(existing);

        assertThrows(IllegalArgumentException.class,
                () -> holidayService.updateWalletLimit(10L, new BigDecimal("-5")));
        assertEquals(new BigDecimal("50.00"),
                holidayService.updateWalletLimit(10L, new BigDecimal("50.00")).getWalletLimitPerPerson());
        assertNull(holidayService.updateWalletLimit(10L, null).getWalletLimitPerPerson());
    }

    @Test
    void deleteShouldRemoveExistingHoliday() {
        Holiday existing = holiday("Trip", "1500.00", new TravelAgency("Agency"));
        when(holidayRepository.findById(10L)).thenReturn(Optional.of(existing));

        holidayService.delete(10L);

        verify(holidayRepository).delete(existing);
    }

    @Test
    void assignServiceShouldCreateNewOfferingWithGivenType() {
        Holiday holiday = holiday("Trip", "1500.00", new TravelAgency("Agency"));
        setId(holiday, 10L);
        OfferedService service = new OfferedService("S", "d", new BigDecimal("10.00"), PricingType.PER_UNIT,
                new ServiceProvider("P", "d"));
        setId(service, 20L);
        when(holidayRepository.findById(10L)).thenReturn(Optional.of(holiday));
        when(offeredServiceRepository.findById(20L)).thenReturn(Optional.of(service));
        when(holidayOfferingRepository.findById(new HolidayOfferingId(10L, 20L))).thenReturn(Optional.empty());
        when(holidayOfferingRepository.save(any(HolidayOffering.class))).thenAnswer(i -> i.getArgument(0));

        HolidayOffering offering = holidayService.assignService(10L, 20L, OfferingType.SELECTABLE);

        assertEquals(OfferingType.SELECTABLE, offering.getOfferingType());
        assertEquals(holiday, offering.getHoliday());
        assertEquals(service, offering.getOfferedService());
        assertThrows(IllegalArgumentException.class, () -> holidayService.assignService(10L, 20L, null));
    }

    @Test
    void assignServiceShouldUpdateTypeOfExistingOffering() {
        Holiday holiday = holiday("Trip", "1500.00", new TravelAgency("Agency"));
        setId(holiday, 10L);
        OfferedService service = new OfferedService("S", "d", new BigDecimal("10.00"), PricingType.PER_UNIT,
                new ServiceProvider("P", "d"));
        setId(service, 20L);
        HolidayOffering existing = new HolidayOffering(holiday, service, OfferingType.INCLUDED);
        when(holidayRepository.findById(10L)).thenReturn(Optional.of(holiday));
        when(offeredServiceRepository.findById(20L)).thenReturn(Optional.of(service));
        when(holidayOfferingRepository.findById(new HolidayOfferingId(10L, 20L))).thenReturn(Optional.of(existing));
        when(holidayOfferingRepository.save(existing)).thenReturn(existing);

        assertEquals(OfferingType.OPTIONAL_PAID,
                holidayService.assignService(10L, 20L, OfferingType.OPTIONAL_PAID).getOfferingType());
    }

    @Test
    void removeServiceShouldDeleteOfferingOrThrowWhenMissing() {
        HolidayOfferingId id = new HolidayOfferingId(1L, 2L);
        HolidayOffering offering = mock(HolidayOffering.class);
        when(holidayOfferingRepository.findById(id)).thenReturn(Optional.of(offering));
        when(holidayOfferingRepository.findById(new HolidayOfferingId(1L, 3L))).thenReturn(Optional.empty());

        holidayService.removeService(1L, 2L);

        verify(holidayOfferingRepository).delete(offering);
        assertThrows(NoSuchElementException.class, () -> holidayService.removeService(1L, 3L));
    }
}
