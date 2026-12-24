package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ProductTest {

    @Test
    @DisplayName("Deve calcular valor do desconto sazonal para produto sazonal")
    void shouldCalculateSeasonalDiscount() {
        Product product = Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), true, new BigDecimal("10.00"));

        assertEquals(new BigDecimal("2.00"), product.discountFor(new BigDecimal("20.00")));
    }

    @Test
    @DisplayName("Deve aplicar arredondamento HALF_UP no cálculo do desconto sazonal")
    void shouldRoundSeasonalDiscountHalfUp() {
        Product product = Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), true, new BigDecimal("15.00"));

        assertEquals(new BigDecimal("3.68"), product.discountFor(new BigDecimal("24.50")));
    }

    @Test
    @DisplayName("Deve retornar desconto zero para produto não sazonal")
    void shouldReturnZeroDiscountForNonSeasonalProduct() {
        Product product = Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), false, new BigDecimal("10.00"));

        assertEquals(new BigDecimal("0.00"), product.discountFor(new BigDecimal("20.00")));
    }

    @Test
    @DisplayName("Deve retornar desconto zero quando percentual sazonal for nulo")
    void shouldReturnZeroDiscountWhenPercentIsNull() {
        Product product = Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), true, null);

        assertEquals(new BigDecimal("0.00"), product.discountFor(new BigDecimal("20.00")));
    }

    @Test
    @DisplayName("Deve retornar desconto zero quando subtotal for nulo ou zero")
    void shouldReturnZeroDiscountWhenSubtotalIsNullOrZero() {
        Product product = Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), true, new BigDecimal("10.00"));

        assertEquals(new BigDecimal("0.00"), product.discountFor(null));
        assertEquals(new BigDecimal("0.00"), product.discountFor(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Deve rejeitar criação de produto com preço negativo")
    void shouldRejectProductCreationWithNegativePrice() {
        assertThrows(BusinessRuleException.class, () ->
                Product.create("Tapioca", "Descrição", new BigDecimal("-1.00"), false, null));
    }

    @Test
    @DisplayName("Deve validar limites do percentual de desconto sazonal")
    void shouldValidateSeasonalDiscountPercentLimits() {
        assertThrows(BusinessRuleException.class, () ->
                Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), true, new BigDecimal("100.01")));
        assertThrows(BusinessRuleException.class, () ->
                Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), true, new BigDecimal("-0.01")));
        assertDoesNotThrow(() ->
                Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), true, new BigDecimal("0.00")));
        assertDoesNotThrow(() ->
                Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), true, new BigDecimal("100.00")));
    }

    @Test
    @DisplayName("Deve rejeitar criação de produto com nome em branco ou com mais de 120 caracteres")
    void shouldRejectProductCreationWithInvalidName() {
        assertThrows(BusinessRuleException.class, () ->
                Product.create("   ", "Descrição", new BigDecimal("10.00"), false, null));
        assertThrows(BusinessRuleException.class, () ->
                Product.create("a".repeat(121), "Descrição", new BigDecimal("10.00"), false, null));
    }

    @Test
    @DisplayName("Deve normalizar escala do preço e do percentual na criação do produto")
    void shouldNormalizeScaleOnProductCreation() {
        Product withPercent = Product.create("Tapioca", "Descrição", new BigDecimal("38.9"), true, new BigDecimal("15"));
        assertEquals(new BigDecimal("38.90"), withPercent.getBasePrice());
        assertEquals(new BigDecimal("15.00"), withPercent.getSeasonalDiscountPercent());

        Product withoutPercent = Product.create("Tapioca", "Descrição", new BigDecimal("38.9"), false, null);
        assertNull(withoutPercent.getSeasonalDiscountPercent());
    }

    @Test
    @DisplayName("Deve normalizar preço com arredondamento HALF_UP na criação do produto")
    void shouldNormalizePriceWithHalfUpOnCreation() {
        Product product = Product.create("Tapioca", "Descrição", new BigDecimal("10.005"), false, null);

        assertEquals(new BigDecimal("10.01"), product.getBasePrice());
    }

    @Test
    @DisplayName("Deve atualizar produto normalizando escalas e manter estado anterior se dados forem inválidos")
    void shouldUpdateProductAndMaintainPreviousStateOnFailure() {
        Product product = Product.create("Nome", "Descrição", new BigDecimal("10.00"), false, null);

        product.update("Novo Nome", "Nova Descrição", new BigDecimal("20.5"), true, new BigDecimal("5"));

        assertEquals("Novo Nome", product.getName());
        assertEquals("Nova Descrição", product.getDescription());
        assertEquals(new BigDecimal("20.50"), product.getBasePrice());
        assertTrue(product.isSeasonal());
        assertEquals(new BigDecimal("5.00"), product.getSeasonalDiscountPercent());

        assertThrows(BusinessRuleException.class, () ->
                product.update("   ", "Outra Descrição", new BigDecimal("30.00"), false, null));

        assertEquals("Novo Nome", product.getName());
        assertEquals("Nova Descrição", product.getDescription());
        assertEquals(new BigDecimal("20.50"), product.getBasePrice());
        assertTrue(product.isSeasonal());
        assertEquals(new BigDecimal("5.00"), product.getSeasonalDiscountPercent());
    }

    @Test
    @DisplayName("Deve alterar estado de ativo do produto com activate e deactivate")
    void shouldActivateAndDeactivateProduct() {
        Product product = Product.create("Tapioca", "Descrição", new BigDecimal("10.00"), false, null);

        product.deactivate();
        assertFalse(product.isActive());

        product.activate();
        assertTrue(product.isActive());
    }
}