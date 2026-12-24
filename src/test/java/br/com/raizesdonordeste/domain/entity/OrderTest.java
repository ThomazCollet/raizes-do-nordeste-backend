package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.OrderChannel;
import br.com.raizesdonordeste.domain.enums.OrderStatus;
import br.com.raizesdonordeste.domain.enums.UserRole;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import br.com.raizesdonordeste.domain.exception.InvalidStatusTransitionException;
import br.com.raizesdonordeste.domain.exception.OperationNotAllowedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;


import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {

    private User createClient() {
        return User.createClient("Cliente Teste", "cliente@email.com", "hash123");
    }

    private Unit createUnit() {
        return Unit.create("Matriz Recife", "Recife");
    }

    private Product createProduct(String name, BigDecimal price, boolean seasonal, BigDecimal discountPercent) {
        return Product.create(name, "Descrição", price, seasonal, discountPercent);
    }

    @Test
    @DisplayName("Deve criar um pedido no estado AGUARDANDO_PAGAMENTO com valores zerados")
    void shouldCreateOrderWithDefaultValues() {
        User client = createClient();
        Unit unit = createUnit();
        Instant expiresAt = Instant.now().plusSeconds(1800);

        Order order = Order.create(client, unit, OrderChannel.APP, expiresAt);

        assertEquals(client, order.getClient());
        assertEquals(unit, order.getUnit());
        assertEquals(OrderChannel.APP, order.getChannel());
        assertEquals(OrderStatus.AGUARDANDO_PAGAMENTO, order.getStatus());
        assertEquals(new BigDecimal("0.00"), order.getTotalAmount());
        assertEquals(new BigDecimal("0.00"), order.getDiscount());
        assertEquals(expiresAt, order.getExpiresAt());
        assertTrue(order.getItems().isEmpty());
    }

    @Test
    @DisplayName("Deve rejeitar criação de pedido com dados nulos")
    void shouldRejectOrderCreationWithNullData() {
        User client = createClient();
        Unit unit = createUnit();

        assertThrows(BusinessRuleException.class, () -> Order.create(null, unit, OrderChannel.APP, null));
        assertThrows(BusinessRuleException.class, () -> Order.create(client, null, OrderChannel.APP, null));
        assertThrows(BusinessRuleException.class, () -> Order.create(client, unit, null, null));
    }

    @Test
    @DisplayName("Deve adicionar itens ao pedido, congelar o preço unitário e calcular totais e descontos sazonais")
    void shouldAddItemsAndCalculateTotal() {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.WEB, null);

        Product p1 = createProduct("Baião de Dois", new BigDecimal("30.00"), false, null);
        Product p2 = createProduct("Cartola Sazonal", new BigDecimal("20.00"), true, new BigDecimal("10.00"));

        order.addItem(p1, 2); // 2 x 30 = 60.00, desc = 0
        order.addItem(p2, 1); // 1 x 20 = 20.00, desc = 2.00 (10% de 20)

        assertEquals(2, order.getItems().size());
        assertEquals(new BigDecimal("2.00"), order.getDiscount());
        assertEquals(new BigDecimal("78.00"), order.getTotalAmount()); // (60 + 20) - 2.00 = 78.00
    }

    @Test
    @DisplayName("Deve rejeitar produto duplicado no mesmo pedido")
    void shouldRejectDuplicateProductInOrder() {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.TOTEM, null);
        Product p1 = createProduct("Tapioca", new BigDecimal("15.00"), false, null);

        order.addItem(p1, 1);

        assertThrows(BusinessRuleException.class, () -> order.addItem(p1, 2));
    }

    @Test
    @DisplayName("Deve permitir transições válidas de status com perfis autorizados")
    void shouldAllowValidStatusTransitionsByAuthorizedRoles() {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.BALCAO, null);

        // AGUARDANDO_PAGAMENTO -> PAGO (via sistema)
        order.markAsPaid();
        assertEquals(OrderStatus.PAGO, order.getStatus());

        // PAGO -> COZINHA (por COZINHA)
        order.changeStatus(OrderStatus.COZINHA, UserRole.COZINHA);
        assertEquals(OrderStatus.COZINHA, order.getStatus());

        // COZINHA -> PRONTO (por COZINHA)
        order.changeStatus(OrderStatus.PRONTO, UserRole.COZINHA);
        assertEquals(OrderStatus.PRONTO, order.getStatus());

        // PRONTO -> ENTREGUE (por ATENDENTE)
        order.changeStatus(OrderStatus.ENTREGUE, UserRole.ATENDENTE);
        assertEquals(OrderStatus.ENTREGUE, order.getStatus());
    }

    @Test
    @DisplayName("Deve rejeitar transição quando o perfil não for autorizado")
    void shouldRejectTransitionWhenRoleNotAuthorized() {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.APP, null);
        order.markAsPaid(); // Estado PAGO

        // PAGO -> COZINHA deve ser executado apenas por COZINHA
        assertThrows(OperationNotAllowedException.class, () -> order.changeStatus(OrderStatus.COZINHA, UserRole.ATENDENTE));
        assertThrows(OperationNotAllowedException.class, () -> order.changeStatus(OrderStatus.COZINHA, UserRole.CLIENTE));

        // Transicionar para PAGO via changeStatus direto deve ser bloqueado para qualquer perfil (é do sistema)
        Order newOrder = Order.create(client, unit, OrderChannel.APP, null);
        assertThrows(OperationNotAllowedException.class, () -> newOrder.changeStatus(OrderStatus.PAGO, UserRole.ADMIN));
    }

    @Test
    @DisplayName("Deve rejeitar transição inválida na máquina de estados")
    void shouldRejectInvalidStateTransition() {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.APP, null);

        // AGUARDANDO_PAGAMENTO não pode ir direto para PRONTO ou ENTREGUE
        assertThrows(InvalidStatusTransitionException.class, () -> order.changeStatus(OrderStatus.PRONTO, UserRole.COZINHA));
        assertThrows(InvalidStatusTransitionException.class, () -> order.changeStatus(OrderStatus.ENTREGUE, UserRole.ATENDENTE));
    }

    @Test
    @DisplayName("Deve expirar pedido no estado AGUARDANDO_PAGAMENTO após o prazo")
    void shouldExpireOrderWhenPastExpirationTime() {
        User client = createClient();
        Unit unit = createUnit();
        Instant pastTime = Instant.now().minusSeconds(10);
        Order order = Order.create(client, unit, OrderChannel.APP, pastTime);

        assertTrue(order.isExpired(Instant.now()));

        order.expire(Instant.now());
        assertEquals(OrderStatus.CANCELADO, order.getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"CLIENTE", "ATENDENTE", "GERENTE", "ADMIN"})
    @DisplayName("Deve permitir cancelamento em AGUARDANDO_PAGAMENTO por CLIENTE, ATENDENTE, GERENTE e ADMIN")
    void shouldAllowCancelInAguardandoPagamentoByAuthorizedRoles(UserRole role) {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.APP, null);

        order.cancel(role);
        assertEquals(OrderStatus.CANCELADO, order.getStatus());
    }

    @Test
    @DisplayName("Deve rejeitar cancelamento em AGUARDANDO_PAGAMENTO por COZINHA")
    void shouldRejectCancelInAguardandoPagamentoByCozinha() {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.APP, null);

        assertThrows(OperationNotAllowedException.class, () -> order.cancel(UserRole.COZINHA));
        assertEquals(OrderStatus.AGUARDANDO_PAGAMENTO, order.getStatus());
    }

    @Test
    @DisplayName("Deve rejeitar cancelamento de pedido PAGO por CLIENTE e ATENDENTE")
    void shouldRejectCancelWhenPaidByClienteAndAtendente() {
        User client = createClient();
        Unit unit = createUnit();

        Order order1 = Order.create(client, unit, OrderChannel.APP, null);
        order1.markAsPaid();
        assertThrows(OperationNotAllowedException.class, () -> order1.cancel(UserRole.CLIENTE));
        assertEquals(OrderStatus.PAGO, order1.getStatus());

        Order order2 = Order.create(client, unit, OrderChannel.APP, null);
        order2.markAsPaid();
        assertThrows(OperationNotAllowedException.class, () -> order2.cancel(UserRole.ATENDENTE));
        assertEquals(OrderStatus.PAGO, order2.getStatus());
    }

    @Test
    @DisplayName("Deve permitir cancelamento de pedido PAGO por GERENTE e ADMIN")
    void shouldAllowCancelWhenPaidByGerenteAndAdmin() {
        User client = createClient();
        Unit unit = createUnit();

        Order order1 = Order.create(client, unit, OrderChannel.APP, null);
        order1.markAsPaid();
        order1.cancel(UserRole.GERENTE);
        assertEquals(OrderStatus.CANCELADO, order1.getStatus());

        Order order2 = Order.create(client, unit, OrderChannel.APP, null);
        order2.markAsPaid();
        order2.cancel(UserRole.ADMIN);
        assertEquals(OrderStatus.CANCELADO, order2.getStatus());
    }

    @Test
    @DisplayName("Deve permitir cancelamento em COZINHA por GERENTE e rejeitar por ATENDENTE")
    void shouldAllowCancelInCozinhaByGerenteAndRejectByAtendente() {
        User client = createClient();
        Unit unit = createUnit();

        Order order1 = Order.create(client, unit, OrderChannel.APP, null);
        order1.markAsPaid();
        order1.changeStatus(OrderStatus.COZINHA, UserRole.COZINHA);
        order1.cancel(UserRole.GERENTE);
        assertEquals(OrderStatus.CANCELADO, order1.getStatus());

        Order order2 = Order.create(client, unit, OrderChannel.APP, null);
        order2.markAsPaid();
        order2.changeStatus(OrderStatus.COZINHA, UserRole.COZINHA);
        assertThrows(OperationNotAllowedException.class, () -> order2.cancel(UserRole.ATENDENTE));
        assertEquals(OrderStatus.COZINHA, order2.getStatus());
    }

    @Test
    @DisplayName("Deve rejeitar cancelamento de pedido em estado final")
    void shouldRejectCancelWhenAlreadyInFinalState() {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.APP, null);
        order.cancel(UserRole.CLIENTE);

        assertThrows(InvalidStatusTransitionException.class, () -> order.cancel(UserRole.ADMIN));
    }

    @Test
    @DisplayName("Deve rejeitar cancelamento de pedido no estado PRONTO")
    void shouldRejectCancelWhenStatusIsPronto() {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.APP, null);
        order.markAsPaid();
        order.changeStatus(OrderStatus.COZINHA, UserRole.COZINHA);
        order.changeStatus(OrderStatus.PRONTO, UserRole.COZINHA);

        assertThrows(InvalidStatusTransitionException.class, () -> order.cancel(UserRole.ADMIN));
    }

    @Test
    @DisplayName("Deve rejeitar expiração de pedido antes do prazo")
    void shouldRejectExpireBeforeExpirationTime() {
        User client = createClient();
        Unit unit = createUnit();
        Instant future = Instant.now().plusSeconds(1800);
        Order order = Order.create(client, unit, OrderChannel.APP, future);

        Instant now = Instant.now();
        assertFalse(order.isExpired(now));
        assertThrows(BusinessRuleException.class, () -> order.expire(now));
        assertEquals(OrderStatus.AGUARDANDO_PAGAMENTO, order.getStatus());
    }

    @Test
    @DisplayName("Deve retornar false para isExpired em pedido já pago mesmo com prazo vencido")
    void shouldReturnFalseForIsExpiredWhenPaid() {
        User client = createClient();
        Unit unit = createUnit();
        Instant past = Instant.now().minusSeconds(10);
        Order order = Order.create(client, unit, OrderChannel.APP, past);
        order.markAsPaid();

        assertFalse(order.isExpired(Instant.now()));
    }

    @Test
    @DisplayName("Deve verificar isExpired exatamente no instante limite de expiração")
    void shouldCheckIsExpiredAtBoundaryInstant() {
        User client = createClient();
        Unit unit = createUnit();
        Instant fixedInstant = Instant.parse("2026-12-23T12:00:00Z");
        Order order = Order.create(client, unit, OrderChannel.APP, fixedInstant);

        assertTrue(order.isExpired(fixedInstant));
        assertFalse(order.isExpired(fixedInstant.minusNanos(1)));
    }

    @Test
    @DisplayName("Deve marcar pagamento recusado e rejeitar transição posterior para pago")
    void shouldMarkPaymentRefusedAndRejectTransitionToPaid() {
        User client = createClient();
        Unit unit = createUnit();
        Order order = Order.create(client, unit, OrderChannel.APP, null);

        order.markPaymentRefused();
        assertEquals(OrderStatus.PAGAMENTO_RECUSADO, order.getStatus());

        assertThrows(InvalidStatusTransitionException.class, () -> order.markAsPaid());
    }
}
