package pl.edu.agh.pkb.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.catalog.ServiceProvider;
import pl.edu.agh.pkb.model.common.BaseEntity;
import pl.edu.agh.pkb.repository.OfferedServiceRepository;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OfferedServiceServiceTest {

    @Mock
    private OfferedServiceRepository offeredServiceRepository;
    @Mock
    private ServiceProviderRepository serviceProviderRepository;

    @InjectMocks
    private OfferedServiceService offeredServiceService;

    private static void setId(BaseEntity entity, Long id) {
        try {
            Field idField = BaseEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot set id", e);
        }
    }

    private ServiceProvider provider(Long id) {
        ServiceProvider provider = new ServiceProvider("Provider", "d");
        setId(provider, id);
        return provider;
    }

    @Test
    void createShouldResolveProviderAndSaveWhenIdIsNull() {
        ServiceProvider provider = provider(7L);
        OfferedService service = new OfferedService("Transfer", "Airport", new BigDecimal("150.00"),
                PricingType.PER_UNIT, provider);
        when(serviceProviderRepository.findById(7L)).thenReturn(Optional.of(provider));
        when(offeredServiceRepository.save(service)).thenReturn(service);

        OfferedService created = offeredServiceService.create(service);

        assertEquals(service, created);
        assertEquals(provider, created.getProvider());
        verify(offeredServiceRepository).save(service);
    }

    @Test
    void createShouldThrowWhenIdAlreadyExists() {
        OfferedService service = new OfferedService("Transfer", "Airport", new BigDecimal("150.00"),
                PricingType.PER_UNIT, provider(7L));
        setId(service, 1L);

        assertThrows(IllegalArgumentException.class, () -> offeredServiceService.create(service));
        verify(offeredServiceRepository, never()).save(any());
    }

    @Test
    void createShouldRejectMissingOrUnknownProviderAndInvalidData() {
        OfferedService noProvider = new OfferedService("T", "d", new BigDecimal("1.00"), PricingType.PER_UNIT, null);
        assertThrows(IllegalArgumentException.class, () -> offeredServiceService.create(noProvider));

        OfferedService unknown = new OfferedService("T", "d", new BigDecimal("1.00"), PricingType.PER_UNIT, provider(99L));
        when(serviceProviderRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> offeredServiceService.create(unknown));

        OfferedService negative = new OfferedService("T", "d", new BigDecimal("-1.00"), PricingType.PER_UNIT, provider(7L));
        assertThrows(IllegalArgumentException.class, () -> offeredServiceService.create(negative));

        OfferedService blank = new OfferedService(" ", "d", new BigDecimal("1.00"), PricingType.PER_UNIT, provider(7L));
        assertThrows(IllegalArgumentException.class, () -> offeredServiceService.create(blank));
        verify(offeredServiceRepository, never()).save(any());
    }

    @Test
    void getByIdUpdateGetAllAndDeleteShouldWork() {
        OfferedService service = new OfferedService("Old", "Old desc", new BigDecimal("100.00"),
                PricingType.PER_PERSON, provider(7L));
        when(offeredServiceRepository.findById(5L)).thenReturn(Optional.of(service));
        when(offeredServiceRepository.findById(99L)).thenReturn(Optional.empty());
        when(offeredServiceRepository.findAll()).thenReturn(List.of(service));
        when(offeredServiceRepository.save(service)).thenReturn(service);

        assertEquals(service, offeredServiceService.getById(5L));
        assertThrows(NoSuchElementException.class, () -> offeredServiceService.getById(99L));

        OfferedService updated = offeredServiceService.update(
                5L, "New", "New desc", new BigDecimal("250.00"), PricingType.PER_UNIT);

        assertEquals("New", updated.getName());
        assertEquals("New desc", updated.getDescription());
        assertEquals(0, new BigDecimal("250.00").compareTo(updated.getPrice()));
        assertEquals(PricingType.PER_UNIT, updated.getPricingType());
        assertEquals(1, offeredServiceService.getAll().size());

        offeredServiceService.delete(5L);
        verify(offeredServiceRepository).delete(service);
    }

    @Test
    void updateProviderShouldAssignNewProvider() {
        OfferedService service = new OfferedService("S", "d", new BigDecimal("100.00"),
                PricingType.PER_PERSON, provider(7L));
        ServiceProvider newProvider = provider(8L);
        when(offeredServiceRepository.findById(5L)).thenReturn(Optional.of(service));
        when(serviceProviderRepository.findById(8L)).thenReturn(Optional.of(newProvider));
        when(offeredServiceRepository.save(service)).thenReturn(service);

        assertEquals(newProvider, offeredServiceService.updateProvider(5L, 8L).getProvider());
    }
}
