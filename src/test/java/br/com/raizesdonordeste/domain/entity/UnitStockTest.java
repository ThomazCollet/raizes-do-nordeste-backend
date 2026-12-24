package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import br.com.raizesdonordeste.domain.exception.InsufficientStockException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class UnitStockTest {

    private UnitStock createStock(int qty) {
        return UnitStock.create(
                Unit.create("Recife", "Recife"),
                Product.create("Cuscuz", "Descrição", new BigDecimal("10.00"), false, null),
                qty
        );
    }

    @Test
    @DisplayName("Deve criar UnitStock com quantidade e estado ativo padrão")
    void shouldCreateUnitStockWithValidQuantityAndDefaultActiveState() {
        UnitStock stock = createStock(10);

        assertEquals(10, stock.getAvailableQuantity());
        assertTrue(stock.isActive());
    }

    @Test
    @DisplayName("Deve rejeitar criação de UnitStock com quantidade negativa ou dependências nulas")
    void shouldRejectCreationWithInvalidData() {
        Unit unit = Unit.create("Recife", "Recife");
        Product product = Product.create("Cuscuz", "Descrição", new BigDecimal("10.00"), false, null);

        assertThrows(BusinessRuleException.class, () -> UnitStock.create(unit, product, -1));
        assertThrows(BusinessRuleException.class, () -> UnitStock.create(null, product, 10));
        assertThrows(BusinessRuleException.class, () -> UnitStock.create(unit, null, 10));
    }

    @Test
    @DisplayName("Deve verificar disponibilidade de estoque corretamente com hasEnough")
    void shouldCheckHasEnoughCorrectly() {
        UnitStock stock = createStock(10);

        assertTrue(stock.hasEnough(10));
        assertFalse(stock.hasEnough(11));
        assertFalse(stock.hasEnough(0));
        assertFalse(stock.hasEnough(-1));
    }

    @Test
    @DisplayName("Deve diminuir quantidade do estoque com sucesso")
    void shouldDecreaseStockQuantity() {
        UnitStock stock = createStock(10);

        stock.decrease(4);

        assertEquals(6, stock.getAvailableQuantity());
    }

    @Test
    @DisplayName("Deve lancar InsufficientStockException quando diminuir mais que o disponível e manter saldo")
    void shouldThrowInsufficientStockExceptionWhenDecreasingMoreThanAvailable() {
        UnitStock stock = createStock(10);

        assertThrows(InsufficientStockException.class, () -> stock.decrease(11));
        assertEquals(10, stock.getAvailableQuantity());
    }

    @Test
    @DisplayName("Deve rejeitar baixa de estoque com quantidade zero ou negativa")
    void shouldRejectDecreaseWithZeroOrNegativeQuantity() {
        UnitStock stock = createStock(10);

        assertThrows(BusinessRuleException.class, () -> stock.decrease(0));
        assertThrows(BusinessRuleException.class, () -> stock.decrease(-3));
    }

    @Test
    @DisplayName("Deve aumentar quantidade do estoque e rejeitar valores menores ou iguais a zero")
    void shouldIncreaseStockQuantityAndRejectInvalidValues() {
        UnitStock stock = createStock(10);

        stock.increase(5);
        assertEquals(15, stock.getAvailableQuantity());

        assertThrows(BusinessRuleException.class, () -> stock.increase(0));
        assertThrows(BusinessRuleException.class, () -> stock.increase(-1));
    }

    @Test
    @DisplayName("Deve desativar e ativar o registro de estoque")
    void shouldDeactivateAndActivateStock() {
        UnitStock stock = createStock(10);

        stock.deactivate();
        assertFalse(stock.isActive());

        stock.activate();
        assertTrue(stock.isActive());
    }
}
