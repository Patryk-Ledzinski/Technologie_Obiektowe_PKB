package pl.edu.agh.pkb.service;

import pl.edu.agh.pkb.model.catalog.OfferingType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayOffering;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.catalog.HolidayType;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.contract.ContractItem;
import pl.edu.agh.pkb.model.person.Person;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.model.contract.Charge;
import java.util.HashSet;
import java.util.Set;
import java.time.LocalDate;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ContractService {

    private final ContractRepository contractRepository;
    private final PersonService personService;
    private final HolidayService holidayService;
    private final WalletService walletService;

    public ContractService(
            ContractRepository contractRepository,
            PersonService personService,
            HolidayService holidayService,
            WalletService walletService) {
        this.contractRepository = contractRepository;
        this.personService = personService;
        this.holidayService = holidayService;
        this.walletService = walletService;
    }

    @Transactional
    public Contract create(
            String number, Long clientId, Long holidayId,
            List<Long> participantIds, List<ServiceOrder> serviceOrders,
            LocalDate dueDate) {

        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Contract number is required");
        }

        if (clientId == null || holidayId == null || dueDate == null) {
            throw new IllegalArgumentException("Missing contract data");
        }

        if (participantIds == null || serviceOrders == null) {
            throw new IllegalArgumentException("Missing order data");
        }

        Person client = personService.getById(clientId);
        Holiday holiday = holidayService.getById(holidayId);

        Contract contract = new Contract(
                number, holiday.getAgency(), client, holiday);

        Set<Long> addedParticipants = new HashSet<>();
        addedParticipants.add(clientId);

        for (Long participantId : participantIds) {

            if (participantId == null
                    || !addedParticipants.add(participantId)) {

                throw new IllegalArgumentException("Invalid or duplicate participant");
            }

            Person participant = personService.getById(participantId);
            contract.getParticipants().add(participant);
        }

        boolean hasSelectableService = false;

        for (ServiceOrder order : serviceOrders) {

            if (order == null || order.serviceId() == null) {
                throw new IllegalArgumentException("Invalid service order");
            }

            HolidayOffering offering = findOffering(holiday, order.serviceId());

            ContractItem item = createItem(contract, order, offering);

            contract.getItems().add(item);

            if (offering.getOfferingType() == OfferingType.SELECTABLE) {
                hasSelectableService = true;
            }
        }

        if (holiday.getType() == HolidayType.DYNAMIC
                && !hasSelectableService) {

            throw new IllegalArgumentException(
                    "Dynamic holiday requires at least one selectable service");
        }

        Contract savedContract = contractRepository.saveAndFlush(contract);

        walletService.initializeWallet(savedContract);

        BigDecimal walletUsed = BigDecimal.ZERO;

        for (ContractItem item : savedContract.getItems()) {

            HolidayOffering offering = findOffering(
                    holiday, item.getOfferedService().getId());

            BigDecimal debited = walletService.applyToItem(
                    item, offering.getOfferingType());

            walletUsed = walletUsed.add(debited);
        }

        BigDecimal amountDue = savedContract.getTotalPrice()
                .subtract(walletUsed);

        savedContract.getCharges().add(
                new Charge(savedContract, amountDue, dueDate));

        return contractRepository.save(savedContract);
    }

    @Transactional
    public Contract addService(
            Long contractId, ServiceOrder order, LocalDate dueDate) {

        if (order == null || order.serviceId() == null) {
            throw new IllegalArgumentException("Invalid service order");
        }

        if (dueDate == null) {
            throw new IllegalArgumentException("Payment due date is required");
        }

        Contract contract = getById(contractId);

        if (contract.isCancelled()) {
            throw new IllegalStateException(
                    "Cannot add services to a cancelled contract");
        }

        HolidayOffering offering = findOffering(
                contract.getHoliday(), order.serviceId());

        ContractItem item = createItem(contract, order, offering);

        contract.getItems().add(item);

        Contract savedContract = contractRepository.saveAndFlush(contract);

        // saveAndFlush merges the new item, so the wallet must work on the persisted copy
        // (the last element of the list), not on the transient instance created above.
        ContractItem savedItem = savedContract.getItems().get(savedContract.getItems().size() - 1);

        BigDecimal walletUsed = walletService.applyToItem(
                savedItem, offering.getOfferingType());

        BigDecimal additionalAmount = savedItem.getTotalPrice()
                .subtract(walletUsed);

        if (additionalAmount.signum() > 0) {

            Charge charge = new Charge(
                    savedContract, additionalAmount, dueDate);

            savedContract.getCharges().add(charge);
        }

        return contractRepository.save(savedContract);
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
    public Contract cancel(Long id) {
        Contract contract = getById(id);
        contract.setCancelled(true);
        return contractRepository.save(contract);
    }

    @Transactional
    public void delete(Long id) {
        cancel(id);
    }

    private HolidayOffering findOffering(Holiday holiday, Long serviceId) {

        return holiday.getOfferings().stream()
                .filter(offering ->
                        serviceId.equals(offering.getOfferedService().getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Service is not available for this holiday: " + serviceId));
    }

    private ContractItem createItem(
            Contract contract, ServiceOrder order,
            HolidayOffering offering) {

        if (offering.getOfferingType() == OfferingType.INCLUDED) {
            throw new IllegalArgumentException(
                    "Service is already included in the holiday price");
        }

        if (order.quantity() <= 0) {
            throw new IllegalArgumentException(
                    "Service quantity must be positive");
        }

        if (order.serviceDate() == null) {
            throw new IllegalArgumentException(
                    "Service date is required");
        }

        OfferedService service = offering.getOfferedService();
        PricingType pricingType = service.getPricingType();

        if (pricingType == PricingType.PER_PERSON
                && order.quantity() > contract.getTravelerCount()) {

            throw new IllegalArgumentException(
                    "Service quantity exceeds the number of travelers");
        }

        return new ContractItem(
                contract,
                service,
                service.getPrice(),
                pricingType,
                order.quantity(),
                order.serviceDate());
    }
}