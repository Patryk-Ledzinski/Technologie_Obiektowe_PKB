package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.catalog.HolidayOffering;
import pl.edu.agh.pkb.model.catalog.HolidayOfferingId;

public interface HolidayOfferingRepository extends JpaRepository<HolidayOffering, HolidayOfferingId> {
}
