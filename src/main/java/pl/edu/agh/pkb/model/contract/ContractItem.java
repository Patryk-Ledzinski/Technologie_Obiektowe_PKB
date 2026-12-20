package pl.edu.agh.pkb.model.contract;

import jakarta.persistence.*;
import pl.edu.agh.pkb.model.catalog.OfferedService;
import pl.edu.agh.pkb.model.catalog.PricingType;
import pl.edu.agh.pkb.model.common.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "contract_item", indexes = {@Index(name = "idx_item_contract", columnList = "contract_id")})
public class ContractItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offered_service_id", nullable = false)
    private OfferedService offeredService;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    /** Snapshot of the service pricing rule when the contract item was created. */
    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_type", nullable = false, length = 20)
    private PricingType pricingType;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "service_date", nullable = false)
    private LocalDate serviceDate;

    @Column(name = "wallet_amount_applied", nullable = false, precision = 10, scale = 2)
    private BigDecimal walletAmountApplied;

    protected ContractItem() {
    }

    public ContractItem(Contract contract, OfferedService offeredService, BigDecimal unitPrice,
                        PricingType pricingType, int quantity) {
        this(contract, offeredService, unitPrice, pricingType, quantity,
                contract.getHoliday().getStartDate(), BigDecimal.ZERO);
    }

    public ContractItem(Contract contract, OfferedService offeredService, BigDecimal unitPrice,
                        PricingType pricingType, int quantity, LocalDate serviceDate) {
        this(contract, offeredService, unitPrice, pricingType, quantity, serviceDate, BigDecimal.ZERO);
    }

    public ContractItem(Contract contract, OfferedService offeredService, BigDecimal unitPrice,
                        PricingType pricingType, int quantity, LocalDate serviceDate, BigDecimal walletAmountApplied) {
        this.contract = contract;
        this.offeredService = offeredService;
        this.unitPrice = unitPrice;
        this.pricingType = pricingType;
        this.quantity = quantity;
        this.serviceDate = serviceDate;
        this.walletAmountApplied = walletAmountApplied;
    }

    public Contract getContract() {
        return contract;
    }

    public OfferedService getOfferedService() {
        return offeredService;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public PricingType getPricingType() {
        return pricingType;
    }

    public int getQuantity() {
        return quantity;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public BigDecimal getWalletAmountApplied() {
        return walletAmountApplied;
    }

    public void setWalletAmountApplied(BigDecimal walletAmountApplied) {
        this.walletAmountApplied = walletAmountApplied;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getTotalPrice() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}


