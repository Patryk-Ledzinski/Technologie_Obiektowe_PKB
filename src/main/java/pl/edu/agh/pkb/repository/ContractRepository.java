package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.contract.Contract;
import java.util.List;
import java.util.Optional;

public interface ContractRepository extends JpaRepository<Contract, Long> {
    Optional<Contract> findByNumber(String number);
    List<Contract> findByClientId(Long clientId);
    List<Contract> findByCancelled(boolean cancelled);
}


