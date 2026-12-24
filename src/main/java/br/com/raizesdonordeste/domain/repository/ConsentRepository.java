package br.com.raizesdonordeste.domain.repository;

import br.com.raizesdonordeste.domain.entity.Consent;
import br.com.raizesdonordeste.domain.enums.ConsentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConsentRepository extends JpaRepository<Consent, Long> {

    /**
     * Retorna o consentimento mais recente do usuário, que define a situação vigente.
     */
    Optional<Consent> findFirstByUserIdOrderByGrantedAtDescIdDesc(Long userId);

    boolean existsByUserIdAndStatus(Long userId, ConsentStatus status);
}
