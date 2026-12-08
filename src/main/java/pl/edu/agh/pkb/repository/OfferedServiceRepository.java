package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.catalog.OfferedService;

import java.util.Optional;

public interface OfferedServiceRepository extends JpaRepository<OfferedService, Long> {
    Optional<OfferedService> findByNameIgnoreCase(String name);
}


