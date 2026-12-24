package br.com.raizesdonordeste.api.mapper;

import br.com.raizesdonordeste.api.exception.RequestValidationException;
import br.com.raizesdonordeste.application.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.*;

class PageableFactoryTest {

    private PageableFactory pageableFactory;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties(
                new AppProperties.Jwt("dummy-secret-key-that-is-at-least-32-chars-long", 7200),
                new AppProperties.Order(30, 60000),
                new AppProperties.Loyalty(1),
                new AppProperties.Payment(false),
                new AppProperties.Pagination(10, 50)
        );
        pageableFactory = new PageableFactory(properties);
    }

    @Test
    @DisplayName("Deve aplicar valores padrão quando page e limit forem nulos")
    void shouldApplyDefaultsWhenPageAndLimitAreNull() {
        Pageable pageable = pageableFactory.create(null, null, Sort.unsorted());

        assertNotNull(pageable);
        assertEquals(0, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
    }

    @Test
    @DisplayName("Deve converter página de base 1 para base 0")
    void shouldConvertBase1ToBase0() {
        Pageable pageable = pageableFactory.create(3, 20, Sort.unsorted());

        assertNotNull(pageable);
        assertEquals(2, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
    }

    @Test
    @DisplayName("Deve rejeitar page igual a 0")
    void shouldRejectPageZero() {
        RequestValidationException ex = assertThrows(RequestValidationException.class,
                () -> pageableFactory.create(0, 10, Sort.unsorted()));

        assertTrue(ex.getDetails().stream().anyMatch(d -> "page".equals(d.field())));
    }

    @Test
    @DisplayName("Deve rejeitar limit igual a 0")
    void shouldRejectLimitZero() {
        RequestValidationException ex = assertThrows(RequestValidationException.class,
                () -> pageableFactory.create(1, 0, Sort.unsorted()));

        assertTrue(ex.getDetails().stream().anyMatch(d -> "limit".equals(d.field())));
    }

    @Test
    @DisplayName("Deve rejeitar limit maior que maxLimit (51 quando max é 50)")
    void shouldRejectLimitAboveMaxLimit() {
        RequestValidationException ex = assertThrows(RequestValidationException.class,
                () -> pageableFactory.create(1, 51, Sort.unsorted()));

        assertTrue(ex.getDetails().stream().anyMatch(d -> "limit".equals(d.field())));
    }
}
