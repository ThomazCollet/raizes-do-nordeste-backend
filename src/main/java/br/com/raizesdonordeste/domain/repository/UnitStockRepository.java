package br.com.raizesdonordeste.domain.repository;

import br.com.raizesdonordeste.domain.entity.UnitStock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UnitStockRepository extends JpaRepository<UnitStock, Long> {

    Optional<UnitStock> findByUnitIdAndProductId(Long unitId, Long productId);

    /**
     * Baixa atômica de estoque (UPDATE condicional). Retorna o número de linhas afetadas: 0 indica estoque insuficiente ou inativo.
     * Atenção: este UPDATE em massa não atualiza entidades já carregadas no contexto de persistência.
     * Não leia availableQuantity de uma UnitStock carregada antes desta chamada.
     */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE UnitStock s SET s.availableQuantity = s.availableQuantity - :qty WHERE s.unit.id = :unitId AND s.product.id = :productId AND s.active = true AND s.availableQuantity >= :qty")
    int decreaseIfAvailable(@Param("unitId") Long unitId, @Param("productId") Long productId, @Param("qty") int qty);

    /**
     * Devolução atômica de estoque (UPDATE condicional). Retorna o número de linhas afetadas.
     * Atenção: este UPDATE em massa não atualiza entidades já carregadas no contexto de persistência.
     * Não leia availableQuantity de uma UnitStock carregada antes desta chamada.
     */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE UnitStock s SET s.availableQuantity = s.availableQuantity + :qty WHERE s.unit.id = :unitId AND s.product.id = :productId")
    int increase(@Param("unitId") Long unitId, @Param("productId") Long productId, @Param("qty") int qty);

    @Query(
            value = "SELECT s FROM UnitStock s JOIN FETCH s.product p WHERE s.unit.id = :unitId AND s.active = true AND p.active = true",
            countQuery = "SELECT count(s) FROM UnitStock s JOIN s.product p WHERE s.unit.id = :unitId AND s.active = true AND p.active = true"
    )
    Page<UnitStock> findMenu(@Param("unitId") Long unitId, Pageable pageable);

    @Query(
            value = "SELECT s FROM UnitStock s JOIN FETCH s.product p WHERE s.unit.id = :unitId AND s.active = true AND p.active = true AND p.seasonal = :seasonal",
            countQuery = "SELECT count(s) FROM UnitStock s JOIN s.product p WHERE s.unit.id = :unitId AND s.active = true AND p.active = true AND p.seasonal = :seasonal"
    )
    Page<UnitStock> findMenuBySeasonal(@Param("unitId") Long unitId, @Param("seasonal") boolean seasonal, Pageable pageable);

    @EntityGraph(attributePaths = {"product"})
    Page<UnitStock> findByUnitId(Long unitId, Pageable pageable);
}
