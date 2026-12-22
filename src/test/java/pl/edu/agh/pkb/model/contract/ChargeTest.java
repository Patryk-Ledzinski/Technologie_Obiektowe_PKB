package pl.edu.agh.pkb.model.contract;

import org.junit.jupiter.api.Test;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayType;
import pl.edu.agh.pkb.model.person.Person;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ChargeTest {

    @Test
    void shouldStoreContractAmountDueDateAndPaymentsList() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska");
        Holiday holiday = new Holiday("Greece", "Sun", LocalDate.of(2027, 6, 1), "Crete", HolidayType.OTHER, new BigDecimal("2100.00"), agency);
        Contract contract = new Contract("NT-2027-001", agency, client, holiday);

        LocalDate dueDate = LocalDate.of(2026, 6, 15);
        Charge charge = new Charge(contract, new BigDecimal("3000.00"), dueDate);

        LocalDate newDueDate = LocalDate.of(2026, 7, 1);
        charge.setAmount(new BigDecimal("3500.00"));
        charge.setDueDate(newDueDate);

        assertEquals(contract, charge.getContract());
        assertEquals(0, new BigDecimal("3500.00").compareTo(charge.getAmount()));
        assertEquals(newDueDate, charge.getDueDate());
        assertNotNull(charge.getPayments());
        assertTrue(charge.getPayments().isEmpty());
    }
}