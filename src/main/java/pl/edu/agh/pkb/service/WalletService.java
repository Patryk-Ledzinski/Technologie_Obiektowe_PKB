
package pl.edu.agh.pkb.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.edu.agh.pkb.model.catalog.OfferingType;
import pl.edu.agh.pkb.model.contract.Contract;
import pl.edu.agh.pkb.model.contract.ContractItem;
import pl.edu.agh.pkb.model.contract.ContractWallet;
import pl.edu.agh.pkb.model.contract.WalletTransaction;
import pl.edu.agh.pkb.repository.ContractWalletRepository;
import pl.edu.agh.pkb.repository.WalletTransactionRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

@Service
@Transactional
public class WalletService {

    private final ContractWalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;

    public WalletService(
            ContractWalletRepository walletRepository,
            WalletTransactionRepository transactionRepository) {

        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
    }

    public Optional<ContractWallet> getWallet(Long contractId) {
        return walletRepository.findByContractId(contractId);
    }

    public void initializeWallet(Contract contract) {

        BigDecimal limit = contract.getHoliday().getWalletLimitPerPerson();

        if (limit == null) {
            return;
        }

        if (limit.signum() < 0) {
            throw new IllegalArgumentException("Invalid wallet limit");
        }

        if (getWallet(contract.getId()).isPresent()) {
            return;
        }

        BigDecimal initialAmount = limit.multiply(
                BigDecimal.valueOf(contract.getTravelerCount()));

        ContractWallet wallet = new ContractWallet(
                contract, initialAmount);

        walletRepository.save(wallet);
    }

    public BigDecimal applyToItem(
            ContractItem item, OfferingType offeringType) {

        if (offeringType != OfferingType.OPTIONAL_PAID) {
            return BigDecimal.ZERO;
        }

        Optional<ContractWallet> result =
                getWallet(item.getContract().getId());

        if (result.isEmpty()) {
            return BigDecimal.ZERO;
        }

        ContractWallet wallet = result.get();

        BigDecimal amount = item.getTotalPrice();

        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Invalid service amount");
        }

        BigDecimal debited = wallet.debitUpTo(amount);

        if (debited.signum() > 0) {

            item.setWalletAmountApplied(debited);

            WalletTransaction transaction = new WalletTransaction(
                    wallet, item, debited, LocalDate.now());

            transactionRepository.save(transaction);
            walletRepository.save(wallet);
        }

        return debited;
    }
}
