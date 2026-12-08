package pl.edu.agh.pkb.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.edu.agh.pkb.model.contract.Payment;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByChargeId(Long chargeId);
}


