package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.catalog.OfferedService;

import java.util.Optional;
import java.util.List;

public interface OfferedServiceRepository extends JpaRepository<OfferedService, Long> {
    Optional<OfferedService> findByNameIgnoreCase(String name);
    List<OfferedService> findByProviderId(Long providerId);
}


