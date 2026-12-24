package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.AuditAction;
import br.com.raizesdonordeste.domain.enums.AuditEntityType;
import br.com.raizesdonordeste.domain.enums.OrderChannel;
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
import org.hibernate.annotations.Immutable;

import java.time.Instant;

/**
 * Registro de auditoria para rastreabilidade de ações de negócio e segurança.
 * NUNCA gravar senha, token ou dados pessoais desnecessários no campo de detalhes.
 */
@Entity
@Table(name = "auditoria")
@Immutable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unidade_id")
    private Unit unit;

    @Enumerated(EnumType.STRING)
    @Column(name = "acao", nullable = false, length = 40)
    private AuditAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "entidade_afetada", nullable = false, length = 40)
    private AuditEntityType affectedEntity;

    @Column(name = "entidade_id")
    private Long entityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "canal", length = 10)
    private OrderChannel channel;

    @Column(name = "detalhes", columnDefinition = "TEXT")
    private String details;

    @Column(name = "request_id", length = 40)
    private String requestId;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Cria um registro de auditoria.
     * NUNCA gravar senha, token ou dados pessoais desnecessários em detalhes.
     */
    public static AuditLog record(User user, Unit unit, AuditAction action, AuditEntityType affectedEntity,
                                 Long entityId, OrderChannel channel, String details, String requestId) {
        if (action == null) {
            throw new BusinessRuleException("A ação da auditoria é obrigatória.");
        }
        if (affectedEntity == null) {
            throw new BusinessRuleException("A entidade afetada na auditoria é obrigatória.");
        }

        AuditLog log = new AuditLog();
        log.user = user;
        log.unit = unit;
        log.action = action;
        log.affectedEntity = affectedEntity;
        log.entityId = entityId;
        log.channel = channel;
        log.details = details;
        log.requestId = requestId;
        return log;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AuditLog other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
