package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.OrderChannel;
import br.com.raizesdonordeste.domain.enums.StockMovementType;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class StockMovementTest {

    private UnitStock createUnitStock() {
        Unit unit = Unit.create("Recife", "Recife");
        Product product = Product.create("Cuscuz", "Descrição", new BigDecimal("10.00"), false, null);
        return UnitStock.create(unit, product, 100);
    }

    @Test
    @DisplayName("Deve criar movimentação de estoque válida")
    void shouldCreateValidStockMovement() {
        UnitStock unitStock = createUnitStock();
        User user = User.createInternal("Gerente", "gerente@email.com", "hash", br.com.raizesdonordeste.domain.enums.UserRole.GERENTE, unitStock.getUnit());

        StockMovement movement = StockMovement.of(unitStock, StockMovementType.ENTRADA, 50, null, user);

        assertEquals(unitStock, movement.getUnitStock());
        assertEquals(StockMovementType.ENTRADA, movement.getType());
        assertEquals(50, movement.getQuantity());
        assertNull(movement.getOrder());
        assertEquals(user, movement.getUser());
    }

    @Test
    @DisplayName("Deve rejeitar movimentação com quantidade menor ou igual a zero ou parâmetros nulos obrigatórios")
    void shouldRejectInvalidStockMovement() {
        UnitStock unitStock = createUnitStock();

        assertThrows(BusinessRuleException.class, () -> StockMovement.of(null, StockMovementType.ENTRADA, 10, null, null));
        assertThrows(BusinessRuleException.class, () -> StockMovement.of(unitStock, null, 10, null, null));
        assertThrows(BusinessRuleException.class, () -> StockMovement.of(unitStock, StockMovementType.ENTRADA, 0, null, null));
        assertThrows(BusinessRuleException.class, () -> StockMovement.of(unitStock, StockMovementType.ENTRADA, -5, null, null));
    }
}
