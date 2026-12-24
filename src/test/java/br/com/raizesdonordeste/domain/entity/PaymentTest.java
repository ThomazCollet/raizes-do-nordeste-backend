package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.OrderChannel;
import br.com.raizesdonordeste.domain.enums.PaymentStatus;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {

    private Order createOrder() {
        User client = User.createClient("Cliente", "cliente@email.com", "hash");
        Unit unit = Unit.create("Unidade", "Cidade");
        return Order.create(client, unit, OrderChannel.APP, null);
    }

    @Test
    @DisplayName("Deve iniciar pagamento com status PENDENTE")
    void shouldStartPaymentWithPendingStatus() {
        Order order = createOrder();
        BigDecimal amount = new BigDecimal("50.00");

        Payment payment = Payment.start(order, "PIX", amount);

        assertEquals(order, payment.getOrder());
        assertEquals("PIX", payment.getMethod());
        assertEquals(PaymentStatus.PENDENTE, payment.getStatus());
        assertEquals(amount, payment.getAmount());
        assertNull(payment.getExternalTransactionId());
        assertNull(payment.getResponsePayload());
        assertNull(payment.getProcessedAt());
    }

    @Test
    @DisplayName("Deve aprovar pagamento pendente")
    void shouldApprovePendingPayment() {
        Order order = createOrder();
        Payment payment = Payment.start(order, "CARTAO_CREDITO", new BigDecimal("100.00"));
        Instant processedAt = Instant.now();

        payment.approve("TX12345", "{\"status\": \"APPROVED\"}", processedAt);

        assertEquals(PaymentStatus.APROVADO, payment.getStatus());
        assertEquals("TX12345", payment.getExternalTransactionId());
        assertEquals("{\"status\": \"APPROVED\"}", payment.getResponsePayload());
        assertNotNull(payment.getProcessedAt());
        assertEquals(processedAt, payment.getProcessedAt());
    }

    @Test
    @DisplayName("Deve recusar pagamento pendente")
    void shouldRefusePendingPayment() {
        Order order = createOrder();
        Payment payment = Payment.start(order, "CARTAO_DEBITO", new BigDecimal("30.00"));
        Instant processedAt = Instant.now();

        payment.refuse("{\"status\": \"REFUSED\", \"reason\": \"insufficient_funds\"}", processedAt);

        assertEquals(PaymentStatus.RECUSADO, payment.getStatus());
        assertEquals("{\"status\": \"REFUSED\", \"reason\": \"insufficient_funds\"}", payment.getResponsePayload());
        assertNotNull(payment.getProcessedAt());
    }

    @Test
    @DisplayName("Deve falhar pagamento pendente")
    void shouldFailPendingPayment() {
        Order order = createOrder();
        Payment payment = Payment.start(order, "PIX", new BigDecimal("45.00"));
        Instant processedAt = Instant.now();

        payment.fail("Timeout gateway", processedAt);

        assertEquals(PaymentStatus.FALHA, payment.getStatus());
        assertEquals("Timeout gateway", payment.getResponsePayload());
        assertNotNull(payment.getProcessedAt());
    }

    @Test
    @DisplayName("Deve rejeitar alteração de status em pagamento que não está PENDENTE")
    void shouldRejectStatusChangeOnNonPendingPayment() {
        Order order = createOrder();
        Payment payment = Payment.start(order, "PIX", new BigDecimal("50.00"));
        Instant processedAt = Instant.now();
        payment.approve("TX123", "OK", processedAt);

        assertThrows(BusinessRuleException.class, () -> payment.approve("TX456", "OK", processedAt));
        assertThrows(BusinessRuleException.class, () -> payment.refuse("ERR", processedAt));
        assertThrows(BusinessRuleException.class, () -> payment.fail("FAIL", processedAt));
    }
}
