package pl.edu.agh.pkb.model.agency;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import pl.edu.agh.pkb.model.catalog.Holiday;
import pl.edu.agh.pkb.model.common.BaseEntity;
import pl.edu.agh.pkb.model.contract.Contract;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "travel_agency")
public class TravelAgency extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @OneToMany(mappedBy = "agency")
    private List<Holiday> holidays = new ArrayList<>();

    @OneToMany(mappedBy = "agency")
    private List<Contract> contracts = new ArrayList<>();

    protected TravelAgency() {
    }

    public TravelAgency(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Holiday> getHolidays() {
        return holidays;
    }

    public List<Contract> getContracts() {
        return contracts;
    }

}


