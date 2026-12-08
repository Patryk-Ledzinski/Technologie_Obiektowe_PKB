package pl.edu.agh.pkb.service;

import org.springframework.stereotype.Service;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.repository.TravelAgencyRepository;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class TravelAgencyService {
    private final TravelAgencyRepository travelAgencyRepository;

    public TravelAgencyService(TravelAgencyRepository travelAgencyRepository) {
        this.travelAgencyRepository = travelAgencyRepository;
    }

    public List<TravelAgency> getAll() {
        return travelAgencyRepository.findAll();
    }

    public TravelAgency getById(Long id) {
        return travelAgencyRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException(
                        "Travel agency not found: " + id));
    }

    public TravelAgency create(TravelAgency agency) {
        if (agency.getId() != null) {
            throw new IllegalArgumentException("A new travel agency must not have an ID");
        }

        return travelAgencyRepository.save(agency);
    }

    public TravelAgency update(Long id, String name) {
        TravelAgency agency = getById(id);
        agency.setName(name);
        return travelAgencyRepository.save(agency);
    }

    public void delete(Long id) {
        TravelAgency agency = getById(id);
        travelAgencyRepository.delete(agency);
    }
}
