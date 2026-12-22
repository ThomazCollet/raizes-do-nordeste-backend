package br.com.raizesdonordeste.domain.entity;

import br.com.raizesdonordeste.domain.enums.UserRole;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    @DisplayName("Deve criar um cliente válido com e-mail normalizado e sem unidade")
    void shouldCreateValidClient() {
        User client = User.createClient(" João Silva ", " JOAO.SILVA@EMAIL.COM ", "hashedPassword123");

        assertEquals("João Silva", client.getName());
        assertEquals("joao.silva@email.com", client.getEmail());
        assertEquals("hashedPassword123", client.getPasswordHash());
        assertEquals(UserRole.CLIENTE, client.getRole());
        assertNull(client.getUnit());
        assertTrue(client.isActive());
        assertFalse(client.isInternalStaff());
    }

    @Test
    @DisplayName("Deve criar usuário interno com perfil operacional exigindo unidade")
    void shouldCreateInternalUserWithUnit() {
        Unit unit = Unit.create("Recife", "Recife");
        User atendente = User.createInternal("Maria", "maria@email.com", "hash123", UserRole.ATENDENTE, unit);

        assertEquals(UserRole.ATENDENTE, atendente.getRole());
        assertEquals(unit, atendente.getUnit());
        assertTrue(atendente.isInternalStaff());
    }

    @Test
    @DisplayName("Deve falhar ao criar usuário interno operacional sem unidade")
    void shouldFailWhenOperationalUserHasNoUnit() {
        assertThrows(BusinessRuleException.class, () ->
                User.createInternal("Maria", "maria@email.com", "hash123", UserRole.ATENDENTE, null));
    }

    @Test
    @DisplayName("Deve criar ADMIN sem unidade e rejeitar ADMIN com unidade")
    void shouldValidateAdminUnitConstraint() {
        Unit unit = Unit.create("Recife", "Recife");

        User admin = User.createInternal("Admin Root", "admin@email.com", "hash123", UserRole.ADMIN, null);
        assertEquals(UserRole.ADMIN, admin.getRole());
        assertNull(admin.getUnit());

        assertThrows(BusinessRuleException.class, () ->
                User.createInternal("Admin Root", "admin@email.com", "hash123", UserRole.ADMIN, unit));
    }

    @Test
    @DisplayName("Deve rejeitar criação de usuário interno com perfil CLIENTE")
    void shouldRejectInternalUserWithClientRole() {
        assertThrows(BusinessRuleException.class, () ->
                User.createInternal("Cliente", "cliente@email.com", "hash123", UserRole.CLIENTE, null));
    }
}
