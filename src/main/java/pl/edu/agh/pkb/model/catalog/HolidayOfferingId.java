package pl.edu.agh.pkb.model.catalog;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Column;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class HolidayOfferingId implements Serializable {

    @Column(name = "holiday_id")
    private Long holidayId;

    @Column(name = "offered_service_id")
    private Long offeredServiceId;

    protected HolidayOfferingId() {
    }

    public HolidayOfferingId(Long holidayId, Long offeredServiceId) {
        this.holidayId = holidayId;
        this.offeredServiceId = offeredServiceId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof HolidayOfferingId that)) return false;
        return Objects.equals(holidayId, that.holidayId) && Objects.equals(offeredServiceId, that.offeredServiceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(holidayId, offeredServiceId);
    }
}


