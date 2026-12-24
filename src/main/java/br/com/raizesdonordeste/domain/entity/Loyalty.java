package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Entity
@Table(name = "fidelidades")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Loyalty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false, unique = true)
    private User client;

    @Column(name = "saldo_pontos", nullable = false)
    private int pointsBalance;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant updatedAt;

    public static Loyalty open(User client) {
        if (client == null) {
            throw new BusinessRuleException("O cliente é obrigatório para abrir conta de fidelidade.");
        }
        Loyalty loyalty = new Loyalty();
        loyalty.client = client;
        loyalty.pointsBalance = 0;
        return loyalty;
    }

    public static int pointsFor(BigDecimal total, int pointsPerReal) {
        if (total == null || total.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("O valor total não pode ser nulo ou negativo para cálculo de pontos.");
        }
        if (pointsPerReal < 0) {
            throw new BusinessRuleException("A quantidade de pontos por real não pode ser negativa.");
        }
        return total.setScale(0, RoundingMode.DOWN).intValue() * pointsPerReal;
    }

    public void credit(int points) {
        if (points <= 0) {
            throw new BusinessRuleException("A quantidade de pontos a creditar deve ser maior que zero.");
        }
        this.pointsBalance += points;
    }

    public void debit(int points) {
        if (points <= 0) {
            throw new BusinessRuleException("A quantidade de pontos a debitar deve ser maior que zero.");
        }
        if (points > this.pointsBalance) {
            throw new BusinessRuleException("Saldo de pontos insuficiente para débito.");
        }
        this.pointsBalance -= points;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Loyalty other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
