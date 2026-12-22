package pl.edu.agh.pkb.csv;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import pl.edu.agh.pkb.repository.ChargeRepository;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.repository.ContractWalletRepository;
import pl.edu.agh.pkb.repository.HolidayOfferingRepository;
import pl.edu.agh.pkb.repository.HolidayRepository;
import pl.edu.agh.pkb.repository.OfferedServiceRepository;
import pl.edu.agh.pkb.repository.PaymentRepository;
import pl.edu.agh.pkb.repository.PersonRepository;
import pl.edu.agh.pkb.repository.ServiceProviderRepository;
import pl.edu.agh.pkb.repository.UserRepository;
import pl.edu.agh.pkb.model.auth.User;
import pl.edu.agh.pkb.repository.TravelAgencyRepository;
import pl.edu.agh.pkb.repository.WalletTransactionRepository;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Exports all domain database tables to CSV files and restores a full database
 * snapshot from CSV files while preserving relational integrity.
 */
@Service
public class DatabaseCsvService implements DatabaseCsvExporter, DatabaseCsvImporter {

    private final TravelAgencyRepository travelAgencyRepository;
    private final PersonRepository personRepository;
    private final ServiceProviderRepository serviceProviderRepository;
    private final HolidayRepository holidayRepository;
    private final OfferedServiceRepository offeredServiceRepository;
    private final HolidayOfferingRepository holidayOfferingRepository;
    private final ContractRepository contractRepository;
    private final ContractWalletRepository contractWalletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final ChargeRepository chargeRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final EntityManager entityManager;

    public DatabaseCsvService(
            TravelAgencyRepository travelAgencyRepository,
            PersonRepository personRepository,
            ServiceProviderRepository serviceProviderRepository,
            HolidayRepository holidayRepository,
            OfferedServiceRepository offeredServiceRepository,
            HolidayOfferingRepository holidayOfferingRepository,
            ContractRepository contractRepository,
            ContractWalletRepository contractWalletRepository,
            WalletTransactionRepository walletTransactionRepository,
            ChargeRepository chargeRepository,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            EntityManager entityManager) {
        this.travelAgencyRepository = travelAgencyRepository;
        this.personRepository = personRepository;
        this.serviceProviderRepository = serviceProviderRepository;
        this.holidayRepository = holidayRepository;
        this.offeredServiceRepository = offeredServiceRepository;
        this.holidayOfferingRepository = holidayOfferingRepository;
        this.contractRepository = contractRepository;
        this.contractWalletRepository = contractWalletRepository;
        this.walletTransactionRepository = walletTransactionRepository;
        this.chargeRepository = chargeRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public CsvTransferSummary exportAll(Path directory) {
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new CsvException("Failed to create export directory: " + directory, e);
        }

        Map<String, Integer> counts = new LinkedHashMap<>();

        List<TravelAgency> agencies = travelAgencyRepository.findAll().stream()
                .sorted(Comparator.comparing(TravelAgency::getId))
                .toList();
        List<List<String>> agencyRows = agencies.stream()
                .map(a -> List.of(
                        String.valueOf(a.getId()),
                        nullToEmpty(a.getName())))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.TRAVEL_AGENCIES),
                CsvFileNames.TRAVEL_AGENCIES_HEADER, agencyRows);
        counts.put(CsvFileNames.TRAVEL_AGENCIES, agencyRows.size());

        List<Person> people = personRepository.findAll().stream()
                .sorted(Comparator.comparing(Person::getId))
                .toList();
        List<List<String>> peopleRows = people.stream()
                .map(p -> List.of(
                        String.valueOf(p.getId()),
                        nullToEmpty(p.getFirstName()),
                        nullToEmpty(p.getLastName())))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.PEOPLE),
                CsvFileNames.PEOPLE_HEADER, peopleRows);
        counts.put(CsvFileNames.PEOPLE, peopleRows.size());

        List<ServiceProvider> providers = serviceProviderRepository.findAll().stream()
                .sorted(Comparator.comparing(ServiceProvider::getId))
                .toList();
        List<List<String>> providerRows = providers.stream()
                .map(sp -> List.of(
                        String.valueOf(sp.getId()),
                        nullToEmpty(sp.getName()),
                        nullToEmpty(sp.getDescription())))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.SERVICE_PROVIDERS),
                CsvFileNames.SERVICE_PROVIDERS_HEADER, providerRows);
        counts.put(CsvFileNames.SERVICE_PROVIDERS, providerRows.size());

        List<Holiday> holidays = holidayRepository.findAll().stream()
                .sorted(Comparator.comparing(Holiday::getId))
                .toList();
        List<List<String>> holidayRows = holidays.stream()
                .map(h -> List.of(
                        String.valueOf(h.getId()),
                        nullToEmpty(h.getName()),
                        nullToEmpty(h.getDescription()),
                        h.getStartDate().toString(),
                        nullToEmpty(h.getPlace()),
                        h.getType().name(),
                        h.getBasePricePerPerson().toPlainString(),
                        h.getWalletLimitPerPerson() != null ? h.getWalletLimitPerPerson().toPlainString() : "",
                        String.valueOf(h.getAgency().getId())))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.HOLIDAYS),
                CsvFileNames.HOLIDAYS_HEADER, holidayRows);
        counts.put(CsvFileNames.HOLIDAYS, holidayRows.size());

        List<OfferedService> services = offeredServiceRepository.findAll().stream()
                .sorted(Comparator.comparing(OfferedService::getId))
                .toList();
        List<List<String>> serviceRows = services.stream()
                .map(s -> List.of(
                        String.valueOf(s.getId()),
                        nullToEmpty(s.getName()),
                        nullToEmpty(s.getDescription()),
                        s.getPrice().toPlainString(),
                        s.getPricingType().name(),
                        String.valueOf(s.getProvider().getId())))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.OFFERED_SERVICES),
                CsvFileNames.OFFERED_SERVICES_HEADER, serviceRows);
        counts.put(CsvFileNames.OFFERED_SERVICES, serviceRows.size());

        List<HolidayOffering> offerings = holidayOfferingRepository.findAll().stream()
                .sorted(Comparator
                        .comparing((HolidayOffering ho) -> ho.getHoliday().getId())
                        .thenComparing(ho -> ho.getOfferedService().getId()))
                .toList();
        List<List<String>> offeringRows = offerings.stream()
                .map(ho -> List.of(
                        String.valueOf(ho.getHoliday().getId()),
                        String.valueOf(ho.getOfferedService().getId()),
                        ho.getOfferingType().name()))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.HOLIDAY_OFFERINGS),
                CsvFileNames.HOLIDAY_OFFERINGS_HEADER, offeringRows);
        counts.put(CsvFileNames.HOLIDAY_OFFERINGS, offeringRows.size());

        List<Contract> contracts = contractRepository.findAll().stream()
                .sorted(Comparator.comparing(Contract::getId))
                .toList();
        List<List<String>> contractRows = contracts.stream()
                .map(c -> List.of(
                        String.valueOf(c.getId()),
                        nullToEmpty(c.getNumber()),
                        String.valueOf(c.getAgency().getId()),
                        String.valueOf(c.getClient().getId()),
                        String.valueOf(c.getHoliday().getId()),
                        c.getHolidayBasePricePerPerson().toPlainString(),
                        String.valueOf(c.isCancelled())))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.CONTRACTS),
                CsvFileNames.CONTRACTS_HEADER, contractRows);
        counts.put(CsvFileNames.CONTRACTS, contractRows.size());

        List<List<String>> participantRows = new ArrayList<>();
        List<ContractItem> allItems = new ArrayList<>();
        for (Contract contract : contracts) {
            contract.getParticipants().stream()
                    .sorted(Comparator.comparing(Person::getId))
                    .forEach(participant -> participantRows.add(List.of(
                            String.valueOf(contract.getId()),
                            String.valueOf(participant.getId()))));
            allItems.addAll(contract.getItems());
        }
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.CONTRACT_PARTICIPANTS),
                CsvFileNames.CONTRACT_PARTICIPANTS_HEADER, participantRows);
        counts.put(CsvFileNames.CONTRACT_PARTICIPANTS, participantRows.size());

        List<List<String>> itemRows = allItems.stream()
                .sorted(Comparator.comparing(ContractItem::getId))
                .map(item -> List.of(
                        String.valueOf(item.getId()),
                        String.valueOf(item.getContract().getId()),
                        String.valueOf(item.getOfferedService().getId()),
                        item.getUnitPrice().toPlainString(),
                        item.getPricingType().name(),
                        String.valueOf(item.getQuantity()),
                        item.getServiceDate().toString(),
                        item.getWalletAmountApplied().toPlainString()))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.CONTRACT_ITEMS),
                CsvFileNames.CONTRACT_ITEMS_HEADER, itemRows);
        counts.put(CsvFileNames.CONTRACT_ITEMS, itemRows.size());

        List<ContractWallet> wallets = contractWalletRepository.findAll().stream()
                .sorted(Comparator.comparing(ContractWallet::getId))
                .toList();
        List<List<String>> walletRows = wallets.stream()
                .map(w -> List.of(
                        String.valueOf(w.getId()),
                        String.valueOf(w.getContract().getId()),
                        w.getInitialAmount().toPlainString(),
                        w.getBalance().toPlainString()))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.CONTRACT_WALLETS),
                CsvFileNames.CONTRACT_WALLETS_HEADER, walletRows);
        counts.put(CsvFileNames.CONTRACT_WALLETS, walletRows.size());

        List<WalletTransaction> transactions = walletTransactionRepository.findAll().stream()
                .sorted(Comparator.comparing(WalletTransaction::getId))
                .toList();
        List<List<String>> txRows = transactions.stream()
                .map(tx -> List.of(
                        String.valueOf(tx.getId()),
                        String.valueOf(tx.getWallet().getId()),
                        String.valueOf(tx.getContractItem().getId()),
                        tx.getAmount().toPlainString(),
                        tx.getTransactionDate().toString()))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.WALLET_TRANSACTIONS),
                CsvFileNames.WALLET_TRANSACTIONS_HEADER, txRows);
        counts.put(CsvFileNames.WALLET_TRANSACTIONS, txRows.size());

        List<Charge> charges = chargeRepository.findAll().stream()
                .sorted(Comparator.comparing(Charge::getId))
                .toList();
        List<List<String>> chargeRows = charges.stream()
                .map(ch -> List.of(
                        String.valueOf(ch.getId()),
                        String.valueOf(ch.getContract().getId()),
                        ch.getAmount().toPlainString(),
                        ch.getDueDate().toString()))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.CHARGES),
                CsvFileNames.CHARGES_HEADER, chargeRows);
        counts.put(CsvFileNames.CHARGES, chargeRows.size());

        List<Payment> payments = paymentRepository.findAll().stream()
                .sorted(Comparator.comparing(Payment::getId))
                .toList();
        List<List<String>> paymentRows = payments.stream()
                .map(p -> List.of(
                        String.valueOf(p.getId()),
                        String.valueOf(p.getCharge().getId()),
                        p.getAmount().toPlainString(),
                        p.getPaymentDate().toString(),
                        nullToEmpty(p.getMethod())))
                .toList();
        CsvCodec.writeCsv(directory.resolve(CsvFileNames.PAYMENTS),
                CsvFileNames.PAYMENTS_HEADER, paymentRows);
        counts.put(CsvFileNames.PAYMENTS, paymentRows.size());

        return new CsvTransferSummary(directory, counts);
    }

    @Override
    @Transactional
    public CsvTransferSummary importAll(Path directory) {
        if (!Files.isDirectory(directory)) {
            throw new CsvException("Import directory does not exist: " + directory);
        }

        // Phase 1: Parse and validate all CSV files before mutating the database.
        List<AgencyRow> agencyRows = parseAgencies(directory.resolve(CsvFileNames.TRAVEL_AGENCIES));
        List<PersonRow> personRows = parsePeople(directory.resolve(CsvFileNames.PEOPLE));
        List<ProviderRow> providerRows = parseProviders(directory.resolve(CsvFileNames.SERVICE_PROVIDERS));
        List<HolidayRow> holidayRows = parseHolidays(directory.resolve(CsvFileNames.HOLIDAYS));
        List<ServiceRow> serviceRows = parseServices(directory.resolve(CsvFileNames.OFFERED_SERVICES));
        List<OfferingRow> offeringRows = parseOfferings(directory.resolve(CsvFileNames.HOLIDAY_OFFERINGS));
        List<ContractRow> contractRows = parseContracts(directory.resolve(CsvFileNames.CONTRACTS));
        List<ParticipantRow> participantRows = parseParticipants(directory.resolve(CsvFileNames.CONTRACT_PARTICIPANTS));
        List<ContractItemRow> itemRows = parseContractItems(directory.resolve(CsvFileNames.CONTRACT_ITEMS));
        List<WalletRow> walletRows = parseWallets(directory.resolve(CsvFileNames.CONTRACT_WALLETS));
        List<WalletTransactionRow> txRows = parseWalletTransactions(directory.resolve(CsvFileNames.WALLET_TRANSACTIONS));
        List<ChargeRow> chargeRows = parseCharges(directory.resolve(CsvFileNames.CHARGES));
        List<PaymentRow> paymentRows = parsePayments(directory.resolve(CsvFileNames.PAYMENTS));

        validateIntegrity(
                agencyRows, personRows, providerRows, holidayRows, serviceRows, offeringRows,
                contractRows, participantRows, itemRows, walletRows, txRows, chargeRows, paymentRows);

        // Phase 2: Clear existing tables in FK-safe order. Provider accounts (app_user)
        // reference service_provider, so the link is detached first and restored by
        // provider name after the import (accounts and roles are not part of the CSV snapshot).
        Map<String, String> providerNameByUsername = detachProviderUsers();
        clearDatabase();

        // Phase 3: Persist records in FK dependency order with CSV-ID -> DB-entity remapping.
        Map<Long, TravelAgency> agencyByCsvId = new LinkedHashMap<>();
        for (AgencyRow row : agencyRows) {
            TravelAgency saved = travelAgencyRepository.save(new TravelAgency(row.name()));
            agencyByCsvId.put(row.id(), saved);
        }

        Map<Long, Person> personByCsvId = new LinkedHashMap<>();
        for (PersonRow row : personRows) {
            Person saved = personRepository.save(new Person(row.firstName(), row.lastName()));
            personByCsvId.put(row.id(), saved);
        }

        Map<Long, ServiceProvider> providerByCsvId = new LinkedHashMap<>();
        for (ProviderRow row : providerRows) {
            ServiceProvider saved = serviceProviderRepository.save(new ServiceProvider(row.name(), row.description()));
            providerByCsvId.put(row.id(), saved);
        }

        Map<Long, Holiday> holidayByCsvId = new LinkedHashMap<>();
        for (HolidayRow row : holidayRows) {
            TravelAgency agency = agencyByCsvId.get(row.agencyId());
            Holiday saved = holidayRepository.save(new Holiday(
                    row.name(),
                    row.description(),
                    row.startDate(),
                    row.place(),
                    row.holidayType(),
                    row.basePricePerPerson(),
                    row.walletLimitPerPerson(),
                    agency));
            holidayByCsvId.put(row.id(), saved);
        }

        Map<Long, OfferedService> serviceByCsvId = new LinkedHashMap<>();
        for (ServiceRow row : serviceRows) {
            ServiceProvider provider = providerByCsvId.get(row.providerId());
            OfferedService saved = offeredServiceRepository.save(new OfferedService(
                    row.name(), row.description(), row.price(), row.pricingType(), provider));
            serviceByCsvId.put(row.id(), saved);
        }

        for (OfferingRow row : offeringRows) {
            Holiday holiday = holidayByCsvId.get(row.holidayId());
            OfferedService service = serviceByCsvId.get(row.offeredServiceId());
            holidayOfferingRepository.save(new HolidayOffering(holiday, service, row.offeringType()));
        }

        Map<Long, Contract> contractByCsvId = new LinkedHashMap<>();
        for (ContractRow row : contractRows) {
            TravelAgency agency = agencyByCsvId.get(row.agencyId());
            Person client = personByCsvId.get(row.clientId());
            Holiday holiday = holidayByCsvId.get(row.holidayId());
            Contract contract = new Contract(row.number(), agency, client, holiday);
            contract.setHolidayBasePricePerPerson(row.holidayBasePricePerPerson());
            contract.setCancelled(row.cancelled());
            contractByCsvId.put(row.id(), contract);
        }

        for (ParticipantRow row : participantRows) {
            Contract contract = contractByCsvId.get(row.contractId());
            Person participant = personByCsvId.get(row.personId());
            contract.getParticipants().add(participant);
        }

        Map<Long, ContractItem> itemByCsvId = new LinkedHashMap<>();
        for (ContractItemRow row : itemRows) {
            Contract contract = contractByCsvId.get(row.contractId());
            OfferedService service = serviceByCsvId.get(row.offeredServiceId());
            ContractItem item = new ContractItem(
                    contract,
                    service,
                    row.unitPrice(),
                    row.pricingType(),
                    row.quantity(),
                    row.serviceDate(),
                    row.walletAmountApplied());
            contract.getItems().add(item);
            itemByCsvId.put(row.id(), item);
        }

        Map<Long, Charge> chargeByCsvId = new LinkedHashMap<>();
        for (ChargeRow row : chargeRows) {
            Contract contract = contractByCsvId.get(row.contractId());
            Charge charge = new Charge(contract, row.amount(), row.dueDate());
            contract.getCharges().add(charge);
            chargeByCsvId.put(row.id(), charge);
        }

        for (PaymentRow row : paymentRows) {
            Charge charge = chargeByCsvId.get(row.chargeId());
            charge.getPayments().add(new Payment(
                    charge, row.amount(), row.paymentDate(), row.method()));
        }

        for (Contract contract : contractByCsvId.values()) {
            contractRepository.save(contract);
        }
        entityManager.flush();

        Map<Long, ContractWallet> walletByCsvId = new LinkedHashMap<>();
        for (WalletRow row : walletRows) {
            Contract contract = contractByCsvId.get(row.contractId());
            ContractWallet wallet = new ContractWallet(contract, row.initialAmount());
            BigDecimal used = row.initialAmount().subtract(row.balance());
            if (used.compareTo(BigDecimal.ZERO) > 0) {
                wallet.debitUpTo(used);
            }
            ContractWallet saved = contractWalletRepository.save(wallet);
            walletByCsvId.put(row.id(), saved);
        }
        entityManager.flush();

        for (WalletTransactionRow row : txRows) {
            ContractWallet wallet = walletByCsvId.get(row.walletId());
            ContractItem item = itemByCsvId.get(row.contractItemId());
            walletTransactionRepository.save(new WalletTransaction(
                    wallet, item, row.amount(), row.transactionDate()));
        }
        entityManager.flush();

        reattachProviderUsers(providerNameByUsername);

        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put(CsvFileNames.TRAVEL_AGENCIES, agencyRows.size());
        counts.put(CsvFileNames.PEOPLE, personRows.size());
        counts.put(CsvFileNames.SERVICE_PROVIDERS, providerRows.size());
        counts.put(CsvFileNames.HOLIDAYS, holidayRows.size());
        counts.put(CsvFileNames.OFFERED_SERVICES, serviceRows.size());
        counts.put(CsvFileNames.HOLIDAY_OFFERINGS, offeringRows.size());
        counts.put(CsvFileNames.CONTRACTS, contractRows.size());
        counts.put(CsvFileNames.CONTRACT_PARTICIPANTS, participantRows.size());
        counts.put(CsvFileNames.CONTRACT_ITEMS, itemRows.size());
        counts.put(CsvFileNames.CONTRACT_WALLETS, walletRows.size());
        counts.put(CsvFileNames.WALLET_TRANSACTIONS, txRows.size());
        counts.put(CsvFileNames.CHARGES, chargeRows.size());
        counts.put(CsvFileNames.PAYMENTS, paymentRows.size());

        return new CsvTransferSummary(directory, counts);
    }

    private Map<String, String> detachProviderUsers() {
        Map<String, String> providerNameByUsername = new LinkedHashMap<>();
        for (User user : userRepository.findAll()) {
            if (user.getProvider() != null) {
                providerNameByUsername.put(user.getUsername(), user.getProvider().getName());
                user.setProvider(null);
                userRepository.save(user);
            }
        }
        entityManager.flush();
        return providerNameByUsername;
    }

    private void reattachProviderUsers(Map<String, String> providerNameByUsername) {
        providerNameByUsername.forEach((username, providerName) -> {
            Optional<User> user = userRepository.findByUsername(username);
            Optional<ServiceProvider> provider = serviceProviderRepository.findByNameIgnoreCase(providerName);
            if (user.isPresent() && provider.isPresent()) {
                user.get().setProvider(provider.get());
                userRepository.save(user.get());
            }
        });
        entityManager.flush();
    }

    private void clearDatabase() {
        walletTransactionRepository.deleteAll();
        contractWalletRepository.deleteAll();
        entityManager.flush();

        List<Contract> existingContracts = contractRepository.findAll();
        for (Contract contract : existingContracts) {
            contract.getParticipants().clear();
        }
        contractRepository.deleteAll(existingContracts);
        entityManager.flush();

        holidayOfferingRepository.deleteAll();
        entityManager.flush();

        holidayRepository.deleteAll();
        offeredServiceRepository.deleteAll();
        serviceProviderRepository.deleteAll();
        personRepository.deleteAll();
        travelAgencyRepository.deleteAll();
        entityManager.flush();
        entityManager.clear();
    }

    private List<AgencyRow> parseAgencies(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.TRAVEL_AGENCIES_HEADER);
        List<AgencyRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            String name = requireNonBlank(row.get(1), file, i + 1, "name");
            result.add(new AgencyRow(id, name));
        }
        return result;
    }

    private List<PersonRow> parsePeople(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.PEOPLE_HEADER);
        List<PersonRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            String firstName = requireNonBlank(row.get(1), file, i + 1, "first_name");
            String lastName = requireNonBlank(row.get(2), file, i + 1, "last_name");
            result.add(new PersonRow(id, firstName, lastName));
        }
        return result;
    }

    private List<ProviderRow> parseProviders(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.SERVICE_PROVIDERS_HEADER);
        List<ProviderRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            String name = requireNonBlank(row.get(1), file, i + 1, "name");
            String description = emptyToNull(row.get(2));
            result.add(new ProviderRow(id, name, description));
        }
        return result;
    }

    private List<HolidayRow> parseHolidays(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.HOLIDAYS_HEADER);
        List<HolidayRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            String name = requireNonBlank(row.get(1), file, i + 1, "name");
            String description = emptyToNull(row.get(2));
            LocalDate startDate = parseLocalDate(row.get(3), file, i + 1, "start_date");
            String place = requireNonBlank(row.get(4), file, i + 1, "place");
            HolidayType holidayType = parseHolidayType(row.get(5), file, i + 1, "holiday_type");
            BigDecimal basePricePerPerson = parseBigDecimal(row.get(6), file, i + 1, "base_price_per_person");
            BigDecimal walletLimitPerPerson = parseOptionalBigDecimal(row.get(7), file, i + 1, "wallet_limit_per_person");
            long agencyId = parseLong(row.get(8), file, i + 1, "agency_id");
            result.add(new HolidayRow(id, name, description, startDate, place, holidayType,
                    basePricePerPerson, walletLimitPerPerson, agencyId));
        }
        return result;
    }

    private List<ServiceRow> parseServices(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.OFFERED_SERVICES_HEADER);
        List<ServiceRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            String name = requireNonBlank(row.get(1), file, i + 1, "name");
            String description = emptyToNull(row.get(2));
            BigDecimal price = parseBigDecimal(row.get(3), file, i + 1, "price");
            PricingType pricingType = parsePricingType(row.get(4), file, i + 1, "pricing_type");
            long providerId = parseLong(row.get(5), file, i + 1, "provider_id");
            result.add(new ServiceRow(id, name, description, price, pricingType, providerId));
        }
        return result;
    }

    private List<OfferingRow> parseOfferings(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.HOLIDAY_OFFERINGS_HEADER);
        List<OfferingRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long holidayId = parseLong(row.get(0), file, i + 1, "holiday_id");
            long offeredServiceId = parseLong(row.get(1), file, i + 1, "offered_service_id");
            OfferingType offeringType = parseOfferingType(row.get(2), file, i + 1, "offering_type");
            result.add(new OfferingRow(holidayId, offeredServiceId, offeringType));
        }
        return result;
    }

    private List<ContractRow> parseContracts(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.CONTRACTS_HEADER);
        List<ContractRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            String number = requireNonBlank(row.get(1), file, i + 1, "number");
            long agencyId = parseLong(row.get(2), file, i + 1, "agency_id");
            long clientId = parseLong(row.get(3), file, i + 1, "client_id");
            long holidayId = parseLong(row.get(4), file, i + 1, "holiday_id");
            BigDecimal holidayBasePricePerPerson = parseBigDecimal(row.get(5), file, i + 1, "holiday_base_price_per_person");
            boolean cancelled = parseBoolean(row.get(6), file, i + 1, "cancelled");
            result.add(new ContractRow(id, number, agencyId, clientId, holidayId, holidayBasePricePerPerson, cancelled));
        }
        return result;
    }

    private List<ParticipantRow> parseParticipants(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.CONTRACT_PARTICIPANTS_HEADER);
        List<ParticipantRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long contractId = parseLong(row.get(0), file, i + 1, "contract_id");
            long personId = parseLong(row.get(1), file, i + 1, "person_id");
            result.add(new ParticipantRow(contractId, personId));
        }
        return result;
    }

    private List<ContractItemRow> parseContractItems(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.CONTRACT_ITEMS_HEADER);
        List<ContractItemRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            long contractId = parseLong(row.get(1), file, i + 1, "contract_id");
            long offeredServiceId = parseLong(row.get(2), file, i + 1, "offered_service_id");
            BigDecimal unitPrice = parseBigDecimal(row.get(3), file, i + 1, "unit_price");
            PricingType pricingType = parsePricingType(row.get(4), file, i + 1, "pricing_type");
            int quantity = parseInt(row.get(5), file, i + 1, "quantity");
            LocalDate serviceDate = parseLocalDate(row.get(6), file, i + 1, "service_date");
            BigDecimal walletAmountApplied = parseBigDecimal(row.get(7), file, i + 1, "wallet_amount_applied");
            result.add(new ContractItemRow(id, contractId, offeredServiceId, unitPrice,
                    pricingType, quantity, serviceDate, walletAmountApplied));
        }
        return result;
    }

    private List<WalletRow> parseWallets(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.CONTRACT_WALLETS_HEADER);
        List<WalletRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            long contractId = parseLong(row.get(1), file, i + 1, "contract_id");
            BigDecimal initialAmount = parseBigDecimal(row.get(2), file, i + 1, "initial_amount");
            BigDecimal balance = parseBigDecimal(row.get(3), file, i + 1, "balance");
            result.add(new WalletRow(id, contractId, initialAmount, balance));
        }
        return result;
    }

    private List<WalletTransactionRow> parseWalletTransactions(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.WALLET_TRANSACTIONS_HEADER);
        List<WalletTransactionRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            long walletId = parseLong(row.get(1), file, i + 1, "wallet_id");
            long contractItemId = parseLong(row.get(2), file, i + 1, "contract_item_id");
            BigDecimal amount = parseBigDecimal(row.get(3), file, i + 1, "amount");
            LocalDate transactionDate = parseLocalDate(row.get(4), file, i + 1, "transaction_date");
            result.add(new WalletTransactionRow(id, walletId, contractItemId, amount, transactionDate));
        }
        return result;
    }

    private List<ChargeRow> parseCharges(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.CHARGES_HEADER);
        List<ChargeRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            long contractId = parseLong(row.get(1), file, i + 1, "contract_id");
            BigDecimal amount = parseBigDecimal(row.get(2), file, i + 1, "amount");
            LocalDate dueDate = parseLocalDate(row.get(3), file, i + 1, "due_date");
            result.add(new ChargeRow(id, contractId, amount, dueDate));
        }
        return result;
    }

    private List<PaymentRow> parsePayments(Path file) {
        List<List<String>> rows = CsvCodec.readCsv(file, CsvFileNames.PAYMENTS_HEADER);
        List<PaymentRow> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            long id = parseLong(row.get(0), file, i + 1, "id");
            long chargeId = parseLong(row.get(1), file, i + 1, "charge_id");
            BigDecimal amount = parseBigDecimal(row.get(2), file, i + 1, "amount");
            LocalDate paymentDate = parseLocalDate(row.get(3), file, i + 1, "payment_date");
            String method = emptyToNull(row.get(4));
            result.add(new PaymentRow(id, chargeId, amount, paymentDate, method));
        }
        return result;
    }

    private void validateIntegrity(
            List<AgencyRow> agencyRows,
            List<PersonRow> personRows,
            List<ProviderRow> providerRows,
            List<HolidayRow> holidayRows,
            List<ServiceRow> serviceRows,
            List<OfferingRow> offeringRows,
            List<ContractRow> contractRows,
            List<ParticipantRow> participantRows,
            List<ContractItemRow> itemRows,
            List<WalletRow> walletRows,
            List<WalletTransactionRow> txRows,
            List<ChargeRow> chargeRows,
            List<PaymentRow> paymentRows) {

        var agencyIds = collectUniqueIds(agencyRows.stream().map(AgencyRow::id).toList(), CsvFileNames.TRAVEL_AGENCIES);
        var personIds = collectUniqueIds(personRows.stream().map(PersonRow::id).toList(), CsvFileNames.PEOPLE);
        var providerIds = collectUniqueIds(providerRows.stream().map(ProviderRow::id).toList(), CsvFileNames.SERVICE_PROVIDERS);
        var holidayIds = collectUniqueIds(holidayRows.stream().map(HolidayRow::id).toList(), CsvFileNames.HOLIDAYS);
        var serviceIds = collectUniqueIds(serviceRows.stream().map(ServiceRow::id).toList(), CsvFileNames.OFFERED_SERVICES);
        var contractIds = collectUniqueIds(contractRows.stream().map(ContractRow::id).toList(), CsvFileNames.CONTRACTS);
        var itemIds = collectUniqueIds(itemRows.stream().map(ContractItemRow::id).toList(), CsvFileNames.CONTRACT_ITEMS);
        var walletIds = collectUniqueIds(walletRows.stream().map(WalletRow::id).toList(), CsvFileNames.CONTRACT_WALLETS);
        collectUniqueIds(txRows.stream().map(WalletTransactionRow::id).toList(), CsvFileNames.WALLET_TRANSACTIONS);
        var chargeIds = collectUniqueIds(chargeRows.stream().map(ChargeRow::id).toList(), CsvFileNames.CHARGES);
        collectUniqueIds(paymentRows.stream().map(PaymentRow::id).toList(), CsvFileNames.PAYMENTS);

        for (HolidayRow row : holidayRows) {
            requireExists(agencyIds, row.agencyId(), CsvFileNames.HOLIDAYS, "agency_id");
        }
        for (ServiceRow row : serviceRows) {
            requireExists(providerIds, row.providerId(), CsvFileNames.OFFERED_SERVICES, "provider_id");
        }
        for (OfferingRow row : offeringRows) {
            requireExists(holidayIds, row.holidayId(), CsvFileNames.HOLIDAY_OFFERINGS, "holiday_id");
            requireExists(serviceIds, row.offeredServiceId(), CsvFileNames.HOLIDAY_OFFERINGS, "offered_service_id");
        }
        for (ContractRow row : contractRows) {
            requireExists(agencyIds, row.agencyId(), CsvFileNames.CONTRACTS, "agency_id");
            requireExists(personIds, row.clientId(), CsvFileNames.CONTRACTS, "client_id");
            requireExists(holidayIds, row.holidayId(), CsvFileNames.CONTRACTS, "holiday_id");
        }
        for (ParticipantRow row : participantRows) {
            requireExists(contractIds, row.contractId(), CsvFileNames.CONTRACT_PARTICIPANTS, "contract_id");
            requireExists(personIds, row.personId(), CsvFileNames.CONTRACT_PARTICIPANTS, "person_id");
        }
        for (ContractItemRow row : itemRows) {
            requireExists(contractIds, row.contractId(), CsvFileNames.CONTRACT_ITEMS, "contract_id");
            requireExists(serviceIds, row.offeredServiceId(), CsvFileNames.CONTRACT_ITEMS, "offered_service_id");
        }
        for (WalletRow row : walletRows) {
            requireExists(contractIds, row.contractId(), CsvFileNames.CONTRACT_WALLETS, "contract_id");
        }
        for (WalletTransactionRow row : txRows) {
            requireExists(walletIds, row.walletId(), CsvFileNames.WALLET_TRANSACTIONS, "wallet_id");
            requireExists(itemIds, row.contractItemId(), CsvFileNames.WALLET_TRANSACTIONS, "contract_item_id");
        }
        for (ChargeRow row : chargeRows) {
            requireExists(contractIds, row.contractId(), CsvFileNames.CHARGES, "contract_id");
        }
        for (PaymentRow row : paymentRows) {
            requireExists(chargeIds, row.chargeId(), CsvFileNames.PAYMENTS, "charge_id");
        }
    }

    private static java.util.Set<Long> collectUniqueIds(List<Long> ids, String fileName) {
        java.util.Set<Long> unique = new java.util.HashSet<>();
        for (Long id : ids) {
            if (!unique.add(id)) {
                throw new CsvException("Duplicate id " + id + " in " + fileName);
            }
        }
        return unique;
    }

    private static void requireExists(java.util.Set<Long> validIds, long id, String fileName, String column) {
        if (!validIds.contains(id)) {
            throw new CsvException("Invalid foreign key " + column + "=" + id + " in " + fileName);
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String emptyToNull(String value) {
        return (value == null || value.isEmpty()) ? null : value;
    }

    private static String requireNonBlank(String value, Path file, int row, String column) {
        if (value == null || value.isBlank()) {
            throw new CsvException("Missing required value for '" + column
                    + "' in " + file.getFileName() + " at row " + row);
        }
        return value;
    }

    private static long parseLong(String value, Path file, int row, String column) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new CsvException("Invalid long value '" + value + "' for '" + column
                    + "' in " + file.getFileName() + " at row " + row, e);
        }
    }

    private static int parseInt(String value, Path file, int row, String column) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new CsvException("Invalid int value '" + value + "' for '" + column
                    + "' in " + file.getFileName() + " at row " + row, e);
        }
    }

    private static BigDecimal parseBigDecimal(String value, Path file, int row, String column) {
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw new CsvException("Invalid decimal value '" + value + "' for '" + column
                    + "' in " + file.getFileName() + " at row " + row, e);
        }
    }

    private static BigDecimal parseOptionalBigDecimal(String value, Path file, int row, String column) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parseBigDecimal(value, file, row, column);
    }

    private static boolean parseBoolean(String value, Path file, int row, String column) {
        String normalized = value.trim();
        if ("true".equalsIgnoreCase(normalized)) {
            return true;
        }
        if ("false".equalsIgnoreCase(normalized)) {
            return false;
        }
        throw new CsvException("Invalid boolean value '" + value + "' for '" + column
                + "' in " + file.getFileName() + " at row " + row);
    }

    private static PricingType parsePricingType(String value, Path file, int row, String column) {
        try {
            return PricingType.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw new CsvException("Invalid PricingType '" + value + "' for '" + column
                    + "' in " + file.getFileName() + " at row " + row, e);
        }
    }

    private static HolidayType parseHolidayType(String value, Path file, int row, String column) {
        try {
            return HolidayType.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw new CsvException("Invalid HolidayType '" + value + "' for '" + column
                    + "' in " + file.getFileName() + " at row " + row, e);
        }
    }

    private static OfferingType parseOfferingType(String value, Path file, int row, String column) {
        try {
            return OfferingType.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw new CsvException("Invalid OfferingType '" + value + "' for '" + column
                    + "' in " + file.getFileName() + " at row " + row, e);
        }
    }

    private static LocalDate parseLocalDate(String value, Path file, int row, String column) {
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new CsvException("Invalid ISO date '" + value + "' for '" + column
                    + "' in " + file.getFileName() + " at row " + row, e);
        }
    }

    private record AgencyRow(long id, String name) {}
    private record PersonRow(long id, String firstName, String lastName) {}
    private record ProviderRow(long id, String name, String description) {}
    private record HolidayRow(long id, String name, String description, LocalDate startDate, String place,
                              HolidayType holidayType, BigDecimal basePricePerPerson,
                              BigDecimal walletLimitPerPerson, long agencyId) {}
    private record ServiceRow(long id, String name, String description, BigDecimal price,
                              PricingType pricingType, long providerId) {}
    private record OfferingRow(long holidayId, long offeredServiceId, OfferingType offeringType) {}
    private record ContractRow(long id, String number, long agencyId, long clientId, long holidayId,
                               BigDecimal holidayBasePricePerPerson, boolean cancelled) {}
    private record ParticipantRow(long contractId, long personId) {}
    private record ContractItemRow(long id, long contractId, long offeredServiceId, BigDecimal unitPrice,
                                   PricingType pricingType, int quantity, LocalDate serviceDate,
                                   BigDecimal walletAmountApplied) {}
    private record WalletRow(long id, long contractId, BigDecimal initialAmount, BigDecimal balance) {}
    private record WalletTransactionRow(long id, long walletId, long contractItemId, BigDecimal amount,
                                        LocalDate transactionDate) {}
    private record ChargeRow(long id, long contractId, BigDecimal amount, LocalDate dueDate) {}
    private record PaymentRow(long id, long chargeId, BigDecimal amount, LocalDate paymentDate, String method) {}
}