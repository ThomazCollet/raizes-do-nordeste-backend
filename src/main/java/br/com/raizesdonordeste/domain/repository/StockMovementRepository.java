package br.com.raizesdonordeste.domain.repository;

import br.com.raizesdonordeste.domain.entity.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    Page<StockMovement> findByUnitStockUnitId(Long unitId, Pageable pageable);

    List<StockMovement> findByOrderId(Long orderId);
}
