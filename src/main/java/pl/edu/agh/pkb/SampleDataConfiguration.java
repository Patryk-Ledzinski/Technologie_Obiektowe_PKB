package pl.edu.agh.pkb;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayOffering;
import pl.edu.agh.pkb.model.catalog.HolidayType;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.OfferingType;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.catalog.ServiceProvider;
import pl.edu.agh.pkb.model.contract.Charge;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.contract.ContractItem;
import pl.edu.agh.pkb.model.contract.ContractWallet;
import pl.edu.agh.pkb.model.contract.Payment;
import pl.edu.agh.pkb.model.contract.WalletTransaction;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.repository.ContractWalletRepository;
import pl.edu.agh.pkb.repository.HolidayOfferingRepository;
import pl.edu.agh.pkb.repository.HolidayRepository;
import pl.edu.agh.pkb.repository.OfferedServiceRepository;
import pl.edu.agh.pkb.repository.PersonRepository;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;
import pl.edu.agh.pkb.repository.TravelAgencyRepository;
import pl.edu.agh.pkb.repository.WalletTransactionRepository;

import java.math.BigDecimal;
import java.time.LocalDate;

@Configuration
public class SampleDataConfiguration {

    @Bean
    @Order(1)
    CommandLineRunner loadSampleData(
            TravelAgencyRepository agencyRepository,
            PersonRepository personRepository,
            ServiceProviderRepository serviceProviderRepository,
            HolidayRepository holidayRepository,
            OfferedServiceRepository serviceRepository,
            HolidayOfferingRepository holidayOfferingRepository,
            ContractRepository contractRepository,
            ContractWalletRepository contractWalletRepository,
            WalletTransactionRepository walletTransactionRepository) {
        return args -> {
            if (agencyRepository.count() > 0) {
                return;
            }

            TravelAgency northTravel = agencyRepository.save(new TravelAgency("North Travel"));
            TravelAgency sunnyTrips = agencyRepository.save(new TravelAgency("Sunny Trips"));

            Person anna = personRepository.save(new Person("Anna", "Kowalska"));
            Person piotr = personRepository.save(new Person("Piotr", "Kowalski"));
            Person maja = personRepository.save(new Person("Maja", "Kowalska"));
            Person jan = personRepository.save(new Person("Jan", "Nowak"));

            ServiceProvider hotelProvider = serviceProviderRepository.save(
                    new ServiceProvider("Hotel/Statek", "Accommodation and onboard facilities provider."));
            ServiceProvider restaurantProvider = serviceProviderRepository.save(
                    new ServiceProvider("Restauracja", "Catering and meals provider."));
            ServiceProvider localToursProvider = serviceProviderRepository.save(
                    new ServiceProvider("Lokalne firmy", "Local excursions and car rental provider."));

            Holiday greece = holidayRepository.save(new Holiday(
                    "Greece by the Sea",
                    "A week-long family holiday with accommodation and breakfast.",
                    LocalDate.of(2027, 7, 10),
                    "Crete, Greece",
                    HolidayType.ALL_INCLUSIVE,
                    new BigDecimal("2800.00"),
                    new BigDecimal("500.00"),
                    northTravel));
            Holiday cityBreak = holidayRepository.save(new Holiday(
                    "Prague City Break",
                    "A three-day city break for a small group.",
                    LocalDate.of(2027, 5, 15),
                    "Prague, Czechia",
                    HolidayType.DYNAMIC,
                    new BigDecimal("1800.00"),
                    sunnyTrips));

            OfferedService hotel = serviceRepository.save(new OfferedService(
                    "Hotel accommodation",
                    "Seven nights in a family room.",
                    new BigDecimal("2800.00"),
                    PricingType.PER_UNIT,
                    hotelProvider));
            OfferedService breakfast = serviceRepository.save(new OfferedService(
                    "Breakfast",
                    "Breakfast during the stay.",
                    new BigDecimal("0.00"),
                    PricingType.PER_PERSON,
                    restaurantProvider));
            OfferedService rentalCar = serviceRepository.save(new OfferedService(
                    "Rental car",
                    "One rental car for the holiday group.",
                    new BigDecimal("900.00"),
                    PricingType.PER_UNIT,
                    localToursProvider));
            OfferedService boatTrip = serviceRepository.save(new OfferedService(
                    "Boat trip",
                    "Optional local boat excursion.",
                    new BigDecimal("350.00"),
                    PricingType.PER_PERSON,
                    localToursProvider));
            OfferedService museumPass = serviceRepository.save(new OfferedService(
                    "Museum pass",
                    "Two-day pass for local museums.",
                    new BigDecimal("120.00"),
                    PricingType.PER_PERSON,
                    localToursProvider));

            holidayOfferingRepository.save(new HolidayOffering(greece, hotel, OfferingType.INCLUDED));
            holidayOfferingRepository.save(new HolidayOffering(greece, breakfast, OfferingType.INCLUDED));
            holidayOfferingRepository.save(new HolidayOffering(greece, rentalCar, OfferingType.INCLUDED));
            holidayOfferingRepository.save(new HolidayOffering(greece, boatTrip, OfferingType.OPTIONAL_PAID));
            holidayOfferingRepository.save(new HolidayOffering(cityBreak, museumPass, OfferingType.SELECTABLE));

            Contract familyContract = new Contract("NT-2027-001", northTravel, anna, greece);
            familyContract.getParticipants().add(piotr);
            familyContract.getParticipants().add(maja);

            BigDecimal boatTripTotal = boatTrip.getPrice().multiply(BigDecimal.valueOf(3));
            BigDecimal walletApplied = new BigDecimal("1050.00").min(boatTripTotal);
            ContractItem boatTripItem = new ContractItem(
                    familyContract,
                    boatTrip,
                    boatTrip.getPrice(),
                    boatTrip.getPricingType(),
                    3,
                    LocalDate.of(2027, 7, 12),
                    walletApplied);
            familyContract.getItems().add(boatTripItem);

            Charge familyDeposit = new Charge(
                    familyContract, new BigDecimal("3000.00"), LocalDate.of(2026, 12, 20));
            familyDeposit.getPayments().add(new Payment(
                    familyDeposit, new BigDecimal("1500.00"), LocalDate.of(2026, 12, 5), "CARD"));
            familyContract.getCharges().add(familyDeposit);
            familyContract.getCharges().add(new Charge(
                    familyContract, new BigDecimal("5400.00"), LocalDate.of(2027, 1, 15)));
            Contract savedFamilyContract = contractRepository.save(familyContract);

            ContractWallet familyWallet = new ContractWallet(savedFamilyContract, new BigDecimal("1500.00"));
            BigDecimal debited = familyWallet.debitUpTo(walletApplied);
            ContractWallet savedWallet = contractWalletRepository.save(familyWallet);

            ContractItem savedBoatTripItem = savedFamilyContract.getItems().get(0);
            walletTransactionRepository.save(new WalletTransaction(
                    savedWallet, savedBoatTripItem, debited, LocalDate.of(2026, 12, 18)));

            Contract cityContract = new Contract("ST-2027-002", sunnyTrips, jan, cityBreak);
            cityContract.getItems().add(new ContractItem(
                    cityContract,
                    museumPass,
                    museumPass.getPrice(),
                    museumPass.getPricingType(),
                    1,
                    LocalDate.of(2027, 5, 16),
                    BigDecimal.ZERO));
            cityContract.getCharges().add(new Charge(
                    cityContract, new BigDecimal("1920.00"), LocalDate.of(2027, 1, 15)));
            contractRepository.save(cityContract);
        };
    }
}