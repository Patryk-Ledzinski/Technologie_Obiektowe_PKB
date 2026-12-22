package pl.edu.agh.pkb.model.catalog;

import org.junit.jupiter.api.Test;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.common.BaseEntity;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;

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
    void shouldLinkHolidayAndServiceAndChangeOfferingType() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = new Holiday("Greece", "Sun", LocalDate.of(2027, 6, 1), "Crete",
                HolidayType.OTHER, new BigDecimal("2100.00"), agency);
        setId(holiday, 1L);
        OfferedService service = new OfferedService("Breakfast", "Morning meal", new BigDecimal("100.00"),
                PricingType.PER_PERSON, new ServiceProvider("Hotel", "d"));
        setId(service, 2L);

        HolidayOffering offering = new HolidayOffering(holiday, service, OfferingType.INCLUDED);
        assertEquals(OfferingType.INCLUDED, offering.getOfferingType());
        offering.setOfferingType(OfferingType.OPTIONAL_PAID);

        assertEquals(holiday, offering.getHoliday());
        assertEquals(service, offering.getOfferedService());
        assertEquals(OfferingType.OPTIONAL_PAID, offering.getOfferingType());
    }
}
