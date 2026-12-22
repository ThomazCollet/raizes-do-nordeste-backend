package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.StockMovementType;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "movimentacoes_estoque")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "estoque_unidade_id", nullable = false)
    private UnitStock unitStock;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30)
    private StockMovementType type;

    @Column(name = "quantidade", nullable = false)
    private int quantity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private User user;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Cria um registro imutável de movimentação de estoque.
     *
     * @param unitStock registro de estoque local da unidade
     * @param type tipo da operação de movimentação
     * @param quantity quantidade movimentada (estritamente positiva)
     * @param order pedido de origem ou referência, quando aplicável
     * @param user usuário responsável pela ação, ou nulo se executado por rotina do sistema
     * @return nova instância imutável de StockMovement
     */
    public static StockMovement of(UnitStock unitStock, StockMovementType type, int quantity, Order order, User user) {
        if (unitStock == null) {
            throw new BusinessRuleException("O estoque da unidade é obrigatório para registrar a movimentação.");
        }
        if (type == null) {
            throw new BusinessRuleException("O tipo de movimentação de estoque é obrigatório.");
        }
        if (quantity <= 0) {
            throw new BusinessRuleException("A quantidade da movimentação de estoque deve ser maior que zero.");
        }

        StockMovement movement = new StockMovement();
        movement.unitStock = unitStock;
        movement.type = type;
        movement.quantity = quantity;
        movement.order = order;
        movement.user = user;
        return movement;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockMovement other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
