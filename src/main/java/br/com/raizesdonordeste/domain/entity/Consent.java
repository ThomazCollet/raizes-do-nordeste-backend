package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.ConsentStatus;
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

import java.time.Instant;

@Entity
@Table(name = "consentimentos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Consent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private User user;

    @Column(name = "versao_termo", nullable = false, length = 20)
    private String termVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_consentimento", nullable = false, length = 10)
    private ConsentStatus status;

    @Column(name = "data_consentimento", nullable = false)
    private Instant grantedAt;

    @Column(name = "data_revogacao")
    private Instant revokedAt;

    public static Consent grant(User user, String termVersion) {
        if (user == null) {
            throw new BusinessRuleException("O usuário é obrigatório para conceder consentimento.");
        }
        if (termVersion == null || termVersion.isBlank()) {
            throw new BusinessRuleException("A versão do termo é obrigatória.");
        }

        Consent consent = new Consent();
        consent.user = user;
        consent.termVersion = termVersion.trim();
        consent.status = ConsentStatus.ATIVO;
        consent.grantedAt = Instant.now();
        consent.revokedAt = null;
        return consent;
    }

    public boolean isActive() {
        return this.status == ConsentStatus.ATIVO;
    }

    public void revoke() {
        if (this.status == ConsentStatus.REVOGADO) {
            throw new BusinessRuleException("O consentimento já se encontra revogado.");
        }
        this.status = ConsentStatus.REVOGADO;
        this.revokedAt = Instant.now();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Consent other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
