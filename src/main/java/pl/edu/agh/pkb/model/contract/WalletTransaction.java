package pl.edu.agh.pkb.model.contract;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pl.edu.agh.pkb.model.common.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "wallet_transaction")
public class WalletTransaction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private ContractWallet wallet;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_item_id", nullable = false)
    private ContractItem contractItem;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    protected WalletTransaction() {
    }

    public WalletTransaction(ContractWallet wallet, ContractItem contractItem, BigDecimal amount,
                             LocalDate transactionDate) {
        this.wallet = wallet;
        this.contractItem = contractItem;
        this.amount = amount;
        this.transactionDate = transactionDate;
    }

    public ContractWallet getWallet() { return wallet; }
    public ContractItem getContractItem() { return contractItem; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getTransactionDate() { return transactionDate; }
}
