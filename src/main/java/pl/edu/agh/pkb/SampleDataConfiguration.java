package pl.edu.agh.pkb;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayOffering;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.contract.Charge;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.contract.ContractItem;
import pl.edu.agh.pkb.model.contract.Payment;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.repository.HolidayOfferingRepository;
import pl.edu.agh.pkb.repository.HolidayRepository;
import pl.edu.agh.pkb.repository.OfferedServiceRepository;
import pl.edu.agh.pkb.repository.PersonRepository;
import pl.edu.agh.pkb.repository.TravelAgencyRepository;

import java.math.BigDecimal;
import java.time.LocalDate;

@Configuration
public class SampleDataConfiguration {

    @Bean
    @Order(1)
    CommandLineRunner loadSampleData(
            TravelAgencyRepository agencyRepository,
            PersonRepository personRepository,
            HolidayRepository holidayRepository,
            OfferedServiceRepository serviceRepository,
            HolidayOfferingRepository holidayOfferingRepository,
            ContractRepository contractRepository) {
        return args -> {
            if (agencyRepository.count() > 0) {
                return;
            }

            TravelAgency northTravel = agencyRepository.save(new TravelAgency("North Travel"));
            TravelAgency sunnyTrips = agencyRepository.save(new TravelAgency("Sunny Trips"));

            Person anna = personRepository.save(new Person("Anna", "Kowalska", "ANN-001"));
            Person piotr = personRepository.save(new Person("Piotr", "Kowalski", "PIO-002"));
            Person maja = personRepository.save(new Person("Maja", "Kowalska", "MAJ-003"));
            Person jan = personRepository.save(new Person("Jan", "Nowak", "JAN-004"));

            Holiday greece = holidayRepository.save(new Holiday(
                    "Greece by the Sea",
                    "A week-long family holiday with accommodation and breakfast.",
                    new BigDecimal("8400.00"),
                    4,
                    northTravel));
            Holiday cityBreak = holidayRepository.save(new Holiday(
                    "Prague City Break",
                    "A three-day city break for a small group.",
                    new BigDecimal("1800.00"),
                    2,
                    sunnyTrips));

            OfferedService hotel = serviceRepository.save(new OfferedService(
                    "Hotel accommodation",
                    "Seven nights in a family room.",
                    new BigDecimal("8400.00"),
                    PricingType.PER_UNIT));
            OfferedService breakfast = serviceRepository.save(new OfferedService(
                    "Breakfast",
                    "Breakfast during the stay.",
                    new BigDecimal("0.00"),
                    PricingType.PER_PERSON));
            OfferedService rentalCar = serviceRepository.save(new OfferedService(
                    "Rental car",
                    "One rental car for the holiday group.",
                    new BigDecimal("900.00"),
                    PricingType.PER_UNIT));
            OfferedService boatTrip = serviceRepository.save(new OfferedService(
                    "Boat trip",
                    "Optional local boat excursion.",
                    new BigDecimal("350.00"),
                    PricingType.PER_PERSON));
            OfferedService museumPass = serviceRepository.save(new OfferedService(
                    "Museum pass",
                    "Two-day pass for local museums.",
                    new BigDecimal("120.00"),
                    PricingType.PER_PERSON));

            holidayOfferingRepository.save(new HolidayOffering(greece, hotel, true));
            holidayOfferingRepository.save(new HolidayOffering(greece, breakfast, true));
            holidayOfferingRepository.save(new HolidayOffering(greece, rentalCar, true));
            holidayOfferingRepository.save(new HolidayOffering(greece, boatTrip, false));
            holidayOfferingRepository.save(new HolidayOffering(cityBreak, museumPass, false));

            Contract familyContract = new Contract(
                    "NT-2027-001", northTravel, anna, greece);
            familyContract.getParticipants().add(piotr);
            familyContract.getParticipants().add(maja);
            familyContract.getItems().add(new ContractItem(
                    familyContract, boatTrip, boatTrip.getPrice(), boatTrip.getPricingType(), 3));
            Charge familyDeposit = new Charge(
                    familyContract, new BigDecimal("3000.00"), LocalDate.of(2026, 12, 20));
            familyDeposit.getPayments().add(new Payment(
                    familyDeposit, new BigDecimal("1500.00"), LocalDate.of(2026, 12, 5), "CARD"));
            familyContract.getCharges().add(familyDeposit);
            familyContract.getCharges().add(new Charge(
                    familyContract, new BigDecimal("6450.00"), LocalDate.of(2027, 1, 15)));
            contractRepository.save(familyContract);

            Contract cityContract = new Contract(
                    "ST-2027-002", sunnyTrips, jan, cityBreak);
            cityContract.getItems().add(new ContractItem(
                    cityContract, museumPass, museumPass.getPrice(), museumPass.getPricingType(), 1));
            cityContract.getCharges().add(new Charge(
                    cityContract, new BigDecimal("1920.00"), LocalDate.of(2027, 1, 15)));
            contractRepository.save(cityContract);
        };
    }
}
