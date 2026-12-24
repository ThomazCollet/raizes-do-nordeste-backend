package br.com.raizesdonordeste.domain.repository;

import br.com.raizesdonordeste.domain.entity.Order;
import br.com.raizesdonordeste.domain.enums.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findWithItemsById(Long id);

    @Query("SELECT o.id FROM Order o WHERE o.status = :status AND o.expiresAt <= :now")
    List<Long> findExpiredIds(@Param("status") OrderStatus status, @Param("now") Instant now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Order o SET o.status = :toStatus, o.updatedAt = :now WHERE o.id = :id AND o.status = :fromStatus")
    int updateStatusIfCurrent(@Param("id") Long id, @Param("fromStatus") OrderStatus fromStatus, @Param("toStatus") OrderStatus toStatus, @Param("now") Instant now);
}
