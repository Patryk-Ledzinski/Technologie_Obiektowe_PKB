package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.contract.WalletTransaction;

import java.util.List;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {
    List<WalletTransaction> findByWalletIdOrderByTransactionDateAsc(Long walletId);
}
