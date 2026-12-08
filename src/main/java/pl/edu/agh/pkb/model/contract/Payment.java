package pl.edu.agh.pkb.model.contract;

import jakarta.persistence.*;
import pl.edu.agh.pkb.model.common.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "payment", indexes = @Index(name = "idx_payment_charge", columnList = "charge_id"))
public class Payment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "charge_id", nullable = false)
    private Charge charge;
   
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal amount;
   
    @Column(name = "payment_date", nullable = false) private LocalDate paymentDate;
   
    @Column(length = 100) private String method;
    protected Payment() {}
    public Payment(Charge charge, BigDecimal amount, LocalDate paymentDate, String method) {
        this.charge = charge;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.method = method;
    }
    public Charge getCharge() {
        return charge;
    }
    public BigDecimal getAmount() {
        return amount;
    }
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
    public LocalDate getPaymentDate() {
        return paymentDate;
    }
    public String getMethod() {
        return method;
    }
    public void setMethod(String method) {
        this.method = method;
    }
}


