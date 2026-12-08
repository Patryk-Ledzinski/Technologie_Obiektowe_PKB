package pl.edu.agh.pkb.model.contract;

import jakarta.persistence.*;
import pl.edu.agh.pkb.model.common.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "charge", indexes = {@Index(name = "idx_charge_contract", columnList = "contract_id")})
public class Charge extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;
   
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal amount;
   
    @Column(name = "due_date", nullable = false) private LocalDate dueDate;
    @OneToMany(mappedBy = "charge", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Payment> payments = new ArrayList<>();
    protected Charge() {}
    public Charge(Contract contract, BigDecimal amount, LocalDate dueDate) { this.contract = contract;
    this.amount = amount;
    this.dueDate = dueDate;
    }
    public Contract getContract() {
        return contract;
    }
    public BigDecimal getAmount() {
        return amount;
    }
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
    public LocalDate getDueDate() {
        return dueDate;
    }
    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }
    public List<Payment> getPayments() {
        return payments;
    }
}


