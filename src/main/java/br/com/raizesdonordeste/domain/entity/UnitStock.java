package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import br.com.raizesdonordeste.domain.exception.InsufficientStockException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "estoque_unidades",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_estoque_unidade_produto",
                columnNames = {"unidade_id", "produto_id"}
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UnitStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unidade_id", nullable = false)
    private Unit unit;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "produto_id", nullable = false)
    private Product product;

    @Column(name = "quantidade_disponivel", nullable = false)
    private int availableQuantity;

    @Column(name = "ativo", nullable = false)
    private boolean active;

    public static UnitStock create(Unit unit, Product product, int initialQuantity) {
        if (unit == null) {
            throw new BusinessRuleException("A unidade é obrigatória para o registro de estoque.");
        }
        if (product == null) {
            throw new BusinessRuleException("O produto é obrigatório para o registro de estoque.");
        }
        if (initialQuantity < 0) {
            throw new BusinessRuleException("A quantidade inicial de estoque não pode ser negativa.");
        }
        UnitStock stock = new UnitStock();
        stock.unit = unit;
        stock.product = product;
        stock.availableQuantity = initialQuantity;
        stock.active = true;
        return stock;
    }

    public boolean hasEnough(int qty) {
        return qty > 0 && this.availableQuantity >= qty;
    }

    /**
     * Baixa quantidade do estoque em memória para ajustes manuais.
     * O caminho concorrente de venda usa as queries atômicas do repositório.
     *
     * @param qty quantidade a ser subtraída do estoque
     */
    public void decrease(int qty) {
        if (qty <= 0) {
            throw new BusinessRuleException("A quantidade a ser baixada do estoque deve ser maior que zero.");
        }
        if (!hasEnough(qty)) {
            throw new InsufficientStockException(
                    this.product != null ? this.product.getName() : "Produto",
                    this.availableQuantity,
                    qty
            );
        }
        this.availableQuantity -= qty;
    }

    /**
     * Adiciona quantidade ao estoque em memória para ajustes manuais.
     * O caminho concorrente de venda usa as queries atômicas do repositório.
     *
     * @param qty quantidade a ser adicionada ao estoque
     */
    public void increase(int qty) {
        if (qty <= 0) {
            throw new BusinessRuleException("A quantidade a ser adicionada ao estoque deve ser maior que zero.");
        }
        this.availableQuantity += qty;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UnitStock other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
