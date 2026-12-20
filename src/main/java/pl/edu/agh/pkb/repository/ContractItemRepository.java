package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.contract.ContractItem;

import java.util.List;

public interface ContractItemRepository extends JpaRepository<ContractItem, Long> {
    List<ContractItem> findByContractId(Long contractId);

    List<ContractItem> findByOfferedService_Provider_IdOrderByServiceDateAsc(Long providerId);
}
