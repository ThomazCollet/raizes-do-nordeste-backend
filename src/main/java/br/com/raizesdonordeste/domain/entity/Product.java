package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "produtos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int CURRENCY_SCALE = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, length = 120)
    private String name;

    @Column(name = "descricao", columnDefinition = "TEXT")
    private String description;

    @Column(name = "preco_base", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "sazonal", nullable = false)
    private boolean seasonal;

    @Column(name = "percentual_desconto_sazonal", precision = 5, scale = 2)
    private BigDecimal seasonalDiscountPercent;

    @Column(name = "ativo", nullable = false)
    private boolean active;

    public static Product create(String name, String description, BigDecimal basePrice, boolean seasonal, BigDecimal seasonalDiscountPercent) {
        validateProductData(name, basePrice, seasonalDiscountPercent);
        Product product = new Product();
        product.name = name.trim();
        product.description = description != null ? description.trim() : null;
        product.basePrice = normalizePrice(basePrice);
        product.seasonal = seasonal;
        product.seasonalDiscountPercent = normalizePercent(seasonalDiscountPercent);
        product.active = true;
        return product;
    }

    public void update(String name, String description, BigDecimal basePrice, boolean seasonal, BigDecimal seasonalDiscountPercent) {
        validateProductData(name, basePrice, seasonalDiscountPercent);
        this.name = name.trim();
        this.description = description != null ? description.trim() : null;
        this.basePrice = normalizePrice(basePrice);
        this.seasonal = seasonal;
        this.seasonalDiscountPercent = normalizePercent(seasonalDiscountPercent);
    }

    /**
     * Calcula o valor monetário do desconto sazonal aplicável sobre o subtotal informado.
     *
     * @param subtotal valor monetário base para o cálculo do desconto
     * @return valor do desconto com precisão de duas casas decimais e arredondamento HALF_UP
     */
    public BigDecimal discountFor(BigDecimal subtotal) {
        if (!this.seasonal || this.seasonalDiscountPercent == null || subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        }
        return subtotal.multiply(this.seasonalDiscountPercent)
                .divide(HUNDRED, CURRENCY_SCALE, RoundingMode.HALF_UP);
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    private static BigDecimal normalizePrice(BigDecimal price) {
        return price.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal normalizePercent(BigDecimal percent) {
        return percent == null ? null : percent.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
    }

    private static void validateProductData(String name, BigDecimal basePrice, BigDecimal seasonalDiscountPercent) {
        if (name == null || name.isBlank()) {
            throw new BusinessRuleException("O nome do produto não pode ser nulo ou vazio.");
        }
        if (name.length() > 120) {
            throw new BusinessRuleException("O nome do produto não pode exceder 120 caracteres.");
        }
        if (basePrice == null || basePrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("O preço base do produto deve ser maior ou igual a zero.");
        }
        if (seasonalDiscountPercent != null) {
            if (seasonalDiscountPercent.compareTo(BigDecimal.ZERO) < 0 || seasonalDiscountPercent.compareTo(HUNDRED) > 0) {
                throw new BusinessRuleException("O percentual de desconto sazonal deve estar entre 0 e 100.");
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Product other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
