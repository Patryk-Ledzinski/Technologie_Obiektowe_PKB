package pl.edu.agh.pkb.model.contract;

import jakarta.persistence.*;
import pl.edu.agh.pkb.model.agency.TravelAgency;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.common.BaseEntity;
import pl.edu.agh.pkb.model.person.Person;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "contract", uniqueConstraints = @UniqueConstraint(name = "uk_contract_number", columnNames = "number"), indexes = {
        @Index(name = "idx_contract_client", columnList = "client_id"), @Index(name = "idx_contract_holiday", columnList = "holiday_id"),
        @Index(name = "idx_contract_agency", columnList = "agency_id"), @Index(name = "idx_contract_cancelled", columnList = "cancelled")})
public class Contract extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String number;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agency_id", nullable = false)
    private TravelAgency agency;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Person client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "holiday_id", nullable = false)
    private Holiday holiday;

    @Column(name = "holiday_base_price_per_person", nullable = false, precision = 10, scale = 2)
    private BigDecimal holidayBasePricePerPerson;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "contract_participant", joinColumns = @JoinColumn(name = "contract_id"), inverseJoinColumns = @JoinColumn(name = "person_id"),
            indexes = {@Index(name = "idx_participant_person", columnList = "person_id")})
    private List<Person> participants = new ArrayList<>();

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ContractItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Charge> charges = new ArrayList<>();

    @Column(nullable = false)
    private boolean cancelled;

    protected Contract() {
    }

    public Contract(String number, TravelAgency agency, Person client, Holiday holiday) {
        this.number = number;
        this.agency = agency;
        this.client = client;
        this.holiday = holiday;
        this.holidayBasePricePerPerson = holiday.getBasePricePerPerson();
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public TravelAgency getAgency() {
        return agency;
    }

    public Person getClient() {
        return client;
    }

    public Holiday getHoliday() {
        return holiday;
    }

    public BigDecimal getHolidayBasePricePerPerson() {
        return holidayBasePricePerPerson;
    }

    public void setHolidayBasePricePerPerson(BigDecimal holidayBasePricePerPerson) {
        this.holidayBasePricePerPerson = holidayBasePricePerPerson;
    }

    public int getTravelerCount() {
        return 1 + participants.size();
    }

    public BigDecimal getHolidayTotalPrice() {
        return holidayBasePricePerPerson.multiply(BigDecimal.valueOf(getTravelerCount()));
    }

    public BigDecimal getTotalPrice() {
        return items.stream()
                .map(ContractItem::getTotalPrice)
                .reduce(getHolidayTotalPrice(), BigDecimal::add);
    }

    public List<Person> getParticipants() {
        return participants;
    }

    public List<ContractItem> getItems() {
        return items;
    }

    public List<Charge> getCharges() {
        return charges;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}


