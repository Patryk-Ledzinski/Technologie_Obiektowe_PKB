package pl.edu.agh.pkb.model.contract;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import pl.edu.agh.pkb.model.common.BaseEntity;

import java.math.BigDecimal;

@Entity
@Table(name = "contract_wallet")
public class ContractWallet extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_id", nullable = false, unique = true)
    private Contract contract;

    @Column(name = "initial_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal initialAmount;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal balance;

    protected ContractWallet() {
    }

    public ContractWallet(Contract contract, BigDecimal initialAmount) {
        this.contract = contract;
        this.initialAmount = initialAmount;
        this.balance = initialAmount;
    }

    public Contract getContract() { return contract; }
    public BigDecimal getInitialAmount() { return initialAmount; }
    public BigDecimal getBalance() { return balance; }

    public BigDecimal debitUpTo(BigDecimal amount) {
        BigDecimal debit = balance.min(amount);
        balance = balance.subtract(debit);
        return debit;
    }
}
