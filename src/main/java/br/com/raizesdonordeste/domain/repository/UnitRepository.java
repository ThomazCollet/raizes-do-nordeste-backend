package br.com.raizesdonordeste.domain.repository;

import br.com.raizesdonordeste.domain.entity.Unit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UnitRepository extends JpaRepository<Unit, Long> {
    Page<Unit> findByActiveTrue(Pageable pageable);
}
