package pl.edu.agh.pkb.model.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Index;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.common.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "holiday", indexes = @Index(name = "idx_holiday_agency", columnList = "agency_id"))
public class Holiday extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(nullable = false, length = 255)
    private String place;

    @Enumerated(EnumType.STRING)
    @Column(name = "holiday_type", nullable = false, length = 30)
    private HolidayType type;

    @Column(name = "base_price_per_person", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePricePerPerson;

    @Column(name = "wallet_limit_per_person", precision = 10, scale = 2)
    private BigDecimal walletLimitPerPerson;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agency_id", nullable = false)
    private TravelAgency agency;

    @OneToMany(mappedBy = "holiday")
    private List<HolidayOffering> offerings = new ArrayList<>();

    protected Holiday() {
    }

    public Holiday(String name, String description, LocalDate startDate, String place, HolidayType type,
                   BigDecimal basePricePerPerson, TravelAgency agency) {
        this(name, description, startDate, place, type, basePricePerPerson, null, agency);
    }

    public Holiday(String name, String description, LocalDate startDate, String place, HolidayType type,
                   BigDecimal basePricePerPerson, BigDecimal walletLimitPerPerson, TravelAgency agency) {
        this.name = name;
        this.description = description;
        this.startDate = startDate;
        this.place = place;
        this.type = type;
        this.basePricePerPerson = basePricePerPerson;
        this.walletLimitPerPerson = walletLimitPerPerson;
        this.agency = agency;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public String getPlace() {
        return place;
    }

    public void setPlace(String place) {
        this.place = place;
    }

    public HolidayType getType() {
        return type;
    }

    public void setType(HolidayType type) {
        this.type = type;
    }

    public BigDecimal getBasePricePerPerson() {
        return basePricePerPerson;
    }

    public void setBasePricePerPerson(BigDecimal basePricePerPerson) {
        this.basePricePerPerson = basePricePerPerson;
    }

    public BigDecimal getWalletLimitPerPerson() {
        return walletLimitPerPerson;
    }

    public void setWalletLimitPerPerson(BigDecimal walletLimitPerPerson) {
        this.walletLimitPerPerson = walletLimitPerPerson;
    }

    public TravelAgency getAgency() {
        return agency;
    }

    public void setAgency(TravelAgency agency) {
        this.agency = agency;
    }

    public List<HolidayOffering> getOfferings() {
        return offerings;
    }

}


