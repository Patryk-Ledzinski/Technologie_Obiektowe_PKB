package pl.edu.agh.pkb.service;

import org.springframework.stereotype.Service;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.repository.HolidayRepository;

import java.math.BigDecimal;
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
            String name, String description, BigDecimal basePrice,
            int maxParticipants, Long agencyId) {
        TravelAgency agency = travelAgencyService.getById(agencyId);
        Holiday holiday = new Holiday(
                name, description, basePrice, maxParticipants, agency);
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
            Long id, String name, String description, BigDecimal basePrice,
            int maxParticipants, Long agencyId) {
        Holiday holiday = getById(id);
        TravelAgency agency = travelAgencyService.getById(agencyId);

        holiday.setName(name);
        holiday.setDescription(description);
        holiday.setBasePrice(basePrice);
        holiday.setMaxParticipants(maxParticipants);
        holiday.setAgency(agency);

        return holidayRepository.save(holiday);
    }

    public void delete(Long id) {
        Holiday holiday = getById(id);
        holidayRepository.delete(holiday);
    }
}
