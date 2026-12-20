package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.contract.ContractWallet;

import java.util.Optional;

public interface ContractWalletRepository extends JpaRepository<ContractWallet, Long> {
    Optional<ContractWallet> findByContractId(Long contractId);
}
