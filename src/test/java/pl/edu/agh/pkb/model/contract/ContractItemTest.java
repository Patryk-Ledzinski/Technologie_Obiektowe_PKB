package pl.edu.agh.pkb.model.contract;

import org.junit.jupiter.api.Test;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.person.Person;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ContractItemTest {

    @Test
    void shouldCalculateTotalPriceForPerPersonAndPerUnit() {
        TravelAgency agency = new TravelAgency("North Travel");
        Person client = new Person("Anna", "Kowalska", "ID1");
        Holiday holiday = new Holiday("Greece", "Sun", new BigDecimal("8400.00"), 4, agency);
        Contract contract = new Contract("NT-2027-001", agency, client, holiday);

        OfferedService perPerson = new OfferedService("Boat trip", "Trip", new BigDecimal("350.00"), PricingType.PER_PERSON);
        ContractItem personItem = new ContractItem(contract, perPerson, perPerson.getPrice(), PricingType.PER_PERSON, 3);

        OfferedService perUnit = new OfferedService("Room", "Extra room", new BigDecimal("120.50"), PricingType.PER_UNIT);
        ContractItem unitItem = new ContractItem(contract, perUnit, perUnit.getPrice(), PricingType.PER_UNIT, 2);

        assertEquals(contract, personItem.getContract());
        assertEquals(perPerson, personItem.getOfferedService());
        assertEquals(0, new BigDecimal("1050.00").compareTo(personItem.getTotalPrice()));
        assertEquals(0, new BigDecimal("241.00").compareTo(unitItem.getTotalPrice()));
    }
}