package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.agency.TravelAgency;

import java.util.Optional;

public interface TravelAgencyRepository extends JpaRepository<TravelAgency, Long> {
    Optional<TravelAgency> findByNameIgnoreCase(String name);
}


