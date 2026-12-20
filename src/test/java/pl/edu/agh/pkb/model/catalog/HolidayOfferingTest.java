package pl.edu.agh.pkb.model.catalog;

import org.junit.jupiter.api.Test;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.common.BaseEntity;

import java.lang.reflect.Field;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class HolidayOfferingTest {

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
    void shouldLinkHolidayAndServiceAndToggleIncludedFlag() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = new Holiday("Greece", "Sun", new BigDecimal("8400.00"), 4, agency);
        setId(holiday, 1L);

        OfferedService service = new OfferedService("Breakfast", "Morning meal", new BigDecimal("100.00"), PricingType.PER_PERSON);
        setId(service, 2L);

        HolidayOffering offering = new HolidayOffering(holiday, service, true);
        offering.setIncludedInPrice(false);

        assertEquals(holiday, offering.getHoliday());
        assertEquals(service, offering.getOfferedService());
        assertFalse(offering.isIncludedInPrice());
    }
}