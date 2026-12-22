package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "itens_pedido")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "produto_id", nullable = false)
    private Product product;

    @Column(name = "quantidade", nullable = false)
    private int quantity;

    @Column(name = "preco_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    OrderItem(Order order, Product product, int quantity, BigDecimal unitPrice) {
        if (order == null) {
            throw new BusinessRuleException("O pedido é obrigatório para compor o item.");
        }
        if (product == null) {
            throw new BusinessRuleException("O produto é obrigatório para compor o item.");
        }
        if (quantity < 1) {
            throw new BusinessRuleException("A quantidade do item deve ser no mínimo 1.");
        }
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("O preço unitário não pode ser nulo ou negativo.");
        }
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calcula o subtotal do item multiplicando a quantidade pelo preço unitário congelado.
     *
     * @return valor monetário do subtotal com escala de duas casas decimais e arredondamento HALF_UP
     */
    public BigDecimal subtotal() {
        return this.unitPrice.multiply(BigDecimal.valueOf(this.quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrderItem other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
