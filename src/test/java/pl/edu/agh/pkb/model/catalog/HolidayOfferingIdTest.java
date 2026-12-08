package pl.edu.agh.pkb.model.catalog;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HolidayOfferingIdTest {

    @Test
    void shouldImplementEqualsAndHashCodeProperly() {
        HolidayOfferingId id1 = new HolidayOfferingId(1L, 2L);
        HolidayOfferingId id2 = new HolidayOfferingId(1L, 2L);
        HolidayOfferingId differentService = new HolidayOfferingId(1L, 3L);
        HolidayOfferingId differentHoliday = new HolidayOfferingId(9L, 2L);

        assertEquals(id1, id1);
        assertEquals(id1, id2);
        assertEquals(id2, id1);
        assertEquals(id1.hashCode(), id2.hashCode());
        assertNotEquals(id1, differentService);
        assertNotEquals(id1, differentHoliday);
        assertNotEquals(id1, null);
        assertNotEquals(id1, "not-an-id");
    }
}