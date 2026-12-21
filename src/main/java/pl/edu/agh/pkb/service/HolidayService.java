package pl.edu.agh.pkb.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayType;
import pl.edu.agh.pkb.model.catalog.HolidayOffering;
import pl.edu.agh.pkb.model.catalog.HolidayOfferingId;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.OfferingType;
import pl.edu.agh.pkb.repository.HolidayRepository;
import pl.edu.agh.pkb.repository.HolidayOfferingRepository;
import pl.edu.agh.pkb.repository.OfferedServiceRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional
public class HolidayService {
    private final HolidayRepository holidayRepository;
    private final TravelAgencyService travelAgencyService;
    private final HolidayOfferingRepository holidayOfferingRepository;
    private final OfferedServiceRepository offeredServiceRepository;

    public HolidayService(
            HolidayRepository holidayRepository,
            TravelAgencyService travelAgencyService,
            HolidayOfferingRepository holidayOfferingRepository,
            OfferedServiceRepository offeredServiceRepository) {
        this.holidayRepository = holidayRepository;
        this.travelAgencyService = travelAgencyService;
        this.holidayOfferingRepository = holidayOfferingRepository;
        this.offeredServiceRepository = offeredServiceRepository;
    }

    public Holiday create(
            String name, String description, LocalDate startDate, String place,
            HolidayType type, BigDecimal basePricePerPerson, Long agencyId) {
        return create(name, description, startDate, place, type, basePricePerPerson, null, agencyId);
    }

    public Holiday create(
            String name, String description, LocalDate startDate, String place,
            HolidayType type, BigDecimal basePricePerPerson, BigDecimal walletLimitPerPerson,
            Long agencyId) {
        validate(name, startDate, place, type,
                basePricePerPerson, walletLimitPerPerson);
        TravelAgency agency = travelAgencyService.getById(agencyId);
        Holiday holiday = new Holiday(
                name, description, startDate, place, type,
                basePricePerPerson, walletLimitPerPerson, agency);
        return holidayRepository.save(holiday);
    }

    public Holiday getById(Long id) {
        var result = holidayRepository.findById(id);
        return result.orElseThrow(() -> new NoSuchElementException("Holiday not found: " + id));
    }

    public List<Holiday> getAll() {
        return holidayRepository.findAll();
    }

    public Holiday update(
            Long id, String name, String description, LocalDate startDate, String place,
            HolidayType type, BigDecimal basePricePerPerson, Long agencyId) {
        Holiday holiday = getById(id);
        TravelAgency agency = travelAgencyService.getById(agencyId);

        validate(name, startDate, place, type,
                basePricePerPerson, holiday.getWalletLimitPerPerson());
        holiday.setName(name);
        holiday.setDescription(description);
        holiday.setStartDate(startDate);
        holiday.setPlace(place);
        holiday.setType(type);
        holiday.setBasePricePerPerson(basePricePerPerson);
        holiday.setAgency(agency);

        return holidayRepository.save(holiday);
    }

    public Holiday updateWalletLimit(Long id, BigDecimal walletLimit) {

        if (walletLimit != null && walletLimit.signum() < 0) {
            throw new IllegalArgumentException("Invalid wallet limit");
        }

        Holiday holiday = getById(id);
        holiday.setWalletLimitPerPerson(walletLimit);

        return holidayRepository.save(holiday);
    }

    public void delete(Long id) {
        Holiday holiday = getById(id);
        holidayRepository.delete(holiday);
    }

    public void removeService(Long holidayId, Long serviceId) {

        HolidayOfferingId id =
                new HolidayOfferingId(holidayId, serviceId);

        HolidayOffering offering = holidayOfferingRepository
                .findById(id)
                .orElseThrow(() -> new NoSuchElementException(
                        "Holiday offering not found"));

        holidayOfferingRepository.delete(offering);
    }

    public HolidayOffering assignService(
            Long holidayId, Long serviceId, OfferingType offeringType) {

        if (offeringType == null) {
            throw new IllegalArgumentException("Offering type is required");
        }

        Holiday holiday = getById(holidayId);

        OfferedService service = offeredServiceRepository
                .findById(serviceId)
                .orElseThrow(() -> new NoSuchElementException(
                        "Offered service not found: " + serviceId));

        HolidayOfferingId id =
                new HolidayOfferingId(holidayId, serviceId);

        HolidayOffering offering = holidayOfferingRepository
                .findById(id)
                .orElseGet(() -> new HolidayOffering(
                        holiday, service, offeringType));

        offering.setOfferingType(offeringType);

        return holidayOfferingRepository.save(offering);
    }

    private void validate(
            String name, LocalDate startDate, String place,
            HolidayType type, BigDecimal basePricePerPerson,
            BigDecimal walletLimitPerPerson) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Holiday name is required");
        }

        if (startDate == null) {
            throw new IllegalArgumentException("Start date is required");
        }

        if (place == null || place.isBlank()) {
            throw new IllegalArgumentException("Place is required");
        }

        if (type == null) {
            throw new IllegalArgumentException("Holiday type is required");
        }

        if (basePricePerPerson == null || basePricePerPerson.signum() < 0) {
            throw new IllegalArgumentException("Invalid base price");
        }

        if (walletLimitPerPerson != null && walletLimitPerPerson.signum() < 0) {
            throw new IllegalArgumentException("Invalid wallet limit");
        }
    }
}