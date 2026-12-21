package pl.edu.agh.pkb.service;

import org.springframework.stereotype.Service;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.catalog.HolidayType;
import pl.edu.agh.pkb.repository.HolidayRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class HolidayService {
    private final HolidayRepository holidayRepository;
    private final TravelAgencyService travelAgencyService;

    public HolidayService(
            HolidayRepository holidayRepository,
            TravelAgencyService travelAgencyService) {
        this.holidayRepository = holidayRepository;
        this.travelAgencyService = travelAgencyService;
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

        holiday.setName(name);
        holiday.setDescription(description);
        holiday.setStartDate(startDate);
        holiday.setPlace(place);
        holiday.setType(type);
        holiday.setBasePricePerPerson(basePricePerPerson);
        holiday.setAgency(agency);

        return holidayRepository.save(holiday);
    }

    public void delete(Long id) {
        Holiday holiday = getById(id);
        holidayRepository.delete(holiday);
    }
}