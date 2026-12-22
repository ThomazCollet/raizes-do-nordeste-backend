package br.com.raizesdonordeste.domain.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderStatusTest {

    @Test
    @DisplayName("Deve permitir todas as transições válidas da máquina de estados")
    void shouldAllowValidTransitions() {
        // AGUARDANDO_PAGAMENTO -> PAGO, PAGAMENTO_RECUSADO, CANCELADO
        assertTrue(OrderStatus.AGUARDANDO_PAGAMENTO.canTransitionTo(OrderStatus.PAGO));
        assertTrue(OrderStatus.AGUARDANDO_PAGAMENTO.canTransitionTo(OrderStatus.PAGAMENTO_RECUSADO));
        assertTrue(OrderStatus.AGUARDANDO_PAGAMENTO.canTransitionTo(OrderStatus.CANCELADO));

        // PAGO -> COZINHA, CANCELADO
        assertTrue(OrderStatus.PAGO.canTransitionTo(OrderStatus.COZINHA));
        assertTrue(OrderStatus.PAGO.canTransitionTo(OrderStatus.CANCELADO));

        // COZINHA -> PRONTO, CANCELADO
        assertTrue(OrderStatus.COZINHA.canTransitionTo(OrderStatus.PRONTO));
        assertTrue(OrderStatus.COZINHA.canTransitionTo(OrderStatus.CANCELADO));

        // PRONTO -> ENTREGUE
        assertTrue(OrderStatus.PRONTO.canTransitionTo(OrderStatus.ENTREGUE));
    }

    @Test
    @DisplayName("Deve rejeitar transições inválidas")
    void shouldRejectInvalidTransitions() {
        // AGUARDANDO_PAGAMENTO não pode ir para COZINHA, PRONTO ou ENTREGUE
        assertFalse(OrderStatus.AGUARDANDO_PAGAMENTO.canTransitionTo(OrderStatus.COZINHA));
        assertFalse(OrderStatus.AGUARDANDO_PAGAMENTO.canTransitionTo(OrderStatus.PRONTO));
        assertFalse(OrderStatus.AGUARDANDO_PAGAMENTO.canTransitionTo(OrderStatus.ENTREGUE));

        // PAGO não pode ir para AGUARDANDO_PAGAMENTO, PRONTO ou ENTREGUE
        assertFalse(OrderStatus.PAGO.canTransitionTo(OrderStatus.AGUARDANDO_PAGAMENTO));
        assertFalse(OrderStatus.PAGO.canTransitionTo(OrderStatus.PRONTO));
        assertFalse(OrderStatus.PAGO.canTransitionTo(OrderStatus.ENTREGUE));

        // COZINHA não pode ir para AGUARDANDO_PAGAMENTO, PAGO ou ENTREGUE
        assertFalse(OrderStatus.COZINHA.canTransitionTo(OrderStatus.AGUARDANDO_PAGAMENTO));
        assertFalse(OrderStatus.COZINHA.canTransitionTo(OrderStatus.PAGO));
        assertFalse(OrderStatus.COZINHA.canTransitionTo(OrderStatus.ENTREGUE));

        // PRONTO não pode ir para AGUARDANDO_PAGAMENTO, PAGO, COZINHA ou CANCELADO
        assertFalse(OrderStatus.PRONTO.canTransitionTo(OrderStatus.AGUARDANDO_PAGAMENTO));
        assertFalse(OrderStatus.PRONTO.canTransitionTo(OrderStatus.PAGO));
        assertFalse(OrderStatus.PRONTO.canTransitionTo(OrderStatus.COZINHA));
        assertFalse(OrderStatus.PRONTO.canTransitionTo(OrderStatus.CANCELADO));

        // Transição para null
        assertFalse(OrderStatus.AGUARDANDO_PAGAMENTO.canTransitionTo(null));
    }

    @Test
    @DisplayName("Deve verificar se estados são finais e que estados finais não possuem saída")
    void shouldIdentifyFinalStatesCorrectly() {
        // Estados finais
        assertTrue(OrderStatus.ENTREGUE.isFinal());
        assertTrue(OrderStatus.CANCELADO.isFinal());
        assertTrue(OrderStatus.PAGAMENTO_RECUSADO.isFinal());

        // Estados não finais
        assertFalse(OrderStatus.AGUARDANDO_PAGAMENTO.isFinal());
        assertFalse(OrderStatus.PAGO.isFinal());
        assertFalse(OrderStatus.COZINHA.isFinal());
        assertFalse(OrderStatus.PRONTO.isFinal());

        // Estados finais não aceitam transições para nenhum outro estado
        for (OrderStatus finalStatus : new OrderStatus[]{OrderStatus.ENTREGUE, OrderStatus.CANCELADO, OrderStatus.PAGAMENTO_RECUSADO}) {
            for (OrderStatus nextStatus : OrderStatus.values()) {
                assertFalse(finalStatus.canTransitionTo(nextStatus),
                        () -> String.format("Estado final %s não deveria transicionar para %s", finalStatus, nextStatus));
            }
        }
    }
}
