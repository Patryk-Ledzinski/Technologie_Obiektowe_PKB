package pl.edu.agh.pkb.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.common.BaseEntity;
import pl.edu.agh.pkb.repository.TravelAgencyRepository;

import java.lang.reflect.Field;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TravelAgencyServiceTest {

    @Mock
    private TravelAgencyRepository travelAgencyRepository;

    @InjectMocks
    private TravelAgencyService travelAgencyService;

    private static void setId(BaseEntity entity, Long id) {
        try {
            Field idField = BaseEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set id", e);
        }
    }

    @Test
    void createShouldSaveWhenIdIsNullAndThrowWhenIdPresent() {
        TravelAgency agency = new TravelAgency("North Travel");
        when(travelAgencyRepository.save(agency)).thenReturn(agency);

        assertEquals(agency, travelAgencyService.create(agency));
        verify(travelAgencyRepository).save(agency);

        TravelAgency existingAgency = new TravelAgency("South Travel");
        setId(existingAgency, 7L);

        assertThrows(IllegalArgumentException.class, () -> travelAgencyService.create(existingAgency));
        verify(travelAgencyRepository, never()).save(existingAgency);
    }

    @Test
    void getByIdUpdateGetAllAndDeleteShouldWork() {
        TravelAgency agency = new TravelAgency("Old Agency");
        when(travelAgencyRepository.findById(2L)).thenReturn(Optional.of(agency));
        when(travelAgencyRepository.findById(88L)).thenReturn(Optional.empty());
        when(travelAgencyRepository.findAll()).thenReturn(List.of(agency));
        when(travelAgencyRepository.save(agency)).thenReturn(agency);

        assertEquals(agency, travelAgencyService.getById(2L));
        assertThrows(NoSuchElementException.class, () -> travelAgencyService.getById(88L));
        assertEquals("New Agency", travelAgencyService.update(2L, "New Agency").getName());
        assertEquals(1, travelAgencyService.getAll().size());

        travelAgencyService.delete(2L);
        verify(travelAgencyRepository).delete(agency);
    }
}