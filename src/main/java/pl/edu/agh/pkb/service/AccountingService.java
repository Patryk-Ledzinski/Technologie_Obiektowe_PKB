
package pl.edu.agh.pkb.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.contract.Charge;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.contract.Payment;
import pl.edu.agh.pkb.repository.ChargeRepository;
import pl.edu.agh.pkb.repository.ContractRepository;
import pl.edu.agh.pkb.repository.PaymentRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@Transactional(readOnly = true)
public class AccountingService {

    private final ChargeRepository chargeRepository;
    private final PaymentRepository paymentRepository;
    private final ContractRepository contractRepository;

    public AccountingService(
            ChargeRepository chargeRepository,
            PaymentRepository paymentRepository,
            ContractRepository contractRepository) {

        this.chargeRepository = chargeRepository;
        this.paymentRepository = paymentRepository;
        this.contractRepository = contractRepository;
    }

    public Charge getCharge(Long chargeId) {

        return chargeRepository.findById(chargeId)
                .orElseThrow(() -> new NoSuchElementException(
                        "Charge not found: " + chargeId));
    }

    public List<Charge> getCharges(Long contractId) {
        return chargeRepository.findByContractId(contractId);
    }

    @Transactional
    public Payment recordPayment(
            Long chargeId, BigDecimal amount,
            LocalDate paymentDate, String method) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be positive");
        }

        if (paymentDate == null) {
            throw new IllegalArgumentException(
                    "Payment date is required");
        }

        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(
                    "Payment amount must have at most two decimal places");
        }

        Charge charge = getCharge(chargeId);

        if (charge.getContract().isCancelled()) {
            throw new IllegalStateException(
                    "Cannot register payment for a cancelled contract");
        }

        BigDecimal remaining = charge.getAmount()
                .subtract(calculatePaidAmount(charge));

        if (amount.compareTo(remaining) > 0) {
            throw new IllegalArgumentException(
                    "Payment exceeds remaining amount");
        }

        Payment payment = new Payment(
                charge, amount, paymentDate, method);

        Payment savedPayment = paymentRepository.save(payment);

        charge.getPayments().add(savedPayment);

        return savedPayment;
    }

    public List<Payment> getPayments(Long chargeId) {
        return paymentRepository.findByChargeId(chargeId);
    }

    public BigDecimal getPaidAmount(Long chargeId) {
        return calculatePaidAmount(getCharge(chargeId));
    }

    public BigDecimal getRemainingAmount(Long chargeId) {

        Charge charge = getCharge(chargeId);

        return charge.getAmount()
                .subtract(calculatePaidAmount(charge))
                .max(BigDecimal.ZERO);
    }

    public PaymentStatus getPaymentStatus(Long chargeId) {

        Charge charge = getCharge(chargeId);

        return resolvePaymentStatus(
                charge.getAmount(),
                calculatePaidAmount(charge));
    }

    public AccountingSummary getContractSummary(Long contractId) {

        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new NoSuchElementException(
                        "Contract not found: " + contractId));

        BigDecimal amountDue = contract.getCharges().stream()
                .map(Charge::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal paidAmount = contract.getCharges().stream()
                .map(this::calculatePaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remainingAmount = amountDue
                .subtract(paidAmount)
                .max(BigDecimal.ZERO);

        return new AccountingSummary(
                amountDue,
                paidAmount,
                remainingAmount,
                resolvePaymentStatus(amountDue, paidAmount));
    }

    private BigDecimal calculatePaidAmount(Charge charge) {

        return charge.getPayments().stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private PaymentStatus resolvePaymentStatus(
            BigDecimal amountDue, BigDecimal paidAmount) {

        if (paidAmount.compareTo(amountDue) >= 0) {
            return PaymentStatus.PAID;
        }

        if (paidAmount.signum() == 0) {
            return PaymentStatus.UNPAID;
        }

        return PaymentStatus.PARTIALLY_PAID;
    }

    public record AccountingSummary(
            BigDecimal amountDue,
            BigDecimal paidAmount,
            BigDecimal remainingAmount,
            PaymentStatus paymentStatus) {
    }
}
