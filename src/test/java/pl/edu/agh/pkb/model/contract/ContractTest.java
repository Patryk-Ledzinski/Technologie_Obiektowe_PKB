package pl.edu.agh.pkb.model.contract;

import org.junit.jupiter.api.Test;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayType;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.catalog.ServiceProvider;
import pl.edu.agh.pkb.model.person.Person;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ContractTest {

    private Holiday holiday(TravelAgency agency, String price) {
        return new Holiday("Greece Trip", "Sunny week", LocalDate.of(2027, 6, 1), "Crete",
                HolidayType.ALL_INCLUSIVE, new BigDecimal(price), agency);
    }

    @Test
    void shouldInitializeContractAndCalculateTravelers() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska");
        Person participant = new Person("Piotr", "Kowalski");
        Holiday holiday = holiday(agency, "2100.00");

        Contract contract = new Contract("NT-2027-001", agency, client, holiday);
        contract.getParticipants().add(participant);

        assertEquals("NT-2027-001", contract.getNumber());
        assertEquals(agency, contract.getAgency());
        assertEquals(client, contract.getClient());
        assertEquals(holiday, contract.getHoliday());
        assertEquals(2, contract.getTravelerCount());
        assertEquals(0, new BigDecimal("2100.00").compareTo(contract.getHolidayBasePricePerPerson()));
        assertEquals(0, new BigDecimal("4200.00").compareTo(contract.getHolidayTotalPrice()));
        assertEquals(0, new BigDecimal("4200.00").compareTo(contract.getTotalPrice()));
        assertFalse(contract.isCancelled());
    }

    @Test
    void shouldAddItemsToTotalPriceAndKeepSnapshotOfBasePrice() {
        TravelAgency agency = new TravelAgency("North Travel");
        Holiday holiday = holiday(agency, "1000.00");
        Contract contract = new Contract("NT-1", agency, new Person("Anna", "Kowalska"), holiday);
        contract.getParticipants().add(new Person("Piotr", "Kowalski"));
        OfferedService service = new OfferedService("Trip", "d", new BigDecimal("50.00"), PricingType.PER_PERSON,
                new ServiceProvider("P", "d"));
        contract.getItems().add(new ContractItem(contract, service, service.getPrice(), PricingType.PER_PERSON, 2));

        holiday.setBasePricePerPerson(new BigDecimal("9999.00"));

        assertEquals(0, new BigDecimal("1000.00").compareTo(contract.getHolidayBasePricePerPerson()));
        assertEquals(0, new BigDecimal("2000.00").compareTo(contract.getHolidayTotalPrice()));
        assertEquals(0, new BigDecimal("2100.00").compareTo(contract.getTotalPrice()));
    }

    @Test
    void shouldUpdateNumberAndCancelledFlag() {
        TravelAgency agency = new TravelAgency("North Travel");
        Contract contract = new Contract("OLD-001", agency, new Person("Anna", "Kowalska"), holiday(agency, "5000.00"));
        contract.setNumber("NEW-001");
        contract.setCancelled(true);

        assertEquals("NEW-001", contract.getNumber());
        assertTrue(contract.isCancelled());
    }
}
