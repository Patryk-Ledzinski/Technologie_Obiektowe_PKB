package pl.edu.agh.pkb.model.contract;

import org.junit.jupiter.api.Test;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayType;
import pl.edu.agh.pkb.model.person.Person;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {

    @Test
    void shouldStorePaymentDataAndAllowUpdatingAmountAndMethod() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska");
        Holiday holiday = new Holiday("Greece", "Sun", LocalDate.of(2027, 6, 1), "Crete", HolidayType.OTHER, new BigDecimal("2100.00"), agency);
        Contract contract = new Contract("NT-2027-001", agency, client, holiday);
        Charge charge = new Charge(contract, new BigDecimal("3000.00"), LocalDate.of(2026, 7, 1));

        LocalDate paymentDate = LocalDate.of(2026, 6, 10);
        Payment payment = new Payment(charge, new BigDecimal("1500.00"), paymentDate, "CARD");

        payment.setAmount(new BigDecimal("1800.00"));
        payment.setMethod("TRANSFER");

        assertEquals(charge, payment.getCharge());
        assertEquals(0, new BigDecimal("1800.00").compareTo(payment.getAmount()));
        assertEquals(paymentDate, payment.getPaymentDate());
        assertEquals("TRANSFER", payment.getMethod());
    }
}