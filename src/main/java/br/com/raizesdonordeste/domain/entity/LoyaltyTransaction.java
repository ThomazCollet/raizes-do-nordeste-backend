package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.LoyaltyTransactionType;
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
@Table(name = "fidelidade_movimentacoes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoyaltyTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fidelidade_id", nullable = false)
    private Loyalty loyalty;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id")
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 10)
    private LoyaltyTransactionType type;

    @Column(name = "pontos", nullable = false)
    private int points;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    public static LoyaltyTransaction credit(Loyalty loyalty, Order order, int points) {
        validate(loyalty, points);
        LoyaltyTransaction transaction = new LoyaltyTransaction();
        transaction.loyalty = loyalty;
        transaction.order = order;
        transaction.type = LoyaltyTransactionType.CREDITO;
        transaction.points = points;
        return transaction;
    }

    public static LoyaltyTransaction debit(Loyalty loyalty, Order order, int points) {
        validate(loyalty, points);
        LoyaltyTransaction transaction = new LoyaltyTransaction();
        transaction.loyalty = loyalty;
        transaction.order = order;
        transaction.type = LoyaltyTransactionType.DEBITO;
        transaction.points = points;
        return transaction;
    }

    private static void validate(Loyalty loyalty, int points) {
        if (loyalty == null) {
            throw new BusinessRuleException("A conta de fidelidade é obrigatória para a movimentação.");
        }
        if (points <= 0) {
            throw new BusinessRuleException("A quantidade de pontos da movimentação deve ser maior que zero.");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LoyaltyTransaction other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
