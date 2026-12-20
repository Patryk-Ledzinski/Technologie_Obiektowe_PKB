package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.catalog.HolidayOffering;
import pl.edu.agh.pkb.model.catalog.HolidayOfferingId;
import pl.edu.agh.pkb.model.catalog.OfferingType;

import java.util.List;

public interface HolidayOfferingRepository extends JpaRepository<HolidayOffering, HolidayOfferingId> {
    List<HolidayOffering> findByHolidayId(Long holidayId);
    List<HolidayOffering> findByHolidayIdAndOfferingType(Long holidayId, OfferingType offeringType);
}
