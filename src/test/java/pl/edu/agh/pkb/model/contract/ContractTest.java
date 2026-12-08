package pl.edu.agh.pkb.model.contract;

import org.junit.jupiter.api.Test;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.person.Person;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ContractTest {

    @Test
    void shouldInitializeContractAndCalculateTravelers() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska", "ABC123");
        Person participant = new Person("Piotr", "Kowalski", "DEF456");
        Holiday holiday = new Holiday(
                "Greece Trip",
                "Sunny week",
                new BigDecimal("8400.00"),
                4,
                agency
        );

        Contract contract = new Contract("NT-2027-001", agency, client, holiday);
        contract.getParticipants().add(participant);

        assertEquals("NT-2027-001", contract.getNumber());
        assertEquals(agency, contract.getAgency());
        assertEquals(client, contract.getClient());
        assertEquals(holiday, contract.getHoliday());
        assertEquals(2, contract.getTravelerCount());
        assertEquals(0, new BigDecimal("8400.00").compareTo(contract.getHolidayBasePrice()));
        assertEquals(0, new BigDecimal("8400.00").compareTo(contract.getHolidayTotalPrice()));
        assertFalse(contract.isCancelled());
    }

    @Test
    void shouldUpdateNumberAndCancelledFlag() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska", "ABC123");
        Holiday holiday = new Holiday(
                "Greece Trip",
                "Sunny week",
                new BigDecimal("5000.00"),
                4,
                agency
        );

        Contract contract = new Contract("OLD-001", agency, client, holiday);
        contract.setNumber("NEW-001");
        contract.setCancelled(true);

        assertEquals("NEW-001", contract.getNumber());
        assertTrue(contract.isCancelled());
    }
}
