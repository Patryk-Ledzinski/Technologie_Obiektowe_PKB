package pl.edu.agh.pkb.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.repository.HolidayRepository;
import pl.edu.agh.pkb.service.HolidayService;
import pl.edu.agh.pkb.service.TravelAgencyService;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HolidayServiceTest {

    @Mock
    private HolidayRepository holidayRepository;

    @Mock
    private TravelAgencyService travelAgencyService;

    @InjectMocks
    private HolidayService holidayService;

    @Test
    void createShouldFetchAgencyAndSaveHoliday() {
        TravelAgency agency = new TravelAgency("North Travel");
        when(travelAgencyService.getById(1L)).thenReturn(agency);
        when(holidayRepository.save(any(Holiday.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Holiday created = holidayService.create(
                "Greece Trip",
                "Sunny week",
                new BigDecimal("2500.00"),
                4,
                1L
        );

        assertNotNull(created);
        assertEquals("Greece Trip", created.getName());
        assertEquals("Sunny week", created.getDescription());
        assertEquals(new BigDecimal("2500.00"), created.getBasePrice());
        assertEquals(4, created.getMaxParticipants());
        assertEquals(agency, created.getAgency());
        verify(travelAgencyService).getById(1L);
        verify(holidayRepository).save(any(Holiday.class));
    }

    @Test
    void getByIdShouldThrowWhenNotFound() {
        when(holidayRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> holidayService.getById(99L));
    }

    @Test
    void getAllShouldReturnHolidaysFromRepository() {
        when(holidayRepository.findAll()).thenReturn(List.of(
                new Holiday("Trip A", "Desc A", new BigDecimal("1000.00"), 2, new TravelAgency("Agency A")),
                new Holiday("Trip B", "Desc B", new BigDecimal("2000.00"), 4, new TravelAgency("Agency B"))
        ));

        List<Holiday> result = holidayService.getAll();

        assertEquals(2, result.size());
        verify(holidayRepository).findAll();
    }

    @Test
    void updateShouldModifyExistingHolidayAndSave() {
        TravelAgency oldAgency = new TravelAgency("Old Agency");
        TravelAgency newAgency = new TravelAgency("New Agency");
        Holiday existing = new Holiday("Old Name", "Old Desc", new BigDecimal("1500.00"), 2, oldAgency);

        when(holidayRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(travelAgencyService.getById(2L)).thenReturn(newAgency);
        when(holidayRepository.save(existing)).thenReturn(existing);

        Holiday updated = holidayService.update(
                10L,
                "Updated Name",
                "Updated Desc",
                new BigDecimal("3200.00"),
                6,
                2L
        );

        assertEquals("Updated Name", updated.getName());
        assertEquals("Updated Desc", updated.getDescription());
        assertEquals(new BigDecimal("3200.00"), updated.getBasePrice());
        assertEquals(6, updated.getMaxParticipants());
        assertEquals(newAgency, updated.getAgency());
        verify(holidayRepository).save(existing);
    }

    @Test
    void deleteShouldRemoveExistingHoliday() {
        Holiday existing = new Holiday("Trip", "Desc", new BigDecimal("1500.00"), 2, new TravelAgency("Agency"));
        when(holidayRepository.findById(10L)).thenReturn(Optional.of(existing));

        holidayService.delete(10L);

        verify(holidayRepository).delete(existing);
    }
}
