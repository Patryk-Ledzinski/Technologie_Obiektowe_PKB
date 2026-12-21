package pl.edu.agh.pkb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import pl.edu.agh.pkb.repository.ChargeRepository;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.repository.HolidayRepository;
import pl.edu.agh.pkb.repository.OfferedServiceRepository;
import pl.edu.agh.pkb.repository.PaymentRepository;
import pl.edu.agh.pkb.repository.PersonRepository;
import pl.edu.agh.pkb.repository.TravelAgencyRepository;

@SpringBootApplication
public class PkbApplication {
    public static void main(String[] args) {
        SpringApplication.run(PkbApplication.class, args);
    }

    @Bean
    @Order(2)
    CommandLineRunner demonstrateRepositoryQueries(
            TravelAgencyRepository agencyRepository,
            PersonRepository personRepository,
            HolidayRepository holidayRepository,
            OfferedServiceRepository serviceRepository,
            ContractRepository contractRepository,
            ChargeRepository chargeRepository,
            PaymentRepository paymentRepository) {
        return args -> {
            System.out.println("\n=== Repository query examples ===");

            agencyRepository.findByNameIgnoreCase("North Travel")
                    .ifPresent(agency -> System.out.println("Agency found: " + agency.getName()));

            personRepository.findByLastNameIgnoreCase("Kowalska")
                    .forEach(person -> System.out.println(
                            "Client/person found: " + person.getFirstName() + " " + person.getLastName()));

            holidayRepository.findByNameIgnoreCase("Greece by the Sea")
                    .ifPresent(holiday -> System.out.println(
                            "Holiday found: " + holiday.getName() + ", base price: " + holiday.getBasePricePerPerson()));

            serviceRepository.findByNameIgnoreCase("Boat trip")
                    .ifPresent(service -> System.out.println(
                            "Optional service found: " + service.getName() + ", price: " + service.getPrice()));

            contractRepository.findByNumber("NT-2027-001")
                    .ifPresent(contract -> {
                        System.out.println("Contract found: " + contract.getNumber()
                                + ", cancelled: " + contract.isCancelled()
                                + ", client ID: " + contract.getClient().getId());

                        contractRepository.findByClientId(contract.getClient().getId())
                                .forEach(clientContract -> System.out.println(
                                        "Contract for client: " + clientContract.getNumber()));

                        chargeRepository.findByContractId(contract.getId())
                                .forEach(charge -> {
                                    System.out.println("Charge: " + charge.getAmount()
                                            + ", due: " + charge.getDueDate());
                                    paymentRepository.findByChargeId(charge.getId())
                                            .forEach(payment -> System.out.println(
                                                    "Payment: " + payment.getAmount()
                                                            + ", date: " + payment.getPaymentDate()
                                                            + ", method: " + payment.getMethod()));
                                });
                    });

            contractRepository.findByCancelled(false)
                    .forEach(contract -> System.out.println(
                            "Active contract: " + contract.getNumber()));

            System.out.println("=== End of repository examples ===\n");
        };
    }
}


