package pl.edu.agh.pkb.service;

import pl.edu.agh.pkb.model.catalog.OfferingType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayOffering;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.contract.ContractItem;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.model.contract.Charge;
import java.time.LocalDate;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ContractService {

    private final ContractRepository contractRepository;
    private final PersonService personService;
    private final HolidayService holidayService;

    public ContractService(
            ContractRepository contractRepository,
            PersonService personService,
            HolidayService holidayService) {
        this.contractRepository = contractRepository;
        this.personService = personService;
        this.holidayService = holidayService;
    }

    @Transactional
    public Contract create(String number, Long clientId, Long holidayId, List<Long> participantIds, List<Long> offeredServiceIds, LocalDate dueDate) {
        Person client = personService.getById(clientId);
        Holiday holiday = holidayService.getById(holidayId);

        Contract contract = new Contract(number, holiday.getAgency(), client, holiday);

        for (Long participantId : participantIds) {
            Person participant = personService.getById(participantId);
            contract.getParticipants().add(participant);
        }

        for (Long serviceId : offeredServiceIds) {
            HolidayOffering offering = holiday.getOfferings().stream()
                    .filter(option -> serviceId.equals(option.getOfferedService().getId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Service is not available for this holiday: " + serviceId));

            if (offering.getOfferingType() == OfferingType.INCLUDED) {
                continue;
            }

            OfferedService service = offering.getOfferedService();
            PricingType pricingType = service.getPricingType();
            int quantity = pricingType == PricingType.PER_PERSON
                    ? contract.getTravelerCount()
                    : 1;

            contract.getItems().add(new ContractItem(
                    contract, service, service.getPrice(), pricingType, quantity));
        }

        BigDecimal total = contract.getHolidayTotalPrice();

        for (ContractItem item : contract.getItems()) {
            total = total.add(item.getTotalPrice());
        }

        contract.getCharges().add(new Charge(contract, total, dueDate));


        return contractRepository.save(contract);
    }

    public Contract getById(Long id) {
        var result = contractRepository.findById(id);
        return result.orElseThrow(() -> new NoSuchElementException("Contract not found: " + id));
    }

    public List<Contract> getAll() {
        return contractRepository.findAll();
    }

    @Transactional
    public Contract update(Long id, String number) {
        Contract contract = getById(id);
        contract.setNumber(number);
        return contractRepository.save(contract);
    }

    @Transactional
    public void delete(Long id) {
        Contract contract = getById(id);
        contractRepository.delete(contract);
    }
}