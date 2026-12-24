package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.PaymentStatus;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Entity
@Table(name = "pagamentos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

    private static final int CURRENCY_SCALE = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Order order;

    @Column(name = "metodo", nullable = false, length = 30)
    private String method;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_pagamento", nullable = false, length = 10)
    private PaymentStatus status;

    @Column(name = "valor", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "transacao_externa_id", length = 60)
    private String externalTransactionId;

    @Column(name = "payload_resposta", columnDefinition = "TEXT")
    private String responsePayload;

    @Column(name = "processado_em")
    private Instant processedAt;

    /**
     * Inicia uma nova tentativa de pagamento associada a um pedido com status PENDENTE.
     *
     * @param order pedido a ser pago
     * @param method meio ou forma de pagamento utilizada
     * @param amount valor cobrado na tentativa
     * @return nova instância de Payment com status PENDENTE
     */
    public static Payment start(Order order, String method, BigDecimal amount) {
        if (order == null) {
            throw new BusinessRuleException("O pedido é obrigatório para registrar a tentativa de pagamento.");
        }
        if (method == null || method.isBlank()) {
            throw new BusinessRuleException("O método de pagamento não pode ser nulo ou vazio.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("O valor do pagamento deve ser maior ou igual a zero.");
        }

        Payment payment = new Payment();
        payment.order = order;
        payment.method = method.trim();
        payment.status = PaymentStatus.PENDENTE;
        payment.amount = amount.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        return payment;
    }

    /**
     * Aprova a tentativa de pagamento registrando a transação e o retorno bruto do gateway.
     *
     * @param txId identificador externo da transação retornado pelo gateway
     * @param payload retorno bruto (JSON/texto) da operadora
     * @param processedAt instante UTC do processamento, fornecido pelo Clock do serviço
     */
    public void approve(String txId, String payload, Instant processedAt) {
        validatePendingState("aprovar");
        if (processedAt == null) {
            throw new BusinessRuleException("O instante de processamento é obrigatório.");
        }
        this.status = PaymentStatus.APROVADO;
        this.externalTransactionId = txId;
        this.responsePayload = payload;
        this.processedAt = processedAt;
    }

    /**
     * Registra a recusa de negócio da tentativa de pagamento enviada pelo gateway.
     *
     * @param payload retorno bruto (JSON/texto) da operadora
     * @param processedAt instante UTC do processamento, fornecido pelo Clock do serviço
     */
    public void refuse(String payload, Instant processedAt) {
        validatePendingState("recusar");
        if (processedAt == null) {
            throw new BusinessRuleException("O instante de processamento é obrigatório.");
        }
        this.status = PaymentStatus.RECUSADO;
        this.responsePayload = payload;
        this.processedAt = processedAt;
    }

    /**
     * Registra falha técnica ou timeout na tentativa de processamento junto ao gateway.
     *
     * @param payload detalhes técnicos ou retorno bruto da falha
     * @param processedAt instante UTC do processamento, fornecido pelo Clock do serviço
     */
    public void fail(String payload, Instant processedAt) {
        validatePendingState("registrar falha em");
        if (processedAt == null) {
            throw new BusinessRuleException("O instante de processamento é obrigatório.");
        }
        this.status = PaymentStatus.FALHA;
        this.responsePayload = payload;
        this.processedAt = processedAt;
    }

    private void validatePendingState(String action) {
        if (this.status != PaymentStatus.PENDENTE) {
            throw new BusinessRuleException(
                    String.format("Não é possível %s uma tentativa de pagamento que não está PENDENTE (status atual: %s).", action, this.status)
            );
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Payment other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
