package br.com.raizesdonordeste.domain.repository;

import br.com.raizesdonordeste.domain.entity.Loyalty;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LoyaltyRepository extends JpaRepository<Loyalty, Long> {

    Optional<Loyalty> findByClientId(Long clientId);

    boolean existsByClientId(Long clientId);

    /**
     * Busca a conta de fidelidade do cliente com lock pessimista de escrita.
     * Evita perda de atualização quando dois créditos ou débitos ocorrem ao mesmo tempo.
     * Deve ser chamado dentro de uma transação.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Loyalty l WHERE l.client.id = :clientId")
    Optional<Loyalty> findByClientIdForUpdate(@Param("clientId") Long clientId);
}
