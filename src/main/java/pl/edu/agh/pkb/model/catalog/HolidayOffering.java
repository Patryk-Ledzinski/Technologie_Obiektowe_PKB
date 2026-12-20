package pl.edu.agh.pkb.model.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import jakarta.persistence.Index;

@Entity
@Table(name = "holiday_offering", indexes = {@Index(name = "idx_offering_holiday", columnList = "holiday_id"), @Index(name = "idx_offering_service", columnList = "offered_service_id")})
public class HolidayOffering {
    @EmbeddedId
    private HolidayOfferingId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("holidayId")
    @JoinColumn(name = "holiday_id", nullable = false)
    private Holiday holiday;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("offeredServiceId")
    @JoinColumn(name = "offered_service_id", nullable = false)
    private OfferedService offeredService;

    @Enumerated(EnumType.STRING)
    @Column(name = "offering_type", nullable = false, length = 30)
    private OfferingType offeringType;

    protected HolidayOffering() {
    }

    public HolidayOffering(Holiday holiday, OfferedService offeredService, OfferingType offeringType) {
        this.holiday = holiday;
        this.offeredService = offeredService;
        this.offeringType = offeringType;
        this.id = new HolidayOfferingId(holiday.getId(), offeredService.getId());
    }

    public Holiday getHoliday() {
        return holiday;
    }

    public OfferedService getOfferedService() {
        return offeredService;
    }

    public OfferingType getOfferingType() {
        return offeringType;
    }

    public void setOfferingType(OfferingType offeringType) {
        this.offeringType = offeringType;
    }
}


