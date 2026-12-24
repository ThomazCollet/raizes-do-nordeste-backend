package br.com.raizesdonordeste.domain.repository;

import br.com.raizesdonordeste.domain.entity.Payment;
import br.com.raizesdonordeste.domain.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByOrderIdOrderByIdDesc(Long orderId);

    boolean existsByOrderIdAndStatus(Long orderId, PaymentStatus status);

    Page<Payment> findByOrderId(Long orderId, Pageable pageable);
}
