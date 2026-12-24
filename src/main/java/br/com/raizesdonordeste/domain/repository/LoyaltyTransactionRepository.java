package br.com.raizesdonordeste.domain.repository;

import br.com.raizesdonordeste.domain.entity.LoyaltyTransaction;
import br.com.raizesdonordeste.domain.enums.LoyaltyTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoyaltyTransactionRepository extends JpaRepository<LoyaltyTransaction, Long> {

    Page<LoyaltyTransaction> findByLoyaltyId(Long loyaltyId, Pageable pageable);

    /**
     * Garante a idempotência do crédito de pontos: permite verificar se já existe
     * uma movimentação do mesmo tipo para o par conta de fidelidade e pedido.
     */
    boolean existsByLoyaltyIdAndOrderIdAndType(Long loyaltyId, Long orderId, LoyaltyTransactionType type);
}
